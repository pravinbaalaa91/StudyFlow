package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateTimeUtils
import com.example.data.TaskEntity
import com.example.ui.components.SegmentedTabBar
import com.example.ui.components.StudyCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStudyPalette
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.CalendarViewMode
import com.example.viewmodel.StudyUiState
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    state: StudyUiState,
    onSetCalendarView: (CalendarViewMode) -> Unit,
    onToggleHeatmap: () -> Unit,
    onJumpToday: () -> Unit,
    onShiftCalendar: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onOpenNewTaskForDate: (String) -> Unit,
    onToggleTaskStatus: (String) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onRescheduleTask: (TaskEntity) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSaveJournal: (String, String) -> Unit
) {
    val p = LocalStudyPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val cursorCal = remember(state.calendarCursorDate) { DateTimeUtils.parseDateKey(state.calendarCursorDate) }
    val selectedDate = state.selectedCalendarDate
    val todayKey = state.currentDayKey

    val savedJournal = state.journals[selectedDate] ?: ""
    var journalDraft by remember(selectedDate) { mutableStateOf(savedJournal) }
    var isJournalFocused by remember { mutableStateOf(false) }
    LaunchedEffect(savedJournal, selectedDate) {
        if (!isJournalFocused) {
            journalDraft = savedJournal
        }
    }

    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var journalFieldCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val navTitle = remember(state.calendarView, cursorCal, selectedDate) {
        when (state.calendarView) {
            CalendarViewMode.MONTHLY -> DateTimeUtils.formatMonthYear(cursorCal)
            CalendarViewMode.WEEKLY -> {
                val sun = DateTimeUtils.getSundayOfWeek(cursorCal, 0)
                val sat = (sun.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 6) }
                "${DateTimeUtils.formatShortMonthDay(sun)} – ${DateTimeUtils.formatShortMonthDay(sat)}, ${sat.get(Calendar.YEAR)}"
            }
            CalendarViewMode.DAILY -> DateTimeUtils.formatLongDate(selectedDate)
        }
    }

    val tasksByDate = remember(state.tasks) {
        state.tasks.groupBy { it.scheduledDate.ifBlank { it.deadline } }
    }
    val dayTasks = tasksByDate[selectedDate].orEmpty()
    val dayStudySec = remember(state.sessionSecByDate, selectedDate) {
        state.totalSecForDate(selectedDate)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootCoords = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (isJournalFocused && event.type == PointerEventType.Press) {
                            val pos = event.changes.firstOrNull()?.position
                            val rCoords = rootCoords
                            val fCoords = journalFieldCoords
                            val inField = if (
                                pos != null &&
                                rCoords != null && rCoords.isAttached &&
                                fCoords != null && fCoords.isAttached
                            ) {
                                rCoords.localBoundingBoxOf(fCoords, clipBounds = false).contains(pos)
                            } else {
                                false
                            }
                            if (!inField) {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                            }
                        }
                    }
                }
            }
    ) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "INDEPENDENT PLANNER",
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = p.textMuted
                    )
                    Text(
                        text = "Calendar",
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onJumpToday,
                        shape = RoundedCornerShape(12.dp),
                        color = p.card,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.testTag("calendar_today_btn")
                    ) {
                        Text(
                            text = "Today",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Button(
                        onClick = { onOpenNewTaskForDate(selectedDate) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.accent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("calendar_add_task_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Task", fontFamily = InterFontFamily, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // View Switcher & Heatmap Toggle
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SegmentedTabBar(
                    items = CalendarViewMode.entries,
                    selected = state.calendarView,
                    labelOf = {
                        when (it) {
                            CalendarViewMode.MONTHLY -> "Monthly"
                            CalendarViewMode.WEEKLY -> "Weekly"
                            CalendarViewMode.DAILY -> "Daily"
                        }
                    },
                    onSelect = onSetCalendarView
                )

                Surface(
                    onClick = onToggleHeatmap,
                    shape = RoundedCornerShape(12.dp),
                    color = p.card,
                    border = BorderStroke(
                        1.dp,
                        if (state.calendarShowHeatmap) p.accentBorder else p.border
                    ),
                    modifier = Modifier.testTag("calendar_heatmap_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (state.calendarShowHeatmap) p.accent else p.textSubtle)
                        )
                        Text(
                            text = "Study Heatmap",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (state.calendarShowHeatmap) p.textPrimary else p.textMuted
                        )
                    }
                }
            }
        }

        // Main Calendar Card
        item {
            StudyCard(padding = 14.dp, cornerRadius = 20.dp) {
                // Navigation row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onShiftCalendar(-1) },
                        shape = RoundedCornerShape(10.dp),
                        color = p.bg,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous",
                                tint = p.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Text(
                        text = navTitle,
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    Surface(
                        onClick = { onShiftCalendar(1) },
                        shape = RoundedCornerShape(10.dp),
                        color = p.bg,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next",
                                tint = p.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = Color(0xFFFBBF24), label = "Pending")
                    LegendDot(color = Color(0xFF34D399), label = "Completed")
                    LegendDot(color = Color(0xFFF43F5E), label = "Overdue")
                }

                Spacer(Modifier.height(12.dp))

                when (state.calendarView) {
                    CalendarViewMode.MONTHLY -> MonthlyGrid(
                        state = state,
                        tasksByDate = tasksByDate,
                        cursorCal = cursorCal,
                        todayKey = todayKey,
                        selectedDate = selectedDate,
                        onSelectDate = onSelectDate
                    )
                    CalendarViewMode.WEEKLY -> WeeklyColumns(
                        state = state,
                        tasksByDate = tasksByDate,
                        cursorCal = cursorCal,
                        todayKey = todayKey,
                        selectedDate = selectedDate,
                        onSelectDate = onSelectDate
                    )
                    CalendarViewMode.DAILY -> DailyAgenda(
                        state = state,
                        selectedDate = selectedDate
                    )
                }
            }
        }

        // Selected Date Tasks & Study Journal Card
        item {
            StudyCard(padding = 16.dp, cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateTimeUtils.formatFullDate(selectedDate),
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textPrimary
                        )
                        Text(
                            text = "${dayTasks.size} task${if (dayTasks.size == 1) "" else "s"} • ${DateTimeUtils.formatDurationHM(dayStudySec)} studied",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = p.textMuted
                        )
                    }
                    Surface(
                        onClick = { onOpenNewTaskForDate(selectedDate) },
                        shape = RoundedCornerShape(10.dp),
                        color = p.accentSoft
                    ) {
                        Text(
                            text = "+ Add Task",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                Spacer(Modifier.height(12.dp))

                if (dayTasks.isEmpty()) {
                    Text(
                        text = "No tasks scheduled for this date.",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = p.textSubtle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dayTasks.forEach { task ->
                            TaskRowCard(
                                task = task,
                                goalTitle = state.goals.find { it.id == task.goalId }?.title,
                                todayKey = todayKey,
                                onToggleStatus = { onToggleTaskStatus(task.id) },
                                onReschedule = { onRescheduleTask(task) },
                                onEdit = { onEditTask(task) },
                                onDelete = { onDeleteTask(task.id) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                Spacer(Modifier.height(12.dp))

                // Daily Study Journal (manual minimalist Save button + clear focus on outside touch)
                val hasUnsavedChanges = journalDraft != savedJournal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Daily Study Journal",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(
                            visible = state.journalSavedPulse && !hasUnsavedChanges,
                            enter = fadeIn(tween(120)),
                            exit = fadeOut(tween(140))
                        ) {
                            Text(
                                text = "Saved",
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = p.emerald
                            )
                        }
                        Surface(
                            onClick = {
                                onSaveJournal(selectedDate, journalDraft)
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (hasUnsavedChanges) p.accentSoft else p.bg,
                            border = BorderStroke(
                                1.dp,
                                if (hasUnsavedChanges) p.accentBorder else p.border
                            ),
                            modifier = Modifier.testTag("calendar_journal_save_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Save journal",
                                    tint = if (hasUnsavedChanges) p.accent else p.textMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Save",
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (hasUnsavedChanges) p.accent else p.textMuted
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = journalDraft,
                    onValueChange = { journalDraft = it },
                    placeholder = {
                        Text(
                            text = "Notes, reflections, or daily summary...",
                            fontFamily = InterFontFamily,
                            fontSize = 13.sp,
                            color = p.textSubtle
                        )
                    },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = p.bg,
                        unfocusedContainerColor = p.bg,
                        focusedBorderColor = p.accent,
                        unfocusedBorderColor = p.border,
                        focusedTextColor = p.textPrimary,
                        unfocusedTextColor = p.textSecondary,
                        cursorColor = p.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { journalFieldCoords = it }
                        .onFocusChanged { isJournalFocused = it.isFocused }
                        .testTag("calendar_journal_input")
                )
            }
        }
    }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val p = LocalStudyPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            fontFamily = InterFontFamily,
            fontSize = 10.sp,
            color = p.textMuted
        )
    }
}

@Composable
private fun MonthlyGrid(
    state: StudyUiState,
    tasksByDate: Map<String, List<TaskEntity>>,
    cursorCal: Calendar,
    todayKey: String,
    selectedDate: String,
    onSelectDate: (String) -> Unit
) {
    val p = LocalStudyPalette.current
    val headers = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val y = cursorCal.get(Calendar.YEAR)
    val m = cursorCal.get(Calendar.MONTH)
    val firstDay = Calendar.getInstance().apply { set(y, m, 1, 0, 0, 0) }
    val startOffset = firstDay.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // Sun=0
    val daysInMonth = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
    val goalSec = max(1800L, state.settings.dailyGoalMin * 60L).toFloat()

    val totalCells = startOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            headers.forEach { h ->
                Text(
                    text = h,
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = p.textSubtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (col in 0 until 7) {
                    val cellIdx = row * 7 + col
                    val dayNum = cellIdx - startOffset + 1
                    if (dayNum in 1..daysInMonth) {
                        val c = Calendar.getInstance().apply { set(y, m, dayNum, 0, 0, 0) }
                        val key = DateTimeUtils.formatDateKey(c)
                        val isSel = key == selectedDate
                        val isToday = key == todayKey
                        val studySec = state.totalSecForDate(key)
                        val cellTasks = tasksByDate[key].orEmpty()

                        val cellBg = when {
                            isSel -> p.accent.copy(alpha = 0.22f)
                            state.calendarShowHeatmap && studySec > 0L -> {
                                val a = min(0.65f, max(0.14f, (studySec / goalSec) * 0.55f))
                                p.accent.copy(alpha = a)
                            }
                            else -> p.bg
                        }
                        val cellBorder = when {
                            isSel -> p.accent
                            isToday -> p.emerald.copy(alpha = 0.65f)
                            else -> p.border
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(cellBg)
                                .border(if (isSel) 1.5.dp else 1.dp, cellBorder, RoundedCornerShape(11.dp))
                                .clickable { onSelectDate(key) }
                                .padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dayNum.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = if (isSel || isToday) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isSel -> p.textPrimary
                                    isToday -> p.emerald
                                    else -> p.textSecondary
                                }
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(8.dp)
                            ) {
                                if (cellTasks.isNotEmpty()) {
                                    val show = if (cellTasks.size > 4) cellTasks.take(3) else cellTasks
                                    show.forEach { t ->
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(taskDotColor(t, todayKey))
                                        )
                                    }
                                    if (cellTasks.size > 4) {
                                        Text(
                                            text = "+${cellTasks.size - 3}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = p.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).height(48.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyColumns(
    state: StudyUiState,
    tasksByDate: Map<String, List<TaskEntity>>,
    cursorCal: Calendar,
    todayKey: String,
    selectedDate: String,
    onSelectDate: (String) -> Unit
) {
    val p = LocalStudyPalette.current
    val sunday = DateTimeUtils.getSundayOfWeek(cursorCal, 0)
    val goalSec = max(1800L, state.settings.dailyGoalMin * 60L).toFloat()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (i in 0 until 7) {
            val c = (sunday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val key = DateTimeUtils.formatDateKey(c)
            val isSel = key == selectedDate
            val isToday = key == todayKey
            val studySec = state.totalSecForDate(key)
            val dayTasks = tasksByDate[key].orEmpty()

            val bg = when {
                isSel -> p.accent.copy(alpha = 0.16f)
                state.calendarShowHeatmap && studySec > 0L ->
                    p.accent.copy(alpha = min(0.45f, max(0.12f, (studySec / goalSec) * 0.4f)))
                else -> p.bg
            }
            val bdr = when {
                isSel -> p.accent
                isToday -> p.emerald.copy(alpha = 0.65f)
                else -> p.border
            }

            Column(
                modifier = Modifier
                    .width(90.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .border(if (isSel) 1.5.dp else 1.dp, bdr, RoundedCornerShape(12.dp))
                    .clickable { onSelectDate(key) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = DateTimeUtils.formatShortDayName(c),
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    color = p.textMuted
                )
                Text(
                    text = c.get(Calendar.DAY_OF_MONTH).toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isToday) p.emerald else p.textPrimary
                )
                if (studySec > 0L) {
                    Text(
                        text = DateTimeUtils.formatDurationHM(studySec),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = p.accent
                    )
                }
                dayTasks.take(4).forEach { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(p.card)
                            .border(1.dp, p.border, RoundedCornerShape(6.dp))
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(taskDotColor(t, todayKey))
                        )
                        Text(
                            text = t.title,
                            fontFamily = InterFontFamily,
                            fontSize = 9.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (t.status == "completed") TextDecoration.LineThrough else null,
                            color = if (t.status == "completed") p.textSubtle else p.textSecondary
                        )
                    }
                }
                if (dayTasks.size > 4) {
                    Text(
                        text = "+${dayTasks.size - 4} more",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = p.textMuted
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun DailyAgenda(state: StudyUiState, selectedDate: String) {
    val p = LocalStudyPalette.current
    val sessions = remember(state.sessions, selectedDate) {
        state.sessions.filter { it.dateStr == selectedDate }.sortedBy { it.startTime }
    }
    if (sessions.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(p.bg)
                .border(1.dp, p.border, RoundedCornerShape(12.dp))
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No study sessions logged on this day.",
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                color = p.textMuted
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "STUDY SESSIONS",
            fontFamily = InterFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = p.textMuted
        )
        sessions.forEach { s ->
            val subj = state.subjectById(s.subjectId)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.bg)
                    .border(1.dp, p.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(subj.colorHex, p.accent))
                    )
                    Text(
                        text = subj.name,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${DateTimeUtils.formatTimeHHMM(s.startTime)}–${DateTimeUtils.formatTimeHHMM(s.endTime)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = p.textSubtle
                    )
                }
                Text(
                    text = DateTimeUtils.formatDurationHM(s.durationSec),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.accent
                )
            }
        }
    }
}

fun taskDotColor(task: TaskEntity, todayKey: String): Color = when {
    task.status == "completed" -> Color(0xFF34D399)
    DateTimeUtils.isTaskOverdue(task, todayKey) -> Color(0xFFF43F5E)
    else -> Color(0xFFFBBF24)
}
