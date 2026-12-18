package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateTimeUtils
import com.example.data.StudyConstants
import com.example.ui.components.StudyCard
import com.example.ui.components.StudySwitch
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStudyPalette
import com.example.ui.theme.StudyThemes
import com.example.util.DeviceFeedback
import com.example.viewmodel.StudyUiState
import com.example.viewmodel.ToastTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class ReportMetrics(
    val currentStreak: Int,
    val longestStreak: Int,
    val allTimeSec: Long,
    val totalSessions: Int,
    val bestDaySec: Long,
    val bestDayDateLabel: String,
    val peakHourLabel: String
)

@Composable
fun ReportSettingsScreen(
    state: StudyUiState,
    onToggleBreakEnabled: () -> Unit,
    onSelectBreakInterval: (Int) -> Unit,
    onRemoveBreakInterval: (Int) -> Unit,
    onOpenCustomBreakInterval: () -> Unit,
    onSelectBreakDuration: (Int) -> Unit,
    onRemoveBreakDuration: (Int) -> Unit,
    onOpenCustomBreakDuration: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onToggleKeepScreenAwake: () -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleSoundEnabled: () -> Unit,
    onSelectSound: (String, String) -> Unit,
    onPreviewSound: (String) -> Unit,
    onBuildExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onRequestClearAll: () -> Unit,
    onToast: (String, ToastTone) -> Unit
) {
    val p = LocalStudyPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasNotifPerm by remember {
        mutableStateOf(DeviceFeedback.hasNotificationPermission(context))
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted || DeviceFeedback.hasNotificationPermission(context)
        if (granted) {
            onToast("Mobile notifications enabled!", ToastTone.SUCCESS)
            DeviceFeedback.sendNotification(
                context,
                999,
                "Study Timer Ready",
                "You will receive break and task reminders here."
            )
        } else {
            onToast("Notification permission not granted", ToastTone.INFO)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val json = onBuildExportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                onToast("Backup JSON exported!", ToastTone.SUCCESS)
            } catch (_: Exception) {
                onToast("Export failed", ToastTone.WARN)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                }
                if (raw.isNotBlank()) onImportJson(raw) else onToast("Invalid backup JSON file", ToastTone.WARN)
            } catch (_: Exception) {
                onToast("Invalid backup JSON file", ToastTone.WARN)
            }
        }
    }

    val metrics = remember(state.sessions, state.currentDayKey) {
        computeReportMetrics(state)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Column {
                Text(
                    text = "INSIGHTS & PREFERENCES",
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp,
                    color = p.textMuted
                )
                Text(
                    text = "Report & Settings",
                    fontFamily = InterFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textPrimary
                )
            }
        }

        // Overall Stats 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile(
                        title = "Current Streak",
                        value = "${metrics.currentStreak} day${if (metrics.currentStreak == 1) "" else "s"}",
                        subtitle = "Longest: ${metrics.longestStreak} day${if (metrics.longestStreak == 1) "" else "s"}",
                        valueColor = p.amber,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = "All-Time Study",
                        value = String.format(Locale.US, "%.1fh", metrics.allTimeSec / 3600.0),
                        subtitle = "${metrics.totalSessions} session${if (metrics.totalSessions == 1) "" else "s"}",
                        valueColor = p.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    StatTile(
                        title = "Best Single Day",
                        value = DateTimeUtils.formatDurationHM(metrics.bestDaySec),
                        subtitle = metrics.bestDayDateLabel,
                        valueColor = p.emerald,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        title = "Peak Study Hour",
                        value = metrics.peakHourLabel,
                        subtitle = "Most focused window",
                        valueColor = p.accent,
                        modifier = Modifier.weight(1f),
                        compactValue = true
                    )
                }
            }
        }

        // Break Reminder Settings Card
        item {
            StudyCard(padding = 16.dp, cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Break Reminder",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textPrimary
                        )
                        Text(
                            text = "Non-blocking popup; timer keeps running until you stop it",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = p.textMuted
                        )
                    }
                    StudySwitch(
                        checked = state.settings.breakReminderEnabled,
                        onCheckedChange = onToggleBreakEnabled,
                        testTag = "switch_break_enabled"
                    )
                }

                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                Spacer(Modifier.height(12.dp))

                BreakSnippetEditorRow(
                    title = "Remind me every",
                    activeMinutes = state.settings.breakIntervalMin,
                    presets = state.settings.breakIntervalPresets,
                    onSelect = onSelectBreakInterval,
                    onRemove = onRemoveBreakInterval,
                    onAddClick = onOpenCustomBreakInterval,
                    testTagPrefix = "break_interval"
                )

                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                Spacer(Modifier.height(12.dp))

                BreakSnippetEditorRow(
                    title = "Suggested Break Length",
                    activeMinutes = state.settings.breakDurationMin,
                    presets = state.settings.breakDurationPresets,
                    onSelect = onSelectBreakDuration,
                    onRemove = onRemoveBreakDuration,
                    onAddClick = onOpenCustomBreakDuration,
                    testTagPrefix = "break_duration"
                )
            }
        }

        // Color Theme Picker Card (8 themes: 4 dark + 4 light)
        item {
            val activeTheme = StudyThemes.byId(state.settings.themeId)
            StudyCard(padding = 16.dp, cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Color Theme",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textPrimary
                        )
                        Text(
                            text = "Choose a palette comfortable for your eyes",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = p.textMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(p.accentSoft)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = activeTheme.name,
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.accent,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyThemes.ALL.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { theme ->
                                val isSel = theme.id == state.settings.themeId
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSel) p.accentSoft else p.bg)
                                        .border(
                                            if (isSel) 1.5.dp else 1.dp,
                                            if (isSel) p.accent else p.border,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSelectTheme(theme.id) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                        .testTag("theme_${theme.id}"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = theme.name,
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = p.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = theme.modeLabel.replaceFirstChar { it.uppercase() },
                                            fontFamily = InterFontFamily,
                                            fontSize = 10.sp,
                                            color = p.textMuted
                                        )
                                    }
                                    Box(modifier = Modifier.width(36.dp).height(18.dp)) {
                                        SwatchDot(theme.bg, Modifier.offset(x = 0.dp))
                                        SwatchDot(theme.accent, Modifier.offset(x = 10.dp))
                                        SwatchDot(theme.accent2, Modifier.offset(x = 20.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Device Experience Card (Keep Screen Awake, Haptics, Notifications)
        item {
            StudyCard(padding = 16.dp, cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Device Controls",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textPrimary
                        )
                        Text(
                            text = "Native screen lock, haptics & local alerts",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = p.textMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(p.emerald.copy(alpha = 0.16f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text("100% Offline", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = p.emerald)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Keep Screen Awake", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = p.textSecondary)
                        Text("Prevents screen sleeping while timer runs", fontSize = 11.sp, color = p.textMuted)
                    }
                    StudySwitch(
                        checked = state.settings.keepScreenAwake,
                        onCheckedChange = onToggleKeepScreenAwake,
                        testTag = "switch_wake_lock"
                    )
                }

                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Haptic Vibration", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = p.textSecondary)
                        Text("Gentle tactile feedback on taps & alerts", fontSize = 11.sp, color = p.textMuted)
                    }
                    StudySwitch(
                        checked = state.settings.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        testTag = "switch_haptics"
                    )
                }

                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Phone Notifications", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = p.textSecondary)
                        Text(
                            if (hasNotifPerm) "Alerts active for breaks & tasks" else "Show break & task alerts in status bar",
                            fontSize = 11.sp,
                            color = p.textMuted
                        )
                    }
                    Surface(
                        onClick = {
                            if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToast(
                                    if (hasNotifPerm) "Notifications are already enabled" else "Enable in system settings",
                                    ToastTone.INFO
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (hasNotifPerm) p.emerald.copy(alpha = 0.15f) else p.bg,
                        border = BorderStroke(
                            1.dp,
                            if (hasNotifPerm) p.emerald.copy(alpha = 0.4f) else p.border
                        ),
                        modifier = Modifier.testTag("enable_notifications_btn")
                    ) {
                        Text(
                            text = if (hasNotifPerm) "Enabled" else "Enable",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasNotifPerm) p.emerald else p.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Sound Chimes & Backup JSON Card
        item {
            StudyCard(padding = 16.dp, cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Sound Chimes",
                            fontFamily = InterFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textPrimary
                        )
                        Text(
                            text = "Customize tones for breaks, goals & task reminders",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = p.textMuted
                        )
                    }
                    StudySwitch(
                        checked = state.settings.soundEnabled,
                        onCheckedChange = onToggleSoundEnabled,
                        testTag = "switch_sound_enabled"
                    )
                }

                if (state.settings.soundEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                    Spacer(Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SoundPickerRow(
                            title = "Break Reminders",
                            subtitle = "Break popup & end of break",
                            selectedPresetId = state.settings.breakSound,
                            onSelectPreset = { onSelectSound("break", it) },
                            onPreview = { onPreviewSound("break") }
                        )
                        SoundPickerRow(
                            title = "Goals & Completions",
                            subtitle = "Daily study goal & completed tasks",
                            selectedPresetId = state.settings.goalSound,
                            onSelectPreset = { onSelectSound("goal", it) },
                            onPreview = { onPreviewSound("goal") }
                        )
                        SoundPickerRow(
                            title = "Task Reminders",
                            subtitle = "Scheduled task alerts",
                            selectedPresetId = state.settings.taskSound,
                            onSelectPreset = { onSelectSound("task", it) },
                            onPreview = { onPreviewSound("task") }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                Spacer(Modifier.height(12.dp))

                // Export / Import Backup JSON
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = {
                            exportLauncher.launch("study-timer-backup-${state.currentDayKey}.json")
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = p.bg,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_json_btn")
                    ) {
                        Text(
                            text = "Export Backup JSON",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                    }
                    Surface(
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = p.bg,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_json_btn")
                    ) {
                        Text(
                            text = "Import Backup JSON",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    onClick = onRequestClearAll,
                    shape = RoundedCornerShape(12.dp),
                    color = p.rose.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, p.rose.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("clear_all_data_btn")
                ) {
                    Text(
                        text = "Clear All Data",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.rose,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    compactValue: Boolean = false
) {
    val p = LocalStudyPalette.current
    StudyCard(padding = 14.dp, cornerRadius = 18.dp, modifier = modifier) {
        Text(
            text = title,
            fontFamily = InterFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = p.textMuted
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = if (compactValue) 16.sp else 22.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            fontFamily = InterFontFamily,
            fontSize = 10.sp,
            color = p.textSubtle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SwatchDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
    )
}

@Composable
private fun BreakSnippetEditorRow(
    title: String,
    activeMinutes: Int,
    presets: List<Int>,
    onSelect: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onAddClick: () -> Unit,
    testTagPrefix: String
) {
    val p = LocalStudyPalette.current
    val list = presets.take(StudyConstants.MAX_BREAK_SNIPPETS)
    val isFull = list.size >= StudyConstants.MAX_BREAK_SNIPPETS
    val canRemove = list.size > 1

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = p.textSecondary
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isFull) {
                    Text(
                        text = "Row full",
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        color = p.textSubtle
                    )
                }
                Text(
                    text = "$activeMinutes min",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.accent
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            list.forEach { mins ->
                val isSel = mins == activeMinutes
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSel) p.accent else p.bg)
                        .border(1.dp, if (isSel) p.accent else p.border, RoundedCornerShape(11.dp))
                        .testTag("${testTagPrefix}_${mins}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clickable { onSelect(mins) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${mins}m",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSel) Color.White else p.textSecondary,
                            maxLines = 1
                        )
                    }
                    if (canRemove) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(40.dp)
                                .clickable { onRemove(mins) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Remove ${mins}m",
                                tint = if (isSel) Color.White.copy(alpha = 0.8f) else p.textSubtle,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }

            if (!isFull) {
                Surface(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(11.dp),
                    color = p.accentSoft,
                    border = BorderStroke(1.dp, p.accentBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .testTag("${testTagPrefix}_add_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add custom snippet",
                            tint = p.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundPickerRow(
    title: String,
    subtitle: String,
    selectedPresetId: String,
    onSelectPreset: (String) -> Unit,
    onPreview: () -> Unit
) {
    val p = LocalStudyPalette.current
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = StudyConstants.SOUND_PRESETS.find { it.id == selectedPresetId }?.label ?: "Temple Bell (Ghanta)"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = p.textSecondary)
            Text(subtitle, fontSize = 10.sp, color = p.textSubtle)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Surface(
                    onClick = { expanded = true },
                    shape = RoundedCornerShape(10.dp),
                    color = p.bg,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = selectedLabel,
                            fontSize = 11.sp,
                            color = p.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(126.dp)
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
                    StudyConstants.SOUND_PRESETS.forEach { preset ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = preset.label,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = if (preset.id == selectedPresetId) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (preset.id == selectedPresetId) p.accent else p.textPrimary
                                )
                            },
                            onClick = {
                                expanded = false
                                onSelectPreset(preset.id)
                            }
                        )
                    }
                }
            }

            Surface(
                onClick = onPreview,
                shape = RoundedCornerShape(10.dp),
                color = p.bg,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = "Preview sound",
                        tint = p.accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

private fun computeReportMetrics(state: StudyUiState): ReportMetrics {
    val byDate = mutableMapOf<String, Long>()
    val byHour = LongArray(24)
    var allTime = 0L

    state.sessions.forEach { s ->
        allTime += s.durationSec
        byDate[s.dateStr] = (byDate[s.dateStr] ?: 0L) + s.durationSec
        val h = DateTimeUtils.hourOfDay(s.startTime).coerceIn(0, 23)
        byHour[h] += s.durationSec
    }

    var bestDate = "--"
    var bestSec = 0L
    byDate.forEach { (d, sec) ->
        if (sec > bestSec) {
            bestSec = sec
            bestDate = d
        }
    }

    var peakHour = -1
    var peakSec = 0L
    byHour.forEachIndexed { h, sec ->
        if (sec > peakSec) {
            peakSec = sec
            peakHour = h
        }
    }

    val activeDates = byDate.filterValues { it > 0L }.keys.sorted()
    var longest = 0
    var run = 0
    var prevKey: String? = null
    activeDates.forEach { k ->
        if (prevKey != null && DateTimeUtils.daysBetween(prevKey!!, k) == 1) {
            run++
        } else {
            run = 1
        }
        if (run > longest) longest = run
        prevKey = k
    }

    var currentStreak = 0
    val base = DateTimeUtils.parseDateKey(state.currentDayKey)
    for (i in 0 until 365) {
        val key = DateTimeUtils.dayOffsetKey(-i, base)
        if ((byDate[key] ?: 0L) > 0L) {
            currentStreak++
        } else if (i == 0) {
            continue
        } else {
            break
        }
    }

    val bestLabel = if (bestDate != "--") {
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(DateTimeUtils.parseDateKey(bestDate).time)
    } else "--"

    val peakLabel = if (peakHour >= 0) {
        String.format(Locale.US, "%02d:00 – %02d:00", peakHour, (peakHour + 1) % 24)
    } else "--"

    return ReportMetrics(
        currentStreak = currentStreak,
        longestStreak = longest,
        allTimeSec = allTime,
        totalSessions = state.sessions.size,
        bestDaySec = bestSec,
        bestDayDateLabel = bestLabel,
        peakHourLabel = peakLabel
    )
}
