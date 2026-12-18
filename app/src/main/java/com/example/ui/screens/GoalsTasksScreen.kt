package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateTimeUtils
import com.example.data.GoalEntity
import com.example.data.TaskEntity
import com.example.ui.components.SegmentedTabBar
import com.example.ui.components.StudyCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStudyPalette
import com.example.viewmodel.GTSubTab
import com.example.viewmodel.StudyUiState
import kotlin.math.roundToInt

@Composable
fun GoalsTasksScreen(
    state: StudyUiState,
    onSetSubTab: (GTSubTab) -> Unit,
    onSetGoalFilter: (String) -> Unit,
    onOpenNewGoal: () -> Unit,
    onEditGoal: (GoalEntity) -> Unit,
    onSetGoalStatus: (String, String) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onOpenNewTask: (String?) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onRescheduleTask: (TaskEntity) -> Unit,
    onToggleTaskStatus: (String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    val p = LocalStudyPalette.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var priorityFilter by remember { mutableStateOf("all") }
    var goalFilter by remember { mutableStateOf("all") }

    val filteredGoals = remember(state.goals, state.goalStatusFilter) {
        state.goals.filter { (it.status.ifBlank { "active" }) == state.goalStatusFilter }
    }
    val filteredTasks = remember(state.tasks, searchQuery, statusFilter, priorityFilter, goalFilter, state.currentDayKey) {
        val q = searchQuery.trim().lowercase()
        state.tasks.filter { t ->
            if (q.isNotEmpty() && !("${t.title} ${t.description}".lowercase().contains(q))) return@filter false
            if (statusFilter == "pending" && t.status == "completed") return@filter false
            if (statusFilter == "completed" && t.status != "completed") return@filter false
            if (statusFilter == "overdue" && !DateTimeUtils.isTaskOverdue(t, state.currentDayKey)) return@filter false
            if (priorityFilter != "all" && t.priority != priorityFilter) return@filter false
            if (goalFilter != "all" && t.goalId != goalFilter) return@filter false
            true
        }.sortedWith(compareBy<TaskEntity> { it.status == "completed" }.thenBy { it.scheduledDate.ifBlank { "9999" } })
    }
    val historyTasks = remember(state.tasks) {
        state.tasks.filter { it.status == "completed" }.sortedByDescending { it.completedAt ?: 0L }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Sub-tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PRODUCTIVITY SUITE",
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = p.textMuted
                    )
                    Text(
                        text = "Goals & Tasks",
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary
                    )
                }
                SegmentedTabBar(
                    items = GTSubTab.entries,
                    selected = state.activeGTSubTab,
                    labelOf = {
                        when (it) {
                            GTSubTab.GOALS -> "Goals"
                            GTSubTab.TASKS -> "Tasks"
                            GTSubTab.HISTORY -> "History"
                        }
                    },
                    onSelect = onSetSubTab
                )
            }
        }

        when (state.activeGTSubTab) {
            GTSubTab.GOALS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("active" to "Active", "completed" to "Completed", "archived" to "Archived").forEach { (key, label) ->
                                val active = state.goalStatusFilter == key
                                Surface(
                                    onClick = { onSetGoalFilter(key) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) p.accentSoft else p.card,
                                    border = if (active) BorderStroke(1.dp, p.accentBorder) else BorderStroke(1.dp, p.border)
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = InterFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (active) p.accent else p.textMuted,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = onOpenNewGoal,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("new_goal_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("New Goal", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (filteredGoals.isEmpty()) {
                    item {
                        StudyCard(padding = 24.dp) {
                            Text(
                                text = "No ${state.goalStatusFilter} goals yet. Tap + New Goal to create one.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = p.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    items(filteredGoals, key = { it.id }) { goal ->
                        val linked = state.tasks.filter { it.goalId == goal.id }
                        val done = linked.count { it.status == "completed" }
                        val pct = when {
                            linked.isNotEmpty() -> ((done.toFloat() / linked.size) * 100f).roundToInt()
                            goal.status == "completed" -> 100
                            else -> 0
                        }
                        GoalCardItem(
                            goal = goal,
                            linkedCount = linked.size,
                            doneCount = done,
                            progressPct = pct,
                            onAddTask = { onOpenNewTask(goal.id) },
                            onEdit = { onEditGoal(goal) },
                            onDelete = { onDeleteGoal(goal.id) },
                            onSetStatus = { st -> onSetGoalStatus(goal.id, st) }
                        )
                    }
                }
            }

            GTSubTab.TASKS -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search tasks...", fontSize = 12.sp, color = p.textSubtle) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Search, contentDescription = null, tint = p.textMuted, modifier = Modifier.size(16.dp))
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = p.card,
                                unfocusedContainerColor = p.card,
                                focusedBorderColor = p.accent,
                                unfocusedBorderColor = p.border,
                                focusedTextColor = p.textPrimary,
                                unfocusedTextColor = p.textSecondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("task_search_input")
                        )
                        Button(
                            onClick = { onOpenNewTask(null) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            modifier = Modifier.testTag("new_task_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Task", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Filters row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompactFilterDropdown(
                            label = when (statusFilter) {
                                "pending" -> "Pending"
                                "completed" -> "Completed"
                                "overdue" -> "Overdue"
                                else -> "All Status"
                            },
                            options = listOf("all" to "All Status", "pending" to "Pending", "completed" to "Completed", "overdue" to "Overdue"),
                            onSelect = { statusFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                        CompactFilterDropdown(
                            label = if (priorityFilter == "all") "All Priority" else priorityFilter,
                            options = listOf("all" to "All Priority", "High" to "High", "Medium" to "Medium", "Low" to "Low"),
                            onSelect = { priorityFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                        val goalOptions = listOf("all" to "All Goals") + state.goals.map { it.id to it.title }
                        CompactFilterDropdown(
                            label = state.goals.find { it.id == goalFilter }?.title ?: "All Goals",
                            options = goalOptions,
                            onSelect = { goalFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (filteredTasks.isEmpty()) {
                    item {
                        StudyCard(padding = 24.dp) {
                            Text(
                                text = "No matching tasks found.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = p.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskRowCard(
                            task = task,
                            goalTitle = state.goals.find { it.id == task.goalId }?.title,
                            todayKey = state.currentDayKey,
                            onToggleStatus = { onToggleTaskStatus(task.id) },
                            onReschedule = { onRescheduleTask(task) },
                            onEdit = { onEditTask(task) },
                            onDelete = { onDeleteTask(task.id) }
                        )
                    }
                }
            }

            GTSubTab.HISTORY -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Completed tasks sorted chronologically",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = p.textMuted
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(p.emerald.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${historyTasks.size} completed",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = p.emerald
                            )
                        }
                    }
                }

                if (historyTasks.isEmpty()) {
                    item {
                        StudyCard(padding = 24.dp) {
                            Text(
                                text = "No completed tasks yet.",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                color = p.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    items(historyTasks, key = { it.id }) { task ->
                        val whenText = task.completedAt?.let { DateTimeUtils.formatCompletedTimestamp(it) }
                            ?: task.scheduledDate
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(p.card)
                                .border(1.dp, p.border, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = task.title,
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = p.textMuted,
                                    textDecoration = TextDecoration.LineThrough,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Completed $whenText",
                                    fontFamily = InterFontFamily,
                                    fontSize = 10.sp,
                                    color = p.textSubtle
                                )
                            }
                            Surface(
                                onClick = { onToggleTaskStatus(task.id) },
                                shape = RoundedCornerShape(8.dp),
                                color = p.bg,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Text(
                                    text = "Reopen",
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = p.textSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalCardItem(
    goal: GoalEntity,
    linkedCount: Int,
    doneCount: Int,
    progressPct: Int,
    onAddTask: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSetStatus: (String) -> Unit
) {
    val p = LocalStudyPalette.current
    val prioColor = when (goal.priority) {
        "High" -> p.rose
        "Low" -> p.emerald
        else -> p.amber
    }

    StudyCard(padding = 16.dp, cornerRadius = 18.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(prioColor.copy(alpha = 0.15f))
                            .border(1.dp, prioColor.copy(alpha = 0.35f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(goal.priority, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = prioColor)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(p.bg)
                            .border(1.dp, p.border, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(goal.category, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = p.textSecondary)
                    }
                }
                Text(
                    text = goal.title,
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textPrimary
                )
                if (goal.description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = goal.description,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = p.textMuted
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onAddTask,
                    shape = RoundedCornerShape(8.dp),
                    color = p.accentSoft
                ) {
                    Text(
                        text = "+ Task",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit goal", tint = p.textMuted, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Close, contentDescription = "Delete goal", tint = p.textMuted, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$doneCount/$linkedCount linked task${if (linkedCount == 1) "" else "s"}",
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                color = p.textMuted
            )
            Text(
                text = "$progressPct%",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.accent
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(p.bg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((progressPct / 100f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(p.accent, p.accent2)))
            )
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${goal.startDate.ifBlank { "--" }} → ${goal.targetDate.ifBlank { "--" }}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = p.textMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (goal.status != "completed") "Mark Done" else "Reopen",
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (goal.status != "completed") p.emerald else p.accent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onSetStatus(if (goal.status != "completed") "completed" else "active") }
                        .padding(vertical = 4.dp)
                )
                if (goal.status != "archived") {
                    Text(
                        text = "Archive",
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.textMuted,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSetStatus("archived") }
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskRowCard(
    task: TaskEntity,
    goalTitle: String?,
    todayKey: String,
    onToggleStatus: () -> Unit,
    onReschedule: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val p = LocalStudyPalette.current
    val isDone = task.status == "completed"
    val overdue = DateTimeUtils.isTaskOverdue(task, todayKey)
    val prioColor = when (task.priority) {
        "High" -> p.rose
        "Low" -> p.emerald
        else -> p.amber
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(p.bg)
            .border(1.dp, if (overdue) p.rose.copy(alpha = 0.5f) else p.border, RoundedCornerShape(14.dp))
            .padding(start = 6.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleStatus),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (isDone) Color(0xFF10B981) else Color.Transparent)
                    .border(
                        1.5.dp,
                        if (isDone) Color(0xFF10B981) else p.textSubtle,
                        RoundedCornerShape(7.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isDone) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Completed",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 13.dp, end = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = task.title,
                    fontFamily = InterFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (isDone) TextDecoration.LineThrough else null,
                    color = if (isDone) p.textSubtle else p.textPrimary,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (overdue) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(p.rose.copy(alpha = 0.16f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text("Overdue", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = p.rose)
                    }
                }
            }
            if (task.description.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = task.description,
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = p.textMuted
                )
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("● ${task.priority}", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = prioColor)
                Text(task.category, fontSize = 10.sp, color = p.textMuted)
                if (task.scheduledDate.isNotBlank()) {
                    Text(task.scheduledDate, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = p.textMuted)
                }
                if (task.deadline.isNotBlank() && task.deadline != task.scheduledDate) {
                    Text(
                        "Due ${task.deadline}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        color = if (overdue) p.rose else p.textMuted
                    )
                }
                if (!goalTitle.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(p.accentSoft)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = goalTitle,
                            fontSize = 9.sp,
                            color = p.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (task.reminderAt.isNotBlank()) {
                    Text("Reminder", fontSize = 10.sp, color = p.amber, fontWeight = FontWeight.Medium)
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row {
                IconButton(onClick = onReschedule, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Update, contentDescription = "Reschedule task", tint = p.textMuted, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onEdit, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit task", tint = p.textMuted, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.Outlined.Close, contentDescription = "Delete task", tint = p.textMuted, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CompactFilterDropdown(
    label: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(10.dp),
            color = p.card,
            border = BorderStroke(1.dp, p.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    color = p.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = p.textMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = p.card
        ) {
            options.forEach { (key, title) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = title,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = p.textPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(key)
                    }
                )
            }
        }
    }
}
