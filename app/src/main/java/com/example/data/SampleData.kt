package com.example.data

import java.util.Calendar
import java.util.UUID

object SampleData {
    val defaultSubjects: List<SubjectEntity> = listOf(
        SubjectEntity(id = "subj_math", name = "Mathematics", colorHex = "#4F7DF3", sortOrder = 0),
        SubjectEntity(id = "subj_cs", name = "Computer Science", colorHex = "#22C55E", sortOrder = 1),
        SubjectEntity(id = "subj_phys", name = "Physics", colorHex = "#A855F7", sortOrder = 2),
        SubjectEntity(id = "subj_lit", name = "Literature", colorHex = "#F59E0B", sortOrder = 3)
    )

    data class SeedBundle(
        val subjects: List<SubjectEntity>,
        val sessions: List<StudySessionEntity>,
        val goals: List<GoalEntity>,
        val tasks: List<TaskEntity>,
        val journals: List<JournalEntryEntity>
    )

    fun createSampleBundle(): SeedBundle {
        val now = Calendar.getInstance()
        val nowMs = System.currentTimeMillis()
        val todayKey = DateTimeUtils.formatDateKey(now)
        val sessions = mutableListOf<StudySessionEntity>()

        fun addSession(daysAgo: Int, hour: Int, minute: Int, durationMin: Int, subjectId: String) {
            val c = Calendar.getInstance().apply {
                set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH), hour, minute, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_MONTH, -daysAgo)
            }
            val start = c.timeInMillis
            val dur = durationMin * 60L
            sessions.add(
                StudySessionEntity(
                    id = "sess_${daysAgo}_${hour}_${minute}_${UUID.randomUUID().toString().take(4)}",
                    subjectId = subjectId,
                    startTime = start,
                    endTime = start + dur * 1000L,
                    durationSec = dur,
                    dateStr = DateTimeUtils.formatDateKey(c)
                )
            )
        }

        // Exact 10-day sample sessions from index.html
        addSession(0, 8, 30, 55, "subj_math")
        addSession(0, 10, 15, 65, "subj_cs")
        addSession(0, 14, 0, 45, "subj_phys")

        addSession(1, 9, 0, 75, "subj_cs")
        addSession(1, 13, 30, 60, "subj_math")
        addSession(1, 17, 0, 50, "subj_lit")

        addSession(2, 8, 15, 65, "subj_math")
        addSession(2, 11, 0, 55, "subj_phys")
        addSession(2, 19, 30, 45, "subj_cs")

        addSession(3, 10, 0, 90, "subj_cs")
        addSession(3, 15, 15, 60, "subj_math")

        addSession(4, 9, 30, 50, "subj_lit")
        addSession(4, 14, 20, 80, "subj_math")
        addSession(4, 20, 0, 40, "subj_phys")

        addSession(5, 8, 45, 70, "subj_phys")
        addSession(5, 16, 0, 55, "subj_cs")

        addSession(6, 11, 0, 60, "subj_math")
        addSession(6, 18, 0, 45, "subj_lit")

        addSession(7, 9, 0, 65, "subj_cs")
        addSession(8, 14, 0, 80, "subj_math")
        addSession(9, 10, 30, 55, "subj_phys")

        val goals = listOf(
            GoalEntity(
                id = "goal_1",
                title = "Master Calculus & Linear Algebra",
                description = "Complete problem sets and review core proofs before finals.",
                startDate = DateTimeUtils.dayOffsetKey(-7, now),
                targetDate = DateTimeUtils.dayOffsetKey(14, now),
                priority = "High",
                category = "Exam Prep",
                status = "active",
                createdAt = nowMs - 86_400_000L * 7
            ),
            GoalEntity(
                id = "goal_2",
                title = "Build Algorithms Portfolio",
                description = "Implement graphs, dynamic programming, and sorting visualizations.",
                startDate = DateTimeUtils.dayOffsetKey(-4, now),
                targetDate = DateTimeUtils.dayOffsetKey(21, now),
                priority = "Medium",
                category = "Project",
                status = "active",
                createdAt = nowMs - 86_400_000L * 4
            )
        )

        val tasks = listOf(
            TaskEntity(
                id = "task_1",
                title = "Solve Integration by Parts Worksheet",
                description = "Complete questions 1–20 and double-check substitutions.",
                scheduledDate = todayKey,
                deadline = todayKey,
                priority = "High",
                category = "Study",
                goalId = "goal_1",
                status = "completed",
                completedAt = nowMs - 3_600_000L * 2
            ),
            TaskEntity(
                id = "task_2",
                title = "Implement Dijkstra Shortest Path",
                description = "Write clean priority-queue version and unit tests.",
                scheduledDate = todayKey,
                deadline = DateTimeUtils.dayOffsetKey(1, now),
                priority = "Medium",
                category = "Project",
                goalId = "goal_2",
                status = "pending"
            ),
            TaskEntity(
                id = "task_3",
                title = "Review Electromagnetism Lecture Notes",
                description = "Summarize Maxwell equations on one cheat sheet.",
                scheduledDate = DateTimeUtils.dayOffsetKey(-1, now),
                deadline = DateTimeUtils.dayOffsetKey(-1, now),
                priority = "High",
                category = "Exam Prep",
                goalId = "goal_1",
                status = "pending"
            ),
            TaskEntity(
                id = "task_4",
                title = "Draft Literature Essay Outline",
                description = "Outline thesis statement and three supporting sections.",
                scheduledDate = DateTimeUtils.dayOffsetKey(2, now),
                deadline = DateTimeUtils.dayOffsetKey(3, now),
                priority = "Low",
                category = "Study",
                goalId = "",
                status = "pending"
            )
        )

        val journals = listOf(
            JournalEntryEntity(
                dateStr = todayKey,
                content = "Focused well during the morning math and CS blocks. Need to finish Dijkstra implementation tonight."
            )
        )

        return SeedBundle(defaultSubjects, sessions, goals, tasks, journals)
    }
}
