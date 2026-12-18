package com.example.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DateTimeUtils
import com.example.data.GoalEntity
import com.example.data.StudyConstants
import com.example.data.SubjectEntity
import com.example.data.TaskEntity
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStudyPalette
import com.example.ui.theme.parseHexColor
import java.util.Calendar
import java.util.Locale

@Composable
private fun ModalFrame(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val p = LocalStudyPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(p.card)
                .border(1.dp, p.border, RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontFamily = InterFontFamily, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                    if (!subtitle.isNullOrBlank()) {
                        Text(subtitle, fontFamily = InterFontFamily, fontSize = 11.sp, color = p.textMuted)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = p.textMuted, modifier = Modifier.size(20.dp))
                }
            }
            content()
        }
    }
}

@Composable
private fun ModalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    minLines: Int = 1,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontFamily = InterFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = p.textMuted)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { if (placeholder.isNotEmpty()) Text(placeholder, fontSize = 12.sp, color = p.textSubtle) },
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = p.bg,
                unfocusedContainerColor = p.bg,
                focusedBorderColor = p.accent,
                unfocusedBorderColor = p.border,
                focusedTextColor = p.textPrimary,
                unfocusedTextColor = p.textSecondary,
                cursorColor = p.accent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ModalDropdown(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontFamily = InterFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = p.textMuted)
        Box {
            Surface(
                onClick = { expanded = true },
                shape = RoundedCornerShape(12.dp),
                color = p.bg,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedText,
                        fontSize = 12.sp,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = p.textMuted, modifier = Modifier.size(16.dp))
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, containerColor = p.card) {
                options.forEach { (key, title) ->
                    DropdownMenuItem(
                        text = { Text(title, fontSize = 12.sp, color = p.textPrimary) },
                        onClick = {
                            expanded = false
                            onSelect(key)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DatePickerField(
    label: String,
    dateStr: String,
    onDatePicked: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val ctx = LocalContext.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontFamily = InterFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = p.textMuted)
        Surface(
            onClick = {
                val cal = DateTimeUtils.parseDateKey(dateStr.ifBlank { DateTimeUtils.formatDateKey() })
                DatePickerDialog(
                    ctx,
                    { _, y, m, d ->
                        onDatePicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            },
            shape = RoundedCornerShape(12.dp),
            color = p.bg,
            border = BorderStroke(1.dp, p.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = p.textMuted, modifier = Modifier.size(14.dp))
                Text(
                    text = dateStr.ifBlank { "Pick date" },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = if (dateStr.isBlank()) p.textSubtle else p.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TimePickerField(
    label: String,
    timeStr: String,
    onTimePicked: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val ctx = LocalContext.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontFamily = InterFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = p.textMuted)
        Surface(
            onClick = {
                val parts = timeStr.split(":")
                val hh = parts.getOrNull(0)?.toIntOrNull() ?: 10
                val mm = parts.getOrNull(1)?.toIntOrNull() ?: 0
                TimePickerDialog(
                    ctx,
                    { _, hour, minute ->
                        onTimePicked(String.format(Locale.US, "%02d:%02d", hour, minute))
                    },
                    hh,
                    mm,
                    true
                ).show()
            },
            shape = RoundedCornerShape(12.dp),
            color = p.bg,
            border = BorderStroke(1.dp, p.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = p.textMuted, modifier = Modifier.size(14.dp))
                Text(
                    text = timeStr,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = p.textPrimary
                )
            }
        }
    }
}

// 1. Subject Manager Modal
@Composable
fun SubjectManagerDialog(
    subjects: List<SubjectEntity>,
    activeSubjectId: String,
    onSelect: (String) -> Unit,
    onAdd: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    var newName by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(StudyConstants.SUBJECT_COLORS.first()) }

    ModalFrame(title = "Select Subject", onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subjects.forEach { subj ->
                val isSel = subj.id == activeSubjectId
                val color = parseHexColor(subj.colorHex, p.accent)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSel) p.accentSoft else p.bg)
                        .border(1.dp, if (isSel) p.accent else p.border, RoundedCornerShape(12.dp))
                        .clickable {
                            onSelect(subj.id)
                            onDismiss()
                        }
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                        Text(subj.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (subjects.size > 1) {
                        IconButton(onClick = { onDelete(subj.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Outlined.Close, contentDescription = "Delete subject", tint = p.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newName,
                onValueChange = { if (it.length <= 24) newName = it },
                placeholder = { Text("Add new subject...", fontSize = 13.sp, color = p.textSubtle) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = p.bg,
                    unfocusedContainerColor = p.bg,
                    focusedBorderColor = p.accent,
                    unfocusedBorderColor = p.border,
                    focusedTextColor = p.textPrimary,
                    unfocusedTextColor = p.textSecondary
                ),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (newName.isNotBlank()) {
                        onAdd(newName, selectedColor)
                        newName = ""
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                modifier = Modifier.height(50.dp)
            ) {
                Text("Add", fontWeight = FontWeight.SemiBold)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StudyConstants.SUBJECT_COLORS.forEach { hex ->
                val isPick = hex == selectedColor
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(hex))
                        .then(
                            if (isPick) Modifier.border(2.5.dp, Color.White, CircleShape)
                            else Modifier
                        )
                        .clickable { selectedColor = hex }
                )
            }
        }
    }
}

// 2. Daily Study Goal Modal
@Composable
fun DailyGoalDialog(
    currentMinutes: Int,
    onSave: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    var hoursText by remember { mutableStateOf((currentMinutes / 60).toString()) }
    var minsText by remember { mutableStateOf((currentMinutes % 60).toString()) }

    ModalFrame(title = "Daily Study Goal", onDismiss = onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ModalTextField(
                value = hoursText,
                onValueChange = { hoursText = it.filter(Char::isDigit).take(2) },
                label = "Hours",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
            ModalTextField(
                value = minsText,
                onValueChange = { minsText = it.filter(Char::isDigit).take(2) },
                label = "Minutes",
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f)
            )
        }
        Button(
            onClick = {
                onSave(hoursText.toIntOrNull() ?: 0, minsText.toIntOrNull() ?: 0)
                onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Save Goal", fontWeight = FontWeight.SemiBold)
        }
    }
}

// 3. Manual Log Session Modal
@Composable
fun ManualLogDialog(
    subjects: List<SubjectEntity>,
    defaultSubjectId: String,
    todayKey: String,
    onSave: (String, String, String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    var subjectId by remember { mutableStateOf(defaultSubjectId) }
    var dateStr by remember { mutableStateOf(todayKey) }
    var timeStr by remember { mutableStateOf("10:00") }
    var durationText by remember { mutableStateOf("45") }

    ModalFrame(title = "Log Study Session", onDismiss = onDismiss) {
        ModalDropdown(
            label = "Subject",
            selectedText = subjects.find { it.id == subjectId }?.name ?: "Select",
            options = subjects.map { it.id to it.name },
            onSelect = { subjectId = it }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DatePickerField("Date", dateStr, { dateStr = it }, Modifier.weight(1f))
            TimePickerField("Start Time", timeStr, { timeStr = it }, Modifier.weight(1f))
        }
        ModalTextField(
            value = durationText,
            onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
            label = "Duration (minutes)",
            keyboardType = KeyboardType.Number
        )
        Button(
            onClick = {
                onSave(subjectId, dateStr, timeStr, durationText.toIntOrNull() ?: 0)
                onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Add Session", fontWeight = FontWeight.SemiBold)
        }
    }
}

// 4. Create / Edit Goal Modal
@Composable
fun GoalFormDialog(
    existing: GoalEntity?,
    todayKey: String,
    onSave: (String?, String, String, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    val defaultTarget = remember(todayKey) {
        DateTimeUtils.dayOffsetKey(14, DateTimeUtils.parseDateKey(todayKey))
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var startDate by remember { mutableStateOf(existing?.startDate?.ifBlank { todayKey } ?: todayKey) }
    var targetDate by remember { mutableStateOf(existing?.targetDate?.ifBlank { defaultTarget } ?: defaultTarget) }
    var priority by remember { mutableStateOf(existing?.priority ?: "Medium") }
    var category by remember { mutableStateOf(existing?.category ?: "Study") }
    var status by remember { mutableStateOf(existing?.status ?: "active") }

    ModalFrame(
        title = if (existing == null) "New Goal" else "Edit Goal",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModalTextField(title, { title = it }, "Goal Title *", "e.g., Master Calculus II")
            ModalTextField(desc, { desc = it }, "Description", "What does success look like?", singleLine = false, minLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField("Start Date", startDate, { startDate = it }, Modifier.weight(1f))
                DatePickerField("Target Date", targetDate, { targetDate = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModalDropdown("Priority", priority, StudyConstants.PRIORITIES.map { it to it }, { priority = it }, Modifier.weight(1f))
                ModalDropdown("Category", category, StudyConstants.GOAL_CATEGORIES.map { it to it }, { category = it }, Modifier.weight(1f))
                ModalDropdown(
                    "Status",
                    status.replaceFirstChar { it.uppercase() },
                    StudyConstants.GOAL_STATUSES.map { it to it.replaceFirstChar { ch -> ch.uppercase() } },
                    { status = it },
                    Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    onSave(existing?.id, title, desc, startDate, targetDate, priority, category, status)
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Save Goal", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// 5. Create / Edit Task Modal
@Composable
fun TaskFormDialog(
    existing: TaskEntity?,
    goals: List<GoalEntity>,
    defaultDate: String,
    defaultGoalId: String,
    onSave: (String?, String, String, String, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    val ctx = LocalContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    var scheduledDate by remember { mutableStateOf(existing?.scheduledDate ?: defaultDate) }
    var deadline by remember { mutableStateOf(existing?.deadline ?: defaultDate) }
    var priority by remember { mutableStateOf(existing?.priority ?: "Medium") }
    var category by remember { mutableStateOf(existing?.category ?: "Study") }
    var goalId by remember { mutableStateOf(existing?.goalId ?: defaultGoalId) }
    var reminderAt by remember { mutableStateOf(existing?.reminderAt ?: "") }

    ModalFrame(
        title = if (existing == null) "New Task" else "Edit Task",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ModalTextField(title, { title = it }, "Task Title *", "e.g., Solve Chapter 4 Exercises")
            ModalTextField(desc, { desc = it }, "Description", "Optional details...", singleLine = false, minLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField("Scheduled Date", scheduledDate, { scheduledDate = it }, Modifier.weight(1f))
                DatePickerField("Deadline", deadline, { deadline = it }, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModalDropdown("Priority", priority, StudyConstants.PRIORITIES.map { it to it }, { priority = it }, Modifier.weight(1f))
                ModalDropdown("Category", category, StudyConstants.TASK_CATEGORIES.map { it to it }, { category = it }, Modifier.weight(1f))
            }
            val goalOptions = listOf("" to "None") + goals.map { it.id to it.title }
            ModalDropdown(
                label = "Associate Goal",
                selectedText = goals.find { it.id == goalId }?.title ?: "None",
                options = goalOptions,
                onSelect = { goalId = it }
            )
            // Optional Reminder Date & Time picker
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reminder (Optional)", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = p.textMuted)
                    if (reminderAt.isNotBlank()) {
                        Text(
                            text = "Clear",
                            fontSize = 11.sp,
                            color = p.rose,
                            modifier = Modifier.clickable { reminderAt = "" }
                        )
                    }
                }
                Surface(
                    onClick = {
                        val cal = Calendar.getInstance()
                        DatePickerDialog(
                            ctx,
                            { _, y, m, d ->
                                TimePickerDialog(
                                    ctx,
                                    { _, hh, mm ->
                                        reminderAt = String.format(Locale.US, "%04d-%02d-%02dT%02d:%02d", y, m + 1, d, hh, mm)
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = p.bg,
                    border = BorderStroke(1.dp, p.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, tint = p.amber, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (reminderAt.isBlank()) "Set date & time reminder" else reminderAt.replace("T", " "),
                            fontFamily = if (reminderAt.isBlank()) InterFontFamily else JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            color = if (reminderAt.isBlank()) p.textSubtle else p.textPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    onSave(existing?.id, title, desc, scheduledDate, deadline, priority, category, goalId, reminderAt)
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Save Task", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// 6. Reschedule Task Modal
@Composable
fun RescheduleDialog(
    task: TaskEntity,
    todayKey: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    var sched by remember { mutableStateOf(task.scheduledDate.ifBlank { todayKey }) }
    var dead by remember { mutableStateOf(task.deadline.ifBlank { sched }) }

    ModalFrame(title = "Reschedule Task", subtitle = task.title, onDismiss = onDismiss) {
        DatePickerField("New Scheduled Date", sched, { sched = it })
        DatePickerField("New Deadline", dead, { dead = it })
        Button(
            onClick = {
                onSave(sched, dead)
                onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Save Schedule", fontWeight = FontWeight.SemiBold)
        }
    }
}

// 7. Custom Break Snippet Modal
@Composable
fun CustomBreakSnippetDialog(
    isInterval: Boolean,
    initialMinutes: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalStudyPalette.current
    var valueText by remember { mutableStateOf(initialMinutes.toString()) }

    ModalFrame(
        title = if (isInterval) "Add Break Interval" else "Add Break Length",
        subtitle = if (isInterval) "Add a new reminder snippet (1–300 min)" else "Add a new suggested break length (1–300 min)",
        onDismiss = onDismiss
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    val v = ((valueText.toIntOrNull() ?: 5) - 5).coerceIn(1, 300)
                    valueText = v.toString()
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.size(48.dp)
            ) {
                Text("-", fontSize = 18.sp, color = p.textPrimary)
            }
            OutlinedTextField(
                value = valueText,
                onValueChange = { valueText = it.filter(Char::isDigit).take(3) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.textPrimary,
                    textAlign = TextAlign.Center
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = p.bg,
                    unfocusedContainerColor = p.bg,
                    focusedBorderColor = p.accent,
                    unfocusedBorderColor = p.border
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("custom_break_input")
            )
            OutlinedButton(
                onClick = {
                    val v = ((valueText.toIntOrNull() ?: 5) + 5).coerceIn(1, 300)
                    valueText = v.toString()
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.size(48.dp)
            ) {
                Text("+", fontSize = 18.sp, color = p.textPrimary)
            }
        }

        Button(
            onClick = {
                val mins = valueText.toIntOrNull()?.coerceIn(1, 300) ?: return@Button
                onSave(mins)
                onDismiss()
            },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("custom_break_save_btn")
        ) {
            Text("Add Snippet", fontWeight = FontWeight.SemiBold)
        }
    }
}
