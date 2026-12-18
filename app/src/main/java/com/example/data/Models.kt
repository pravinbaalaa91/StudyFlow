package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val startTime: Long,
    val endTime: Long,
    val durationSec: Long,
    val dateStr: String
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val startDate: String = "",
    val targetDate: String = "",
    val priority: String = "Medium", // High, Medium, Low
    val category: String = "Study",
    val status: String = "active", // active, completed, archived
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val scheduledDate: String = "",
    val deadline: String = "",
    val priority: String = "Medium", // High, Medium, Low
    val category: String = "Study",
    val goalId: String = "",
    val status: String = "pending", // pending, completed
    val completedAt: Long? = null,
    val reminderAt: String = "", // yyyy-MM-ddTHH:mm
    val reminderFired: Boolean = false
)

@Entity(tableName = "journals")
data class JournalEntryEntity(
    @PrimaryKey val dateStr: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

data class AppSettings(
    val dailyGoalMin: Int = 240,
    val themeId: String = "midnight_blue",
    val activeSubjectId: String = "subj_math",
    val isSample: Boolean = false,
    val soundEnabled: Boolean = true,
    val keepScreenAwake: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val breakSound: String = "temple_bell",
    val goalSound: String = "ascending",
    val taskSound: String = "gentle_bell",
    val breakReminderEnabled: Boolean = true,
    val breakIntervalMin: Int = 60,
    val breakDurationMin: Int = 5,
    val breakIntervalPresets: List<Int> = listOf(20, 30, 45, 60),
    val breakDurationPresets: List<Int> = listOf(5, 10, 15),
    val templeBellDefaultApplied: Boolean = true
)

data class SoundPreset(val id: String, val label: String)

object StudyConstants {
    const val MAX_BREAK_SNIPPETS = 5

    val SUBJECT_COLORS = listOf(
        "#4F7DF3", "#22C55E", "#F59E0B", "#A855F7",
        "#F43F5E", "#06B6D4", "#EC4899", "#14B8A6"
    )

    val PRIORITIES = listOf("High", "Medium", "Low")
    val GOAL_CATEGORIES = listOf("Study", "Exam Prep", "Project", "Personal", "Health")
    val TASK_CATEGORIES = listOf("Study", "Exam Prep", "Project", "Personal")
    val GOAL_STATUSES = listOf("active", "completed", "archived")

    val SOUND_PRESETS = listOf(
        SoundPreset("temple_bell", "Temple Bell (Ghanta)"),
        SoundPreset("announcement_chime", "Announcement Chime (PA)"),
        SoundPreset("airport_ding_dong", "Ding-Dong Announcement"),
        SoundPreset("high_bell", "High Desk Bell"),
        SoundPreset("school_bell", "Classic Ring Bell"),
        SoundPreset("double_ding", "Double High Ding"),
        SoundPreset("bright_chime", "Bright Alert Ring"),
        SoundPreset("gentle_bell", "Gentle Bell"),
        SoundPreset("zen_bowl", "Zen Singing Bowl"),
        SoundPreset("marimba", "Soft Marimba"),
        SoundPreset("crystal", "Crystal Arpeggio"),
        SoundPreset("digital_ping", "Minimal Ping"),
        SoundPreset("lofi_chord", "Warm Lo-Fi Chord"),
        SoundPreset("ascending", "Rising Chime"),
        SoundPreset("none", "Silent (Off)")
    )
}

object DateTimeUtils {
    private fun cal(timeMs: Long = System.currentTimeMillis()): Calendar =
        Calendar.getInstance().apply { timeInMillis = timeMs }

    fun formatDateKey(date: Date = Date()): String {
        val c = Calendar.getInstance().apply { time = date }
        return formatDateKey(c)
    }

    fun formatDateKey(c: Calendar): String {
        val y = c.get(Calendar.YEAR)
        val m = c.get(Calendar.MONTH) + 1
        val d = c.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun parseDateKey(dateStr: String): Calendar {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        val parts = dateStr.split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                c.set(y, (m - 1).coerceIn(0, 11), d.coerceIn(1, 31))
            }
        }
        return c
    }

    fun dayOffsetKey(offsetDays: Int, base: Calendar = Calendar.getInstance()): String {
        val c = (base.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, offsetDays)
        }
        return formatDateKey(c)
    }

    fun getMondayOfWeek(ref: Calendar = Calendar.getInstance(), weekOffset: Int = 0): Calendar {
        val c = Calendar.getInstance().apply {
            set(ref.get(Calendar.YEAR), ref.get(Calendar.MONTH), ref.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Sunday=1, Monday=2 ... Saturday=7 -> diffToMon: Mon=0, Tue=1 ... Sun=6
        val dow = c.get(Calendar.DAY_OF_WEEK)
        val diffToMon = (dow + 5) % 7
        c.add(Calendar.DAY_OF_MONTH, -diffToMon + weekOffset * 7)
        return c
    }

    fun getSundayOfWeek(ref: Calendar = Calendar.getInstance(), weekOffset: Int = 0): Calendar {
        val c = Calendar.getInstance().apply {
            set(ref.get(Calendar.YEAR), ref.get(Calendar.MONTH), ref.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Calendar.SUNDAY=1 .. Calendar.SATURDAY=7 -> diffToSun: Sun=0, Mon=1 .. Sat=6
        val diffToSun = c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        c.add(Calendar.DAY_OF_MONTH, -diffToSun + weekOffset * 7)
        return c
    }

    fun formatClockHMS(totalSec: Long): String {
        val sec = totalSec.coerceAtLeast(0L)
        val h = sec / 3600L
        val m = (sec % 3600L) / 60L
        val s = sec % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun formatDurationHM(totalSec: Long): String {
        val sec = totalSec.coerceAtLeast(0L)
        val h = sec / 3600L
        val m = (sec % 3600L) / 60L
        return String.format(Locale.US, "%dh %02dm", h, m)
    }

    fun formatTimeHHMM(timestampMs: Long): String {
        val c = cal(timestampMs)
        return String.format(Locale.US, "%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
    }

    fun formatHeaderDate(date: Date = Date()): String =
        SimpleDateFormat("EEEE, MMM d", Locale.US).format(date)

    fun formatFullDate(dateStr: String): String =
        SimpleDateFormat("EEEE, MMM d, yyyy", Locale.US).format(parseDateKey(dateStr).time)

    fun formatLongDate(dateStr: String): String =
        SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US).format(parseDateKey(dateStr).time)

    fun formatShortWeekdayDate(dateStr: String): String =
        SimpleDateFormat("EEE, MMM d", Locale.US).format(parseDateKey(dateStr).time)

    fun formatShortMonthDay(cal: Calendar): String =
        SimpleDateFormat("MMM d", Locale.US).format(cal.time)

    fun formatMonthYear(cal: Calendar): String =
        SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)

    fun formatShortDayName(cal: Calendar): String =
        SimpleDateFormat("EEE", Locale.US).format(cal.time)

    fun formatCompletedTimestamp(timestampMs: Long): String =
        SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(timestampMs))

    fun hourOfDay(timestampMs: Long): Int = cal(timestampMs).get(Calendar.HOUR_OF_DAY)

    fun parseReminderMillis(reminderAt: String): Long? {
        if (reminderAt.isBlank()) return null
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
            fmt.parse(reminderAt.take(16))?.time
        } catch (_: Exception) {
            null
        }
    }

    fun isTaskOverdue(task: TaskEntity, todayKey: String = formatDateKey()): Boolean {
        if (task.status == "completed" || task.deadline.isBlank()) return false
        return task.deadline < todayKey
    }

    fun midnightStartMillis(nowMs: Long = System.currentTimeMillis()): Long {
        val c = cal(nowMs)
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun daysBetween(earlierKey: String, laterKey: String): Int {
        val e = parseDateKey(earlierKey).timeInMillis
        val l = parseDateKey(laterKey).timeInMillis
        return kotlin.math.round((l - e) / 86_400_000.0).toInt()
    }
}
