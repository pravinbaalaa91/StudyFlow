package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GoalEntity
import com.example.data.TaskEntity
import com.example.ui.components.BreakReminderPopup
import com.example.ui.components.ConfirmDialogModal
import com.example.ui.components.CustomBreakSnippetDialog
import com.example.ui.components.DailyGoalDialog
import com.example.ui.components.GoalFormDialog
import com.example.ui.components.ManualLogDialog
import com.example.ui.components.RescheduleDialog
import com.example.ui.components.SubjectManagerDialog
import com.example.ui.components.TaskFormDialog
import com.example.ui.components.ToastBanner
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.GoalsTasksScreen
import com.example.ui.screens.ReportSettingsScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.screens.WellbeingScreen
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LocalStudyPalette
import com.example.viewmodel.AppTab
import com.example.viewmodel.StudyViewModel

private data class ConfirmAction(
    val title: String,
    val message: String,
    val confirmText: String = "Confirm",
    val isDestructive: Boolean = false,
    val onConfirm: () -> Unit
)

@Composable
fun StudyTrackerApp(viewModel: StudyViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val p = LocalStudyPalette.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val selectTabAndClearFocus: (AppTab) -> Unit = { tab ->
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        viewModel.selectTab(tab)
    }

    // Modal state holders
    var showSubjectModal by remember { mutableStateOf(false) }
    var showDailyGoalModal by remember { mutableStateOf(false) }
    var showManualLogModal by remember { mutableStateOf(false) }
    var showCustomBreakMode by remember { mutableStateOf<String?>(null) } // "interval" or "duration"

    var goalModalOpen by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }

    var taskModalOpen by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var taskDefaultDate by remember { mutableStateOf("") }
    var taskDefaultGoalId by remember { mutableStateOf("") }

    var rescheduleTarget by remember { mutableStateOf<TaskEntity?>(null) }
    var confirmAction by remember { mutableStateOf<ConfirmAction?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bg)
    ) {
        val useRail = maxWidth >= 700.dp

        val mainContent: @Composable (Modifier) -> Unit = { mod ->
            Box(modifier = mod, contentAlignment = Alignment.TopCenter) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                ) {
                    when (state.activeTab) {
                        AppTab.TIMER -> TimerScreen(
                            state = state,
                            timerClockFlow = viewModel.timerClock,
                            onToggleTimer = viewModel::toggleTimer,
                            onResetTimer = {
                                confirmAction = ConfirmAction(
                                    title = "Reset Timer?",
                                    message = "Discard the current unsaved session time?",
                                    confirmText = "Reset",
                                    isDestructive = true,
                                    onConfirm = viewModel::resetCurrentTimer
                                )
                            },
                            onFinishSession = viewModel::finishAndSaveSession,
                            onToggleBreakPause = viewModel::toggleBreakPause,
                            onEndBreakAndResume = viewModel::endBreakAndResume,
                            onCancelBreak = { viewModel.cancelBreakCountdown(notify = true) },
                            onToggleFocusMode = viewModel::toggleFocusMode,
                            onOpenBreakSettings = {
                                viewModel.selectTab(AppTab.REPORT)
                                viewModel.showToast("Configure Break Reminder settings below")
                            },
                            onOpenSubjectModal = { showSubjectModal = true },
                            onOpenGoalModal = { showDailyGoalModal = true },
                            onOpenManualLogModal = { showManualLogModal = true },
                            onDeleteSession = { id ->
                                confirmAction = ConfirmAction(
                                    title = "Delete Session?",
                                    message = "Remove this study session from your history?",
                                    confirmText = "Delete",
                                    isDestructive = true,
                                    onConfirm = { viewModel.deleteSession(id) }
                                )
                            },
                            onRequestClearSample = {
                                confirmAction = ConfirmAction(
                                    title = "Start Fresh?",
                                    message = "Clear sample sessions, goals, and tasks to start tracking from 00:00:00?",
                                    confirmText = "Clear",
                                    isDestructive = true,
                                    onConfirm = viewModel::clearAllData
                                )
                            }
                        )

                        AppTab.STATS -> WellbeingScreen(
                            state = state,
                            onSetStatsView = viewModel::setStatsView,
                            onSetWeekOffset = viewModel::setStatsWeekOffset,
                            onSetMonthOffset = viewModel::setStatsMonthOffset,
                            onJumpToday = viewModel::jumpStatsToToday,
                            onSelectStatsDate = viewModel::selectStatsDate
                        )

                        AppTab.CALENDAR -> CalendarScreen(
                            state = state,
                            onSetCalendarView = viewModel::setCalendarView,
                            onToggleHeatmap = viewModel::toggleCalendarHeatmap,
                            onJumpToday = viewModel::jumpCalendarToToday,
                            onShiftCalendar = viewModel::shiftCalendar,
                            onSelectDate = viewModel::selectCalendarDate,
                            onOpenNewTaskForDate = { dateStr ->
                                editingTask = null
                                taskDefaultDate = dateStr
                                taskDefaultGoalId = ""
                                taskModalOpen = true
                            },
                            onToggleTaskStatus = viewModel::toggleTaskStatus,
                            onEditTask = { task ->
                                editingTask = task
                                taskDefaultDate = task.scheduledDate
                                taskDefaultGoalId = task.goalId
                                taskModalOpen = true
                            },
                            onRescheduleTask = { task -> rescheduleTarget = task },
                            onDeleteTask = { id ->
                                confirmAction = ConfirmAction(
                                    title = "Delete Task?",
                                    message = "Permanently delete this task?",
                                    confirmText = "Delete",
                                    isDestructive = true,
                                    onConfirm = { viewModel.deleteTask(id) }
                                )
                            },
                            onSaveJournal = viewModel::saveJournalEntry
                        )

                        AppTab.GOALS_TASKS -> GoalsTasksScreen(
                            state = state,
                            onSetSubTab = viewModel::setGTSubTab,
                            onSetGoalFilter = viewModel::setGoalStatusFilter,
                            onOpenNewGoal = {
                                editingGoal = null
                                goalModalOpen = true
                            },
                            onEditGoal = { goal ->
                                editingGoal = goal
                                goalModalOpen = true
                            },
                            onSetGoalStatus = viewModel::setGoalStatus,
                            onDeleteGoal = { id ->
                                confirmAction = ConfirmAction(
                                    title = "Delete Goal?",
                                    message = "Delete this goal? Linked tasks will remain as standalone tasks.",
                                    confirmText = "Delete",
                                    isDestructive = true,
                                    onConfirm = { viewModel.deleteGoal(id) }
                                )
                            },
                            onOpenNewTask = { goalId ->
                                editingTask = null
                                taskDefaultDate = state.currentDayKey
                                taskDefaultGoalId = goalId ?: ""
                                taskModalOpen = true
                            },
                            onEditTask = { task ->
                                editingTask = task
                                taskDefaultDate = task.scheduledDate
                                taskDefaultGoalId = task.goalId
                                taskModalOpen = true
                            },
                            onRescheduleTask = { task -> rescheduleTarget = task },
                            onToggleTaskStatus = viewModel::toggleTaskStatus,
                            onDeleteTask = { id ->
                                confirmAction = ConfirmAction(
                                    title = "Delete Task?",
                                    message = "Permanently delete this task?",
                                    confirmText = "Delete",
                                    isDestructive = true,
                                    onConfirm = { viewModel.deleteTask(id) }
                                )
                            }
                        )

                        AppTab.REPORT -> ReportSettingsScreen(
                            state = state,
                            onToggleBreakEnabled = viewModel::toggleBreakReminderEnabled,
                            onSelectBreakInterval = viewModel::setBreakInterval,
                            onRemoveBreakInterval = viewModel::removeBreakIntervalPreset,
                            onOpenCustomBreakInterval = { showCustomBreakMode = "interval" },
                            onSelectBreakDuration = viewModel::setBreakDuration,
                            onRemoveBreakDuration = viewModel::removeBreakDurationPreset,
                            onOpenCustomBreakDuration = { showCustomBreakMode = "duration" },
                            onSelectTheme = viewModel::selectTheme,
                            onToggleKeepScreenAwake = viewModel::toggleKeepScreenAwake,
                            onToggleHaptics = viewModel::toggleHaptics,
                            onToggleSoundEnabled = viewModel::toggleSoundEnabled,
                            onSelectSound = viewModel::setSoundChoice,
                            onPreviewSound = viewModel::previewSound,
                            onBuildExportJson = viewModel::buildExportJson,
                            onImportJson = viewModel::importBackupJson,
                            onRequestClearAll = {
                                confirmAction = ConfirmAction(
                                    title = "Clear All Data?",
                                    message = "Permanently delete all local study sessions, goals, tasks, and notes?",
                                    confirmText = "Clear All",
                                    isDestructive = true,
                                    onConfirm = viewModel::clearAllData
                                )
                            },
                            onToast = viewModel::showToast
                        )
                    }
                }
            }
        }

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                StudyNavRail(
                    selected = state.activeTab,
                    focusDimmed = state.focusMode && state.activeTab == AppTab.TIMER,
                    onSelect = selectTabAndClearFocus
                )
                mainContent(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                mainContent(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .statusBarsPadding()
                )
                StudyBottomNavBar(
                    selected = state.activeTab,
                    focusDimmed = state.focusMode && state.activeTab == AppTab.TIMER,
                    onSelect = selectTabAndClearFocus
                )
            }
        }

        // Floating Non-Blocking Break Reminder Popup (Timer keeps running until manually stopped!)
        BreakReminderPopup(
            state = state.breakPopup,
            onTakeBreak = viewModel::acceptBreakAndStopTimer,
            onDismiss = viewModel::dismissBreakReminder,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .widthIn(max = 460.dp)
        )

        // Floating Toast Banner
        ToastBanner(
            toast = state.toast,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (useRail) 20.dp else 78.dp, start = 20.dp, end = 20.dp)
        )
    }

    // --- Shared Modals ---
    if (showSubjectModal) {
        SubjectManagerDialog(
            subjects = state.subjects,
            activeSubjectId = state.activeSubject.id,
            onSelect = viewModel::selectSubject,
            onAdd = viewModel::addSubject,
            onDelete = viewModel::deleteSubject,
            onDismiss = { showSubjectModal = false }
        )
    }

    if (showDailyGoalModal) {
        DailyGoalDialog(
            currentMinutes = state.settings.dailyGoalMin,
            onSave = viewModel::saveDailyGoal,
            onDismiss = { showDailyGoalModal = false }
        )
    }

    if (showManualLogModal) {
        ManualLogDialog(
            subjects = state.subjects,
            defaultSubjectId = state.activeSubject.id,
            todayKey = state.currentDayKey,
            onSave = viewModel::logManualSession,
            onDismiss = { showManualLogModal = false }
        )
    }

    if (goalModalOpen) {
        GoalFormDialog(
            existing = editingGoal,
            todayKey = state.currentDayKey,
            onSave = viewModel::saveGoal,
            onDismiss = { goalModalOpen = false }
        )
    }

    if (taskModalOpen) {
        TaskFormDialog(
            existing = editingTask,
            goals = state.goals,
            defaultDate = taskDefaultDate.ifBlank { state.currentDayKey },
            defaultGoalId = taskDefaultGoalId,
            onSave = viewModel::saveTask,
            onDismiss = { taskModalOpen = false }
        )
    }

    rescheduleTarget?.let { target ->
        RescheduleDialog(
            task = target,
            todayKey = state.currentDayKey,
            onSave = { sched, dead -> viewModel.rescheduleTask(target.id, sched, dead) },
            onDismiss = { rescheduleTarget = null }
        )
    }

    showCustomBreakMode?.let { mode ->
        val isInterval = mode == "interval"
        CustomBreakSnippetDialog(
            isInterval = isInterval,
            initialMinutes = if (isInterval) state.settings.breakIntervalMin else state.settings.breakDurationMin,
            onSave = { mins ->
                if (isInterval) viewModel.addBreakIntervalPreset(mins)
                else viewModel.addBreakDurationPreset(mins)
            },
            onDismiss = { showCustomBreakMode = null }
        )
    }

    confirmAction?.let { action ->
        ConfirmDialogModal(
            title = action.title,
            message = action.message,
            confirmText = action.confirmText,
            isDestructive = action.isDestructive,
            onDismiss = { confirmAction = null },
            onConfirm = action.onConfirm
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.TIMER -> if (selected) Icons.Rounded.Schedule else Icons.Outlined.Schedule
    AppTab.STATS -> if (selected) Icons.Rounded.PieChart else Icons.Outlined.PieChart
    AppTab.CALENDAR -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.GOALS_TASKS -> if (selected) Icons.Rounded.Checklist else Icons.Outlined.Checklist
    AppTab.REPORT -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}

@Composable
private fun StudyBottomNavBar(
    selected: AppTab,
    focusDimmed: Boolean,
    onSelect: (AppTab) -> Unit
) {
    val p = LocalStudyPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (focusDimmed) 0.22f else 1f)
            .background(p.bg.copy(alpha = 0.94f))
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(p.border)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val isSel = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelect(tab) }
                        .padding(vertical = 8.dp)
                        .testTag("nav_${tab.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tabIcon(tab, isSel),
                        contentDescription = tab.label,
                        tint = if (isSel) p.accent else p.textMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSel) p.accent else p.textMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyNavRail(
    selected: AppTab,
    focusDimmed: Boolean,
    onSelect: (AppTab) -> Unit
) {
    val p = LocalStudyPalette.current
    Column(
        modifier = Modifier
            .width(80.dp)
            .fillMaxHeight()
            .alpha(if (focusDimmed) 0.22f else 1f)
            .background(p.card)
            .border(width = 1.dp, color = p.border)
            .padding(vertical = 16.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppTab.entries.forEach { tab ->
            val isSel = tab == selected
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSel) p.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(tab) }
                    .padding(vertical = 10.dp)
                    .testTag("rail_${tab.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = tabIcon(tab, isSel),
                    contentDescription = tab.label,
                    tint = if (isSel) p.accent else p.textMuted,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tab.label,
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSel) p.accent else p.textMuted,
                    maxLines = 1
                )
            }
        }
    }
}
