package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.AppSettings
import com.example.data.DateTimeUtils
import com.example.data.GoalEntity
import com.example.data.StudyConstants
import com.example.data.StudyRepository
import com.example.data.StudySessionEntity
import com.example.data.SubjectEntity
import com.example.data.TaskEntity
import com.example.util.DeviceFeedback
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

enum class AppTab(val label: String) {
    TIMER("Timer"),
    STATS("Wellbeing"),
    CALENDAR("Calendar"),
    GOALS_TASKS("Goals"),
    REPORT("Settings")
}

enum class StatsViewMode { DAILY, WEEKLY, MONTHLY }
enum class CalendarViewMode { MONTHLY, WEEKLY, DAILY }
enum class GTSubTab { GOALS, TASKS, HISTORY }
enum class ToastTone { INFO, SUCCESS, WARN }

data class ToastMessage(
    val id: Long,
    val message: String,
    val tone: ToastTone = ToastTone.INFO
)

data class BreakPopupState(
    val visible: Boolean = false,
    val title: String = "",
    val message: String = ""
)

data class TimerClockState(
    val timerElapsedFloatSec: Float = 0f,
    val breakRemainingFloatSec: Float = 0f
) {
    val timerElapsedSec: Long get() = timerElapsedFloatSec.toLong().coerceAtLeast(0L)
    val breakRemainingSec: Long get() = kotlin.math.ceil(breakRemainingFloatSec).toLong().coerceAtLeast(0L)
}

data class StudyUiState(
    val loaded: Boolean = false,
    val activeTab: AppTab = AppTab.TIMER,
    val focusMode: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val subjects: List<SubjectEntity> = emptyList(),
    val sessions: List<StudySessionEntity> = emptyList(),
    val sessionSecByDate: Map<String, Long> = emptyMap(),
    val goals: List<GoalEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val journals: Map<String, String> = emptyMap(),
    // Live Timer state flags (high-frequency floats live in StudyViewModel.timerClock)
    val timerRunning: Boolean = false,
    // Center-ring Break Countdown flags
    val breakActive: Boolean = false,
    val breakPaused: Boolean = false,
    val breakTotalSec: Long = 300L,
    // Non-blocking Break Reminder popup
    val breakPopup: BreakPopupState = BreakPopupState(),
    // Stats tab view state
    val statsView: StatsViewMode = StatsViewMode.DAILY,
    val statsWeekOffset: Int = 0,
    val statsMonthOffset: Int = 0,
    val statsTodayTick: Int = 0,
    val selectedStatsDate: String = DateTimeUtils.formatDateKey(),
    // Calendar tab view state
    val calendarView: CalendarViewMode = CalendarViewMode.MONTHLY,
    val calendarShowHeatmap: Boolean = true,
    val calendarCursorDate: String = DateTimeUtils.formatDateKey(),
    val selectedCalendarDate: String = DateTimeUtils.formatDateKey(),
    val journalSavedPulse: Boolean = false,
    // Goals & Tasks tab view state
    val activeGTSubTab: GTSubTab = GTSubTab.GOALS,
    val goalStatusFilter: String = "active",
    // Toast & Day tracking
    val currentDayKey: String = DateTimeUtils.formatDateKey(),
    val toast: ToastMessage? = null
) {
    val activeSubject: SubjectEntity
        get() = subjects.find { it.id == settings.activeSubjectId }
            ?: subjects.firstOrNull()
            ?: SubjectEntity("subj_math", "Mathematics", "#4F7DF3", 0)

    fun subjectById(id: String): SubjectEntity =
        subjects.find { it.id == id }
            ?: subjects.firstOrNull()
            ?: SubjectEntity("subj_math", "Mathematics", "#4F7DF3", 0)

    fun totalSecForDate(dateKey: String): Long =
        sessionSecByDate[dateKey] ?: 0L

    val shouldKeepScreenAwake: Boolean
        get() = settings.keepScreenAwake && (timerRunning || (breakActive && !breakPaused))
}

class StudyViewModel(
    application: Application,
    private val repository: StudyRepository
) : AndroidViewModel(application) {

    private val soundEngine = SoundEngine()
    private val _uiState = MutableStateFlow(StudyUiState())
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()

    private val _timerClock = MutableStateFlow(TimerClockState())
    val timerClock: StateFlow<TimerClockState> = _timerClock.asStateFlow()

    // High-precision monotonic-like wall timestamps
    private var timerStartWallMs: Long? = null
    private var timerAccumulatedSec: Double = 0.0
    private var timerSessionStartedAtMs: Long? = null
    private var lastBreakAlertMilestone: Long = 0L
    private var goalChimePlayedToday: Boolean = false

    private var breakEndWallMs: Long? = null
    private var breakRemainingCacheSec: Double = 0.0

    private var tickerJob: Job? = null
    private var journalBadgeJob: Job? = null
    private var toastClearJob: Job? = null

    init {
        DeviceFeedback.ensureChannel(application)
        viewModelScope.launch {
            repository.initializeIfNeeded()
        }
        observeRepository()
        startBackgroundMonitors()
    }

    private fun observeRepository() {
        viewModelScope.launch {
            repository.settingsFlow.collect { s ->
                _uiState.update { it.copy(settings = s, loaded = true) }
            }
        }
        viewModelScope.launch {
            repository.subjectsFlow.collect { list ->
                _uiState.update { it.copy(subjects = list) }
            }
        }
        viewModelScope.launch {
            repository.sessionsFlow.collect { list ->
                val secByDate = HashMap<String, Long>(list.size)
                for (s in list) {
                    secByDate[s.dateStr] = (secByDate[s.dateStr] ?: 0L) + s.durationSec
                }
                _uiState.update { it.copy(sessions = list, sessionSecByDate = secByDate) }
            }
        }
        viewModelScope.launch {
            repository.goalsFlow.collect { list ->
                _uiState.update { it.copy(goals = list) }
            }
        }
        viewModelScope.launch {
            repository.tasksFlow.collect { list ->
                _uiState.update { it.copy(tasks = list) }
            }
        }
        viewModelScope.launch {
            repository.journalsFlow.collect { map ->
                _uiState.update { it.copy(journals = map) }
            }
        }
    }

    private fun startBackgroundMonitors() {
        // Periodic task reminder check (every 30s) & midnight rollover check (every 10s)
        viewModelScope.launch {
            var tick = 0
            while (isActive) {
                delay(10_000L)
                checkMidnightRollover()
                if (tick % 3 == 0) checkTaskReminders()
                tick++
            }
        }
        checkTaskReminders()
    }

    private fun ensureTickerRunning() {
        val state = _uiState.value
        val needsTick = state.timerRunning || (state.breakActive && !state.breakPaused)
        if (needsTick && (tickerJob == null || tickerJob?.isActive != true)) {
            tickerJob = viewModelScope.launch {
                while (isActive) {
                    val s = _uiState.value
                    val live = s.timerRunning || (s.breakActive && !s.breakPaused)
                    if (!live) break
                    onTickFrame()
                    delay(16L) // ~60fps silky-smooth timer ring animation
                }
            }
        } else if (!needsTick) {
            tickerJob?.cancel()
            tickerJob = null
        }
    }

    private fun currentElapsedFloat(): Double {
        val start = timerStartWallMs
        return if (_uiState.value.timerRunning && start != null) {
            timerAccumulatedSec + ((System.currentTimeMillis() - start) / 1000.0).coerceAtLeast(0.0)
        } else {
            timerAccumulatedSec
        }
    }

    private fun currentBreakRemainingFloat(): Double {
        val s = _uiState.value
        if (!s.breakActive) return 0.0
        val end = breakEndWallMs
        return if (s.breakPaused || end == null) {
            breakRemainingCacheSec.coerceAtLeast(0.0)
        } else {
            ((end - System.currentTimeMillis()) / 1000.0).coerceAtLeast(0.0)
        }
    }

    private fun onTickFrame() {
        val s = _uiState.value
        val elapsedFloat = currentElapsedFloat()
        val elapsedSec = elapsedFloat.toLong()

        // Study break milestone check (non-blocking popup — timer keeps running!)
        if (s.timerRunning && s.settings.breakReminderEnabled) {
            val intervalSec = (s.settings.breakIntervalMin.coerceAtLeast(1) * 60L)
            val milestone = elapsedSec / intervalSec
            if (milestone > lastBreakAlertMilestone && milestone >= 1L) {
                lastBreakAlertMilestone = milestone
                triggerBreakReminder(milestone * s.settings.breakIntervalMin)
            }
        }

        // Daily goal chime check
        if (s.timerRunning) {
            val todayKey = DateTimeUtils.formatDateKey()
            val goalSec = (s.settings.dailyGoalMin.coerceAtLeast(1) * 60L)
            val totalToday = s.totalSecForDate(todayKey) + elapsedSec
            if (totalToday >= goalSec && !goalChimePlayedToday) {
                goalChimePlayedToday = true
                playChime("goal")
                showToast("Daily study goal reached! Great job!", ToastTone.SUCCESS)
            }
        }

        // Break countdown completion check
        val breakRemFloat = currentBreakRemainingFloat()
        if (s.breakActive && !s.breakPaused && breakRemFloat <= 0.0) {
            cancelBreakCountdown(notify = false)
            triggerHaptic(longArrayOf(0, 80, 50, 80))
            playChime("break")
            DeviceFeedback.sendNotification(
                getApplication(),
                1002,
                "Break Finished!",
                "Ready to get back to studying?"
            )
            showToast("Break finished! Ready to resume studying?", ToastTone.SUCCESS)
        }

        _timerClock.value = TimerClockState(
            timerElapsedFloatSec = elapsedFloat.toFloat(),
            breakRemainingFloatSec = if (_uiState.value.breakActive) breakRemFloat.toFloat() else 0f
        )
    }

    // --- Navigation & Focus Mode ---
    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setFocusMode(enabled: Boolean) {
        _uiState.update { it.copy(focusMode = enabled) }
    }

    fun toggleFocusMode() {
        _uiState.update { it.copy(focusMode = !it.focusMode) }
    }

    // --- Study Timer Controls ---
    fun toggleTimer() {
        val s = _uiState.value
        if (!s.timerRunning) {
            if (timerSessionStartedAtMs == null) timerSessionStartedAtMs = System.currentTimeMillis()
            timerStartWallMs = System.currentTimeMillis()
            cancelBreakCountdown(notify = false)
            _uiState.update { it.copy(timerRunning = true, focusMode = true) }
            triggerHaptic(longArrayOf(0, 20))
            ensureTickerRunning()
            onTickFrame()
        } else {
            timerAccumulatedSec = currentElapsedFloat()
            timerStartWallMs = null
            _uiState.update { it.copy(timerRunning = false) }
            _timerClock.update { it.copy(timerElapsedFloatSec = timerAccumulatedSec.toFloat()) }
            triggerHaptic(longArrayOf(0, 12))
            ensureTickerRunning()
        }
    }

    fun resetCurrentTimer() {
        stopTimerInternal()
        _uiState.update {
            it.copy(
                focusMode = false,
                breakPopup = BreakPopupState()
            )
        }
        showToast("Timer reset", ToastTone.INFO)
    }

    fun finishAndSaveSession() {
        val elapsed = currentElapsedFloat().toLong()
        if (elapsed < 1L) {
            stopTimerInternal()
            _uiState.update { it.copy(focusMode = false, breakPopup = BreakPopupState()) }
            return
        }
        val now = System.currentTimeMillis()
        val startMs = timerSessionStartedAtMs ?: (now - elapsed * 1000L)
        val dateStr = DateTimeUtils.formatDateKey(java.util.Date(startMs))
        val activeSubjectId = _uiState.value.activeSubject.id
        val session = StudySessionEntity(
            id = "sess_${now}_${UUID.randomUUID().toString().take(4)}",
            subjectId = activeSubjectId,
            startTime = startMs,
            endTime = now,
            durationSec = elapsed,
            dateStr = dateStr
        )
        stopTimerInternal()
        _uiState.update { it.copy(focusMode = false, breakPopup = BreakPopupState()) }
        triggerHaptic(longArrayOf(0, 20, 30, 35))
        viewModelScope.launch { repository.saveSession(session, markUserData = true) }
        showToast("Saved ${DateTimeUtils.formatDurationHM(elapsed)} session!", ToastTone.SUCCESS)
    }

    private fun stopTimerInternal() {
        timerStartWallMs = null
        timerAccumulatedSec = 0.0
        timerSessionStartedAtMs = null
        lastBreakAlertMilestone = 0L
        _uiState.update { it.copy(timerRunning = false) }
        _timerClock.update { it.copy(timerElapsedFloatSec = 0f) }
        ensureTickerRunning()
    }

    // --- Break Reminder & Center-Ring Break Mode ---
    private fun triggerBreakReminder(minutesStudied: Long) {
        val breakLen = _uiState.value.settings.breakDurationMin
        val title = "Time for a ${breakLen}-minute break!"
        val msg = "You've studied for $minutesStudied min. Your timer is still running—stop it whenever you're ready for a break."
        _uiState.update { it.copy(breakPopup = BreakPopupState(true, title, msg)) }
        triggerHaptic(longArrayOf(0, 60, 40, 80))
        playChime("break")
        DeviceFeedback.sendNotification(getApplication(), 1001, title, msg)
    }

    fun dismissBreakReminder() {
        _uiState.update { it.copy(breakPopup = BreakPopupState()) }
        showToast("Break reminder dismissed—timer continues.", ToastTone.INFO)
    }

    fun acceptBreakAndStopTimer() {
        val breakLen = _uiState.value.settings.breakDurationMin
        _uiState.update { it.copy(breakPopup = BreakPopupState(), focusMode = false) }
        if (currentElapsedFloat().toLong() > 0L) {
            finishAndSaveSession()
        } else if (_uiState.value.timerRunning) {
            toggleTimer()
        }
        startBreakCountdown(breakLen)
        if (_uiState.value.activeTab != AppTab.TIMER) {
            selectTab(AppTab.TIMER)
        }
    }

    private fun startBreakCountdown(minutes: Int) {
        val totalSec = (minutes.coerceAtLeast(1) * 60L)
        breakRemainingCacheSec = totalSec.toDouble()
        breakEndWallMs = System.currentTimeMillis() + totalSec * 1000L
        _uiState.update {
            it.copy(
                breakActive = true,
                breakPaused = false,
                breakTotalSec = totalSec
            )
        }
        _timerClock.update { it.copy(breakRemainingFloatSec = totalSec.toFloat()) }
        ensureTickerRunning()
        showToast("Started ${minutes}-minute break", ToastTone.INFO)
    }

    fun toggleBreakPause() {
        val s = _uiState.value
        if (!s.breakActive) return
        if (!s.breakPaused) {
            breakRemainingCacheSec = currentBreakRemainingFloat()
            breakEndWallMs = null
            _uiState.update { it.copy(breakPaused = true) }
            _timerClock.update { it.copy(breakRemainingFloatSec = breakRemainingCacheSec.toFloat()) }
        } else {
            breakEndWallMs = System.currentTimeMillis() + (breakRemainingCacheSec * 1000.0).toLong()
            _uiState.update { it.copy(breakPaused = false) }
        }
        triggerHaptic(longArrayOf(0, 12))
        ensureTickerRunning()
    }

    fun endBreakAndResume() {
        cancelBreakCountdown(notify = false)
        if (!_uiState.value.timerRunning) {
            toggleTimer()
        }
    }

    fun cancelBreakCountdown(notify: Boolean = true) {
        val wasActive = _uiState.value.breakActive
        breakEndWallMs = null
        breakRemainingCacheSec = 0.0
        _uiState.update {
            it.copy(breakActive = false, breakPaused = false)
        }
        _timerClock.update { it.copy(breakRemainingFloatSec = 0f) }
        ensureTickerRunning()
        if (wasActive && notify) {
            showToast("Break ended", ToastTone.INFO)
        }
    }

    // --- Midnight Rollover (splits overnight sessions at 00:00:00) ---
    fun checkMidnightRollover() {
        val nowMs = System.currentTimeMillis()
        val newDayKey = DateTimeUtils.formatDateKey(java.util.Date(nowMs))
        val prevDayKey = _uiState.value.currentDayKey
        if (newDayKey == prevDayKey) return

        goalChimePlayedToday = false
        val s = _uiState.value

        if (s.timerRunning || timerAccumulatedSec > 0.0) {
            val midnightTs = DateTimeUtils.midnightStartMillis(nowMs)
            val totalElapsed = currentElapsedFloat().toLong()
            val startTs = timerSessionStartedAtMs ?: (nowMs - totalElapsed * 1000L)

            if (startTs < midnightTs && totalElapsed > 0L) {
                val preMidnightSec = ((midnightTs - startTs) / 1000L)
                    .coerceIn(1L, totalElapsed)
                val postMidnightSec = (totalElapsed - preMidnightSec).coerceAtLeast(0L)
                val preSession = StudySessionEntity(
                    id = "sess_${midnightTs - 1000L}_${UUID.randomUUID().toString().take(4)}",
                    subjectId = s.activeSubject.id,
                    startTime = startTs,
                    endTime = midnightTs - 1000L,
                    durationSec = preMidnightSec,
                    dateStr = prevDayKey
                )
                timerSessionStartedAtMs = midnightTs
                timerAccumulatedSec = postMidnightSec.toDouble()
                if (s.timerRunning) timerStartWallMs = System.currentTimeMillis()
                viewModelScope.launch { repository.saveSession(preSession, markUserData = false) }
            }
        }

        _uiState.update { state ->
            state.copy(
                currentDayKey = newDayKey,
                selectedStatsDate = if (state.selectedStatsDate == prevDayKey) newDayKey else state.selectedStatsDate,
                statsWeekOffset = if (state.selectedStatsDate == prevDayKey) 0 else state.statsWeekOffset,
                selectedCalendarDate = if (state.selectedCalendarDate == prevDayKey) newDayKey else state.selectedCalendarDate,
                calendarCursorDate = if (state.selectedCalendarDate == prevDayKey) newDayKey else state.calendarCursorDate
            )
        }
        showToast("New day started — switched automatically!", ToastTone.INFO)
    }

    // --- Subjects ---
    fun selectSubject(id: String) {
        _uiState.update { it.copy(settings = it.settings.copy(activeSubjectId = id)) }
        viewModelScope.launch { repository.updateSettings { it.copy(activeSubjectId = id) } }
    }

    fun addSubject(name: String, colorHex: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            showToast("Enter a subject name", ToastTone.WARN)
            return
        }
        val order = _uiState.value.subjects.size
        val subj = SubjectEntity(
            id = "subj_${System.currentTimeMillis()}",
            name = trimmed.take(24),
            colorHex = colorHex,
            sortOrder = order
        )
        viewModelScope.launch { repository.addSubject(subj) }
        showToast("Added \"$trimmed\"", ToastTone.SUCCESS)
    }

    fun deleteSubject(id: String) {
        viewModelScope.launch { repository.deleteSubject(id) }
    }

    // --- Daily Goal & Manual Log ---
    fun saveDailyGoal(hours: Int, mins: Int) {
        val total = hours.coerceAtLeast(0) * 60 + mins.coerceIn(0, 59)
        if (total < 5) {
            showToast("Set a goal of at least 5 minutes", ToastTone.WARN)
            return
        }
        goalChimePlayedToday = false
        viewModelScope.launch { repository.updateSettings { it.copy(dailyGoalMin = total) } }
        showToast("Daily study goal updated", ToastTone.SUCCESS)
    }

    fun logManualSession(subjectId: String, dateStr: String, timeHHMM: String, durationMin: Int) {
        if (dateStr.isBlank() || durationMin < 1) {
            showToast("Enter a valid date and duration", ToastTone.WARN)
            return
        }
        val parts = timeHHMM.split(":")
        val hh = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 10
        val mm = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val cal = DateTimeUtils.parseDateKey(dateStr).apply {
            set(Calendar.HOUR_OF_DAY, hh)
            set(Calendar.MINUTE, mm)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val durSec = durationMin.coerceAtMost(720) * 60L
        val session = StudySessionEntity(
            id = "sess_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(4)}",
            subjectId = subjectId,
            startTime = start,
            endTime = start + durSec * 1000L,
            durationSec = durSec,
            dateStr = dateStr
        )
        viewModelScope.launch { repository.saveSession(session, markUserData = true) }
        showToast("Logged ${DateTimeUtils.formatDurationHM(durSec)}", ToastTone.SUCCESS)
    }

    fun deleteSession(id: String) {
        _uiState.update { s ->
            val filtered = s.sessions.filterNot { it.id == id }
            val secByDate = HashMap<String, Long>(filtered.size)
            for (sess in filtered) {
                secByDate[sess.dateStr] = (secByDate[sess.dateStr] ?: 0L) + sess.durationSec
            }
            s.copy(sessions = filtered, sessionSecByDate = secByDate)
        }
        viewModelScope.launch { repository.deleteSession(id) }
        showToast("Session deleted", ToastTone.INFO)
    }

    // --- Stats Tab ---
    fun setStatsView(mode: StatsViewMode) {
        _uiState.update { it.copy(statsView = mode) }
    }

    fun shiftStatsWeek(delta: Int) {
        setStatsWeekOffset(_uiState.value.statsWeekOffset + delta)
    }

    fun setStatsWeekOffset(offset: Int) {
        _uiState.update { s ->
            if (s.statsWeekOffset == offset) s
            else {
                val today = s.currentDayKey
                val mon = DateTimeUtils.getMondayOfWeek(Calendar.getInstance(), offset)
                val sun = (mon.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 6) }
                val monKey = DateTimeUtils.formatDateKey(mon)
                val sunKey = DateTimeUtils.formatDateKey(sun)
                val nextSel = if (offset == 0 && today in monKey..sunKey) today else monKey
                s.copy(statsWeekOffset = offset, selectedStatsDate = nextSel)
            }
        }
    }

    fun shiftStatsMonth(delta: Int) {
        setStatsMonthOffset(_uiState.value.statsMonthOffset + delta)
    }

    fun setStatsMonthOffset(offset: Int) {
        _uiState.update { s ->
            if (s.statsMonthOffset == offset) s else s.copy(statsMonthOffset = offset)
        }
    }

    fun jumpStatsToToday() {
        val today = DateTimeUtils.formatDateKey()
        _uiState.update {
            it.copy(
                statsWeekOffset = 0,
                statsMonthOffset = 0,
                selectedStatsDate = today,
                statsTodayTick = it.statsTodayTick + 1
            )
        }
    }

    fun selectStatsDate(dateKey: String) {
        _uiState.update { it.copy(selectedStatsDate = dateKey) }
    }

    // --- Calendar Tab ---
    fun setCalendarView(mode: CalendarViewMode) {
        _uiState.update { it.copy(calendarView = mode) }
    }

    fun toggleCalendarHeatmap() {
        _uiState.update { it.copy(calendarShowHeatmap = !it.calendarShowHeatmap) }
    }

    fun jumpCalendarToToday() {
        val today = DateTimeUtils.formatDateKey()
        _uiState.update { it.copy(calendarCursorDate = today, selectedCalendarDate = today) }
    }

    fun shiftCalendar(delta: Int) {
        _uiState.update { s ->
            when (s.calendarView) {
                CalendarViewMode.MONTHLY -> {
                    val cal = DateTimeUtils.parseDateKey(s.calendarCursorDate).apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, delta)
                    }
                    s.copy(calendarCursorDate = DateTimeUtils.formatDateKey(cal))
                }
                CalendarViewMode.WEEKLY -> {
                    val cal = DateTimeUtils.parseDateKey(s.calendarCursorDate).apply {
                        add(Calendar.DAY_OF_MONTH, delta * 7)
                    }
                    s.copy(calendarCursorDate = DateTimeUtils.formatDateKey(cal))
                }
                CalendarViewMode.DAILY -> {
                    val cal = DateTimeUtils.parseDateKey(s.selectedCalendarDate).apply {
                        add(Calendar.DAY_OF_MONTH, delta)
                    }
                    val key = DateTimeUtils.formatDateKey(cal)
                    s.copy(calendarCursorDate = key, selectedCalendarDate = key)
                }
            }
        }
    }

    fun selectCalendarDate(dateKey: String) {
        _uiState.update { it.copy(selectedCalendarDate = dateKey, calendarCursorDate = dateKey) }
    }

    fun saveJournalEntry(dateStr: String, content: String) {
        _uiState.update { s ->
            val updated = s.journals.toMutableMap()
            if (content.isBlank()) updated.remove(dateStr) else updated[dateStr] = content
            s.copy(journals = updated, journalSavedPulse = true)
        }
        triggerHaptic(longArrayOf(0, 12))
        viewModelScope.launch {
            repository.saveJournal(dateStr, content)
        }
        journalBadgeJob?.cancel()
        journalBadgeJob = viewModelScope.launch {
            delay(1400L)
            _uiState.update { it.copy(journalSavedPulse = false) }
        }
    }

    // --- Goals & Tasks ---
    fun setGTSubTab(tab: GTSubTab) {
        _uiState.update { it.copy(activeGTSubTab = tab) }
    }

    fun setGoalStatusFilter(status: String) {
        _uiState.update { it.copy(goalStatusFilter = status) }
    }

    fun saveGoal(
        existingId: String?,
        title: String,
        description: String,
        startDate: String,
        targetDate: String,
        priority: String,
        category: String,
        status: String
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            showToast("Enter a goal title", ToastTone.WARN)
            return
        }
        val existing = existingId?.let { id -> _uiState.value.goals.find { it.id == id } }
        val goal = GoalEntity(
            id = existing?.id ?: "goal_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(3)}",
            title = trimmed,
            description = description.trim(),
            startDate = startDate,
            targetDate = targetDate,
            priority = priority,
            category = category,
            status = status,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )
        viewModelScope.launch { repository.saveGoal(goal, isNew = existing == null) }
        showToast(if (existing == null) "Goal created" else "Goal updated", ToastTone.SUCCESS)
    }

    fun setGoalStatus(goalId: String, status: String) {
        val goal = _uiState.value.goals.find { it.id == goalId } ?: return
        val updated = goal.copy(status = status)
        _uiState.update { s ->
            s.copy(goals = s.goals.map { if (it.id == goalId) updated else it })
        }
        viewModelScope.launch { repository.saveGoal(updated, isNew = false) }
        if (status == "completed") playChime("goal")
        showToast("Goal marked $status", ToastTone.SUCCESS)
    }

    fun deleteGoal(goalId: String) {
        _uiState.update { s -> s.copy(goals = s.goals.filterNot { it.id == goalId }) }
        viewModelScope.launch { repository.deleteGoal(goalId) }
        showToast("Goal deleted", ToastTone.INFO)
    }

    fun saveTask(
        existingId: String?,
        title: String,
        description: String,
        scheduledDate: String,
        deadline: String,
        priority: String,
        category: String,
        goalId: String,
        reminderAt: String
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            showToast("Enter a task title", ToastTone.WARN)
            return
        }
        val existing = existingId?.let { id -> _uiState.value.tasks.find { it.id == id } }
        val reminderFired = if (existing != null && existing.reminderAt == reminderAt) {
            existing.reminderFired
        } else {
            false
        }
        val task = TaskEntity(
            id = existing?.id ?: "task_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(3)}",
            title = trimmed,
            description = description.trim(),
            scheduledDate = scheduledDate,
            deadline = deadline,
            priority = priority,
            category = category,
            goalId = goalId,
            status = existing?.status ?: "pending",
            completedAt = existing?.completedAt,
            reminderAt = reminderAt,
            reminderFired = reminderFired
        )
        viewModelScope.launch { repository.saveTask(task, isNew = existing == null) }
        showToast(if (existing == null) "Task added" else "Task updated", ToastTone.SUCCESS)
    }

    fun toggleTaskStatus(taskId: String) {
        val task = _uiState.value.tasks.find { it.id == taskId } ?: return
        val updated = if (task.status == "completed") {
            showToast("Task reopened", ToastTone.INFO)
            task.copy(status = "pending", completedAt = null)
        } else {
            triggerHaptic(longArrayOf(0, 18))
            playChime("goal")
            showToast("Task completed!", ToastTone.SUCCESS)
            task.copy(status = "completed", completedAt = System.currentTimeMillis())
        }
        _uiState.update { s ->
            s.copy(tasks = s.tasks.map { if (it.id == taskId) updated else it })
        }
        viewModelScope.launch { repository.saveTask(updated, isNew = false) }
    }

    fun rescheduleTask(taskId: String, scheduledDate: String, deadline: String) {
        val task = _uiState.value.tasks.find { it.id == taskId } ?: return
        val updated = task.copy(scheduledDate = scheduledDate, deadline = deadline)
        _uiState.update { s ->
            s.copy(tasks = s.tasks.map { if (it.id == taskId) updated else it })
        }
        viewModelScope.launch {
            repository.saveTask(updated, isNew = false)
        }
        showToast("Task rescheduled", ToastTone.SUCCESS)
    }

    fun deleteTask(taskId: String) {
        _uiState.update { s -> s.copy(tasks = s.tasks.filterNot { it.id == taskId }) }
        viewModelScope.launch { repository.deleteTask(taskId) }
        showToast("Task deleted", ToastTone.INFO)
    }

    private fun checkTaskReminders() {
        val nowMs = System.currentTimeMillis()
        _uiState.value.tasks.forEach { t ->
            if (t.status != "completed" && t.reminderAt.isNotBlank() && !t.reminderFired) {
                val remMs = DateTimeUtils.parseReminderMillis(t.reminderAt)
                if (remMs != null && nowMs >= remMs) {
                    viewModelScope.launch {
                        repository.saveTask(t.copy(reminderFired = true), isNew = false)
                    }
                    triggerHaptic(longArrayOf(0, 50, 40, 50))
                    playChime("task")
                    DeviceFeedback.sendNotification(
                        getApplication(),
                        2000 + (t.id.hashCode() and 0x7FF),
                        "Task Reminder",
                        t.title
                    )
                    showToast("Reminder: ${t.title}", ToastTone.WARN)
                }
            }
        }
    }

    // --- Report & Settings ---
    fun selectTheme(themeId: String) {
        _uiState.update { it.copy(settings = it.settings.copy(themeId = themeId)) }
        viewModelScope.launch { repository.updateSettings { it.copy(themeId = themeId) } }
        val name = com.example.ui.theme.StudyThemes.byId(themeId).name
        showToast("Theme switched to $name", ToastTone.SUCCESS)
    }

    fun toggleBreakReminderEnabled() {
        val next = !_uiState.value.settings.breakReminderEnabled
        _uiState.update { it.copy(settings = it.settings.copy(breakReminderEnabled = next)) }
        viewModelScope.launch { repository.updateSettings { it.copy(breakReminderEnabled = next) } }
        showToast("Break reminder ${if (next) "enabled" else "disabled"}", ToastTone.INFO)
    }

    fun setBreakInterval(mins: Int) {
        val clamped = mins.coerceIn(1, 300)
        lastBreakAlertMilestone = currentElapsedFloat().toLong() / (clamped * 60L)
        _uiState.update { it.copy(settings = it.settings.copy(breakIntervalMin = clamped)) }
        viewModelScope.launch { repository.updateSettings { it.copy(breakIntervalMin = clamped) } }
        showToast("Break reminder set to every ${clamped}m", ToastTone.SUCCESS)
    }

    fun addBreakIntervalPreset(mins: Int) {
        val valMin = mins.coerceIn(1, 300)
        val current = _uiState.value.settings.breakIntervalPresets
        if (valMin !in current && current.size >= StudyConstants.MAX_BREAK_SNIPPETS) {
            showToast("Row is full (max ${StudyConstants.MAX_BREAK_SNIPPETS}). Remove a snippet first.", ToastTone.WARN)
            return
        }
        val updated = (current + valMin).distinct().sorted().take(StudyConstants.MAX_BREAK_SNIPPETS)
        lastBreakAlertMilestone = currentElapsedFloat().toLong() / (valMin * 60L)
        _uiState.update {
            it.copy(settings = it.settings.copy(breakIntervalPresets = updated, breakIntervalMin = valMin))
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(breakIntervalPresets = updated, breakIntervalMin = valMin) }
        }
        showToast("Break reminder set to every ${valMin}m", ToastTone.SUCCESS)
    }

    fun removeBreakIntervalPreset(mins: Int) {
        val current = _uiState.value.settings.breakIntervalPresets
        if (current.size <= 1) return
        val updated = current.filter { it != mins }
        val nextActive = if (_uiState.value.settings.breakIntervalMin == mins) updated.first() else _uiState.value.settings.breakIntervalMin
        lastBreakAlertMilestone = currentElapsedFloat().toLong() / (nextActive * 60L)
        _uiState.update {
            it.copy(settings = it.settings.copy(breakIntervalPresets = updated, breakIntervalMin = nextActive))
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(breakIntervalPresets = updated, breakIntervalMin = nextActive) }
        }
        showToast("Removed ${mins}m snippet", ToastTone.INFO)
    }

    fun setBreakDuration(mins: Int) {
        val clamped = mins.coerceIn(1, 300)
        _uiState.update { it.copy(settings = it.settings.copy(breakDurationMin = clamped)) }
        viewModelScope.launch { repository.updateSettings { it.copy(breakDurationMin = clamped) } }
        showToast("Suggested break length set to ${clamped}m", ToastTone.SUCCESS)
    }

    fun addBreakDurationPreset(mins: Int) {
        val valMin = mins.coerceIn(1, 300)
        val current = _uiState.value.settings.breakDurationPresets
        if (valMin !in current && current.size >= StudyConstants.MAX_BREAK_SNIPPETS) {
            showToast("Row is full (max ${StudyConstants.MAX_BREAK_SNIPPETS}). Remove a snippet first.", ToastTone.WARN)
            return
        }
        val updated = (current + valMin).distinct().sorted().take(StudyConstants.MAX_BREAK_SNIPPETS)
        _uiState.update {
            it.copy(settings = it.settings.copy(breakDurationPresets = updated, breakDurationMin = valMin))
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(breakDurationPresets = updated, breakDurationMin = valMin) }
        }
        showToast("Suggested break length set to ${valMin}m", ToastTone.SUCCESS)
    }

    fun removeBreakDurationPreset(mins: Int) {
        val current = _uiState.value.settings.breakDurationPresets
        if (current.size <= 1) return
        val updated = current.filter { it != mins }
        val nextActive = if (_uiState.value.settings.breakDurationMin == mins) updated.first() else _uiState.value.settings.breakDurationMin
        _uiState.update {
            it.copy(settings = it.settings.copy(breakDurationPresets = updated, breakDurationMin = nextActive))
        }
        viewModelScope.launch {
            repository.updateSettings { it.copy(breakDurationPresets = updated, breakDurationMin = nextActive) }
        }
        showToast("Removed ${mins}m snippet", ToastTone.INFO)
    }

    fun toggleKeepScreenAwake() {
        val next = !_uiState.value.settings.keepScreenAwake
        _uiState.update { it.copy(settings = it.settings.copy(keepScreenAwake = next)) }
        viewModelScope.launch { repository.updateSettings { it.copy(keepScreenAwake = next) } }
    }

    fun toggleHaptics() {
        val next = !_uiState.value.settings.hapticsEnabled
        _uiState.update { it.copy(settings = it.settings.copy(hapticsEnabled = next)) }
        viewModelScope.launch { repository.updateSettings { it.copy(hapticsEnabled = next) } }
        if (next) DeviceFeedback.vibrate(getApplication(), longArrayOf(0, 18))
    }

    fun toggleSoundEnabled() {
        val next = !_uiState.value.settings.soundEnabled
        _uiState.update { it.copy(settings = it.settings.copy(soundEnabled = next)) }
        viewModelScope.launch { repository.updateSettings { it.copy(soundEnabled = next) } }
    }

    fun setSoundChoice(eventKey: String, presetId: String) {
        _uiState.update { s ->
            s.copy(
                settings = when (eventKey) {
                    "break" -> s.settings.copy(breakSound = presetId)
                    "goal" -> s.settings.copy(goalSound = presetId)
                    else -> s.settings.copy(taskSound = presetId)
                }
            )
        }
        viewModelScope.launch {
            repository.updateSettings {
                when (eventKey) {
                    "break" -> it.copy(breakSound = presetId)
                    "goal" -> it.copy(goalSound = presetId)
                    else -> it.copy(taskSound = presetId)
                }
            }
        }
        if (_uiState.value.settings.soundEnabled && presetId != "none") {
            soundEngine.playPreset(presetId)
        }
    }

    fun previewSound(eventKey: String) {
        val s = _uiState.value.settings
        val presetId = when (eventKey) {
            "break" -> s.breakSound
            "goal" -> s.goalSound
            else -> s.taskSound
        }
        if (presetId.isBlank() || presetId == "none") {
            showToast("Selected sound is Silent (Off)", ToastTone.INFO)
        } else {
            soundEngine.playPreset(presetId)
        }
    }

    private fun playChime(type: String) {
        val s = _uiState.value.settings
        if (!s.soundEnabled) return
        val presetId = when (type) {
            "break" -> s.breakSound
            "goal" -> s.goalSound
            else -> s.taskSound
        }
        soundEngine.playPreset(presetId)
    }

    private fun triggerHaptic(pattern: LongArray) {
        if (_uiState.value.settings.hapticsEnabled) {
            DeviceFeedback.vibrate(getApplication(), pattern)
        }
    }

    // --- Backup JSON & Reset ---
    suspend fun buildExportJson(): String = repository.exportBackupJson()

    fun importBackupJson(raw: String) {
        viewModelScope.launch {
            val res = repository.importBackupJson(raw)
            if (res.isSuccess) {
                showToast("Backup imported successfully!", ToastTone.SUCCESS)
            } else {
                showToast("Invalid backup JSON file", ToastTone.WARN)
            }
        }
    }

    fun clearAllData() {
        stopTimerInternal()
        cancelBreakCountdown(notify = false)
        goalChimePlayedToday = false
        _uiState.update { it.copy(focusMode = false, breakPopup = BreakPopupState()) }
        viewModelScope.launch { repository.clearAllData() }
        showToast("All data cleared — fresh start!", ToastTone.INFO)
    }

    fun showToast(message: String, tone: ToastTone = ToastTone.INFO) {
        val id = System.nanoTime()
        _uiState.update { it.copy(toast = ToastMessage(id, message, tone)) }
        toastClearJob?.cancel()
        toastClearJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { s -> if (s.toast?.id == id) s.copy(toast = null) else s }
        }
    }
}
