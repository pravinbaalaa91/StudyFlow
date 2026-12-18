package com.example.data

import com.example.ui.theme.StudyThemes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class StudyRepository(
    private val dao: StudyDao,
    private val settingsStore: SettingsStore
) {
    val subjectsFlow: Flow<List<SubjectEntity>> = dao.observeSubjects()
    val sessionsFlow: Flow<List<StudySessionEntity>> = dao.observeSessions()
    val goalsFlow: Flow<List<GoalEntity>> = dao.observeGoals()
    val tasksFlow: Flow<List<TaskEntity>> = dao.observeTasks()
    val journalsFlow: Flow<Map<String, String>> = dao.observeJournals().map { list ->
        list.associate { it.dateStr to it.content }
    }
    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    suspend fun initializeIfNeeded() {
        val initialized = settingsStore.isInitialized()
        if (!initialized) {
            val seed = SampleData.createSampleBundle()
            dao.insertSubjects(seed.subjects)
            dao.insertSessions(seed.sessions)
            dao.insertGoals(seed.goals)
            dao.insertTasks(seed.tasks)
            dao.insertJournals(seed.journals)
            settingsStore.updateSettings(AppSettings(isSample = true))
        } else {
            val subjects = dao.getAllSubjects()
            if (subjects.isEmpty()) {
                dao.insertSubjects(SampleData.defaultSubjects)
                settingsStore.edit { it.copy(activeSubjectId = SampleData.defaultSubjects.first().id) }
            }
        }
    }

    // Settings
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) =
        settingsStore.edit(transform)

    suspend fun markNotSample() =
        settingsStore.edit { if (it.isSample) it.copy(isSample = false) else it }

    // Subjects
    suspend fun addSubject(subject: SubjectEntity) {
        dao.insertSubject(subject)
        settingsStore.edit { it.copy(activeSubjectId = subject.id) }
    }

    suspend fun deleteSubject(id: String) {
        val current = dao.getAllSubjects()
        if (current.size <= 1) return
        dao.deleteSubjectById(id)
        val remaining = current.filter { it.id != id }
        settingsStore.edit { s ->
            if (s.activeSubjectId == id) s.copy(activeSubjectId = remaining.first().id) else s
        }
    }

    // Sessions
    suspend fun saveSession(session: StudySessionEntity, markUserData: Boolean = true) {
        dao.insertSession(session)
        if (markUserData) markNotSample()
    }

    suspend fun deleteSession(id: String) = dao.deleteSessionById(id)

    // Goals
    suspend fun saveGoal(goal: GoalEntity, isNew: Boolean) {
        dao.insertGoal(goal)
        if (isNew) markNotSample()
    }

    suspend fun deleteGoal(id: String) {
        dao.unlinkTasksFromGoal(id)
        dao.deleteGoalById(id)
    }

    // Tasks
    suspend fun saveTask(task: TaskEntity, isNew: Boolean) {
        dao.insertTask(task)
        if (isNew) markNotSample()
    }

    suspend fun deleteTask(id: String) = dao.deleteTaskById(id)

    // Journal
    suspend fun saveJournal(dateStr: String, content: String) {
        if (content.isBlank()) {
            dao.deleteJournalByDate(dateStr)
        } else {
            dao.upsertJournal(JournalEntryEntity(dateStr, content, System.currentTimeMillis()))
        }
    }

    // Clear All (preserves active theme just like index.html)
    suspend fun clearAllData() {
        val currentTheme = settingsStore.getCurrentSettings().themeId
        dao.clearSessions()
        dao.clearGoals()
        dao.clearTasks()
        dao.clearJournals()
        dao.clearSubjects()
        dao.insertSubjects(SampleData.defaultSubjects)
        settingsStore.updateSettings(
            AppSettings(
                themeId = currentTheme,
                activeSubjectId = SampleData.defaultSubjects.first().id,
                isSample = false
            )
        )
    }

    // Export Backup JSON matching the exact schema of index.html
    suspend fun exportBackupJson(): String {
        val settings = settingsStore.getCurrentSettings()
        val subjects = dao.getAllSubjects()
        val sessions = dao.getAllSessions()
        val goals = dao.getAllGoals()
        val tasks = dao.getAllTasks()
        val journals = dao.getAllJournals()

        val root = JSONObject()
        root.put("isSample", false)
        root.put("activeSubjectId", settings.activeSubjectId)

        val subjArr = JSONArray()
        subjects.forEach { s ->
            subjArr.put(JSONObject().apply {
                put("id", s.id)
                put("name", s.name)
                put("color", s.colorHex)
            })
        }
        root.put("subjects", subjArr)

        val sessArr = JSONArray()
        sessions.forEach { s ->
            sessArr.put(JSONObject().apply {
                put("id", s.id)
                put("subjectId", s.subjectId)
                put("startTime", s.startTime)
                put("endTime", s.endTime)
                put("duration", s.durationSec)
                put("dateStr", s.dateStr)
            })
        }
        root.put("sessions", sessArr)

        val journalsObj = JSONObject()
        journals.forEach { j -> journalsObj.put(j.dateStr, j.content) }
        root.put("journals", journalsObj)

        val goalsArr = JSONArray()
        goals.forEach { g ->
            goalsArr.put(JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("description", g.description)
                put("startDate", g.startDate)
                put("targetDate", g.targetDate)
                put("priority", g.priority)
                put("category", g.category)
                put("status", g.status)
                put("createdAt", g.createdAt)
            })
        }
        root.put("goals", goalsArr)

        val tasksArr = JSONArray()
        tasks.forEach { t ->
            tasksArr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("description", t.description)
                put("scheduledDate", t.scheduledDate)
                put("deadline", t.deadline)
                put("priority", t.priority)
                put("category", t.category)
                put("goalId", t.goalId)
                put("status", t.status)
                put("completedAt", t.completedAt ?: JSONObject.NULL)
                put("reminderAt", t.reminderAt)
                put("reminderFired", t.reminderFired)
            })
        }
        root.put("tasks", tasksArr)

        val settingsObj = JSONObject().apply {
            put("dailyGoalMin", settings.dailyGoalMin)
            put("theme", settings.themeId)
            put("soundEnabled", settings.soundEnabled)
            put("keepScreenAwake", settings.keepScreenAwake)
            put("hapticsEnabled", settings.hapticsEnabled)
            put("breakSound", settings.breakSound)
            put("goalSound", settings.goalSound)
            put("taskSound", settings.taskSound)
            put("breakReminderEnabled", settings.breakReminderEnabled)
            put("breakIntervalMin", settings.breakIntervalMin)
            put("breakDurationMin", settings.breakDurationMin)
            put("breakIntervalPresets", JSONArray(settings.breakIntervalPresets))
            put("breakDurationPresets", JSONArray(settings.breakDurationPresets))
            put("templeBellDefaultApplied", settings.templeBellDefaultApplied)
        }
        root.put("settings", settingsObj)
        return root.toString(2)
    }

    // Import Backup JSON (100% compatible with index.html backup exports)
    suspend fun importBackupJson(rawJson: String): Result<Unit> {
        return try {
            val root = JSONObject(rawJson)
            val parsedSubjects = mutableListOf<SubjectEntity>()
            root.optJSONArray("subjects")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val name = o.optString("name").ifBlank { "Subject" }
                    val color = o.optString("color").ifBlank { "#4F7DF3" }
                    parsedSubjects.add(SubjectEntity(id, name, color, i))
                }
            }
            val finalSubjects = parsedSubjects.ifEmpty { SampleData.defaultSubjects }

            val parsedSessions = mutableListOf<StudySessionEntity>()
            root.optJSONArray("sessions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { "sess_imp_$i" }
                    val startTime = o.optLong("startTime", 0L)
                    val duration = o.optLong("duration", 0L)
                    if (duration <= 0L) continue
                    val endTime = o.optLong("endTime", startTime + duration * 1000L)
                    val dateStr = o.optString("dateStr").ifBlank {
                        DateTimeUtils.formatDateKey(java.util.Date(startTime))
                    }
                    parsedSessions.add(
                        StudySessionEntity(
                            id = id,
                            subjectId = o.optString("subjectId", finalSubjects.first().id),
                            startTime = startTime,
                            endTime = endTime,
                            durationSec = duration,
                            dateStr = dateStr
                        )
                    )
                }
            }

            val parsedGoals = mutableListOf<GoalEntity>()
            root.optJSONArray("goals")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { "goal_imp_$i" }
                    val title = o.optString("title").ifBlank { continue }
                    parsedGoals.add(
                        GoalEntity(
                            id = id,
                            title = title,
                            description = o.optString("description", ""),
                            startDate = o.optString("startDate", ""),
                            targetDate = o.optString("targetDate", ""),
                            priority = o.optString("priority", "Medium"),
                            category = o.optString("category", "Study"),
                            status = o.optString("status", "active"),
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            val parsedTasks = mutableListOf<TaskEntity>()
            root.optJSONArray("tasks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { "task_imp_$i" }
                    val title = o.optString("title").ifBlank { continue }
                    val completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt")
                    parsedTasks.add(
                        TaskEntity(
                            id = id,
                            title = title,
                            description = o.optString("description", ""),
                            scheduledDate = o.optString("scheduledDate", ""),
                            deadline = o.optString("deadline", ""),
                            priority = o.optString("priority", "Medium"),
                            category = o.optString("category", "Study"),
                            goalId = o.optString("goalId", ""),
                            status = o.optString("status", "pending"),
                            completedAt = completedAt,
                            reminderAt = o.optString("reminderAt", ""),
                            reminderFired = o.optBoolean("reminderFired", false)
                        )
                    )
                }
            }

            val parsedJournals = mutableListOf<JournalEntryEntity>()
            root.optJSONObject("journals")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val text = obj.optString(key, "")
                    if (text.isNotBlank()) parsedJournals.add(JournalEntryEntity(key, text))
                }
            }

            val sObj = root.optJSONObject("settings")
            val activeSubjRaw = root.optString("activeSubjectId", finalSubjects.first().id)
            val activeSubj = if (finalSubjects.any { it.id == activeSubjRaw }) activeSubjRaw else finalSubjects.first().id

            fun jsonIntList(arr: JSONArray?, fallback: List<Int>): List<Int> {
                if (arr == null || arr.length() == 0) return fallback
                return (0 until arr.length())
                    .mapNotNull { arr.optInt(it, -1).takeIf { v -> v in 1..300 } }
                    .distinct()
                    .sorted()
                    .take(StudyConstants.MAX_BREAK_SNIPPETS)
                    .ifEmpty { fallback }
            }

            val rawTheme = sObj?.optString("theme", "midnight_blue") ?: "midnight_blue"
            val validTheme = if (StudyThemes.ALL.any { it.id == rawTheme }) rawTheme else "midnight_blue"
            val newSettings = AppSettings(
                dailyGoalMin = (sObj?.optInt("dailyGoalMin", 240) ?: 240).coerceAtLeast(5),
                themeId = validTheme,
                activeSubjectId = activeSubj,
                isSample = false,
                soundEnabled = sObj?.optBoolean("soundEnabled", true) ?: true,
                keepScreenAwake = sObj?.optBoolean("keepScreenAwake", true) ?: true,
                hapticsEnabled = sObj?.optBoolean("hapticsEnabled", true) ?: true,
                breakSound = sObj?.optString("breakSound", "temple_bell") ?: "temple_bell",
                goalSound = sObj?.optString("goalSound", "ascending") ?: "ascending",
                taskSound = sObj?.optString("taskSound", "gentle_bell") ?: "gentle_bell",
                breakReminderEnabled = sObj?.optBoolean("breakReminderEnabled", true) ?: true,
                breakIntervalMin = (sObj?.optInt("breakIntervalMin", 60) ?: 60).coerceIn(1, 300),
                breakDurationMin = (sObj?.optInt("breakDurationMin", 5) ?: 5).coerceIn(1, 300),
                breakIntervalPresets = jsonIntList(sObj?.optJSONArray("breakIntervalPresets"), listOf(20, 30, 45, 60)),
                breakDurationPresets = jsonIntList(sObj?.optJSONArray("breakDurationPresets"), listOf(5, 10, 15)),
                templeBellDefaultApplied = true
            )

            dao.clearSessions()
            dao.clearGoals()
            dao.clearTasks()
            dao.clearJournals()
            dao.clearSubjects()

            dao.insertSubjects(finalSubjects)
            dao.insertSessions(parsedSessions)
            dao.insertGoals(parsedGoals)
            dao.insertTasks(parsedTasks)
            dao.insertJournals(parsedJournals)
            settingsStore.updateSettings(newSettings)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
