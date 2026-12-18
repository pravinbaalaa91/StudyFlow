package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateTimeUtils
import com.example.ui.components.StudyCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStudyPalette
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.StudyUiState

@Composable
fun TimerScreen(
    state: StudyUiState,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onFinishSession: () -> Unit,
    onToggleBreakPause: () -> Unit,
    onEndBreakAndResume: () -> Unit,
    onCancelBreak: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onOpenBreakSettings: () -> Unit,
    onOpenSubjectModal: () -> Unit,
    onOpenGoalModal: () -> Unit,
    onOpenManualLogModal: () -> Unit,
    onDeleteSession: (String) -> Unit,
    onRequestClearSample: () -> Unit
) {
    val p = LocalStudyPalette.current
    val focusDimAlpha = if (state.focusMode) 0.12f else 1f
    val todayKey = state.currentDayKey
    val todaySessions = remember(state.sessions, todayKey) {
        state.sessions.filter { it.dateStr == todayKey }.sortedByDescending { it.startTime }
    }
    val todaySavedSec = remember(todaySessions) { todaySessions.sumOf { it.durationSec } }
    val totalTodaySec = todaySavedSec + state.timerElapsedSec
    val goalSec = (state.settings.dailyGoalMin.coerceAtLeast(1) * 60L)
    val goalPct = ((totalTodaySec.toFloat() / goalSec.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val activeSubj = state.activeSubject
    val activeSubjColor = parseHexColor(activeSubj.colorHex, p.accent)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Sample data banner
        if (state.settings.isSample) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(focusDimAlpha)
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.accentSoft)
                        .border(1.dp, p.accentBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Sample data loaded so you can preview charts & calendar.",
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = if (p.isDark) Color(0xFFBFDBFE) else p.accent,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onRequestClearSample,
                        enabled = !state.focusMode,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.accent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("start_fresh_btn")
                    ) {
                        Text(
                            text = "Start Fresh",
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = DateTimeUtils.formatHeaderDate(),
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.textMuted
                    )
                    Text(
                        text = "Study Timer",
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.4).sp,
                        color = p.textPrimary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Break pill
                    Surface(
                        onClick = { if (!state.focusMode) onOpenBreakSettings() },
                        shape = RoundedCornerShape(12.dp),
                        color = p.card,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier
                            .alpha(focusDimAlpha)
                            .testTag("break_pill_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Break reminder interval",
                                tint = p.amber,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (state.settings.breakReminderEnabled) "${state.settings.breakIntervalMin}m" else "Off",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = p.textSecondary
                            )
                        }
                    }

                    // Focus Mode button (remains fully bright even in Focus Mode!)
                    Surface(
                        onClick = onToggleFocusMode,
                        shape = RoundedCornerShape(12.dp),
                        color = p.card,
                        border = BorderStroke(
                            1.dp,
                            if (state.focusMode) p.accentBorder else p.border
                        ),
                        modifier = Modifier.testTag("focus_mode_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bedtime,
                                contentDescription = "Toggle focus mode",
                                tint = p.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (state.focusMode) "Exit Focus" else "Focus",
                                fontFamily = InterFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = p.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Subject Selector & Daily Goal Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(focusDimAlpha),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Subject Selector Pill
                Surface(
                    onClick = { if (!state.focusMode) onOpenSubjectModal() },
                    shape = RoundedCornerShape(18.dp),
                    color = p.card,
                    border = BorderStroke(1.dp, p.border),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("subject_selector_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(activeSubjColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SUBJECT",
                                    fontFamily = InterFontFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.8.sp,
                                    color = p.textMuted
                                )
                                Text(
                                    text = activeSubj.name,
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = "Choose subject",
                            tint = p.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Daily Goal Progress Card
                StudyCard(
                    padding = 12.dp,
                    cornerRadius = 18.dp,
                    modifier = Modifier.weight(1.15f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TODAY'S TOTAL",
                                fontFamily = InterFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                                color = p.textMuted
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = DateTimeUtils.formatDurationHM(totalTodaySec),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.textPrimary
                                )
                                Text(
                                    text = "$goalPct%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.accent
                                )
                            }
                        }
                        val gH = state.settings.dailyGoalMin / 60
                        val gM = state.settings.dailyGoalMin % 60
                        Surface(
                            onClick = { if (!state.focusMode) onOpenGoalModal() },
                            shape = RoundedCornerShape(8.dp),
                            color = p.bg,
                            border = BorderStroke(1.dp, p.border),
                            modifier = Modifier.testTag("daily_goal_btn")
                        ) {
                            Text(
                                text = if (gM > 0) "Goal: ${gH}h${gM}m" else "Goal: ${gH}h",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                color = p.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(p.bg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((goalPct / 100f).coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(p.accent, p.accent2)))
                        )
                    }
                }
            }
        }

        // Minimalist Outer-Ring-Only Smooth Progress Dial
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val fraction = if (state.breakActive) {
                    if (state.breakTotalSec > 0L) {
                        (state.breakRemainingFloatSec / state.breakTotalSec.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                } else {
                    val cycleSec = if (state.settings.breakReminderEnabled && state.settings.breakIntervalMin > 0) {
                        state.settings.breakIntervalMin * 60f
                    } else 3600f
                    val mod = state.timerElapsedFloatSec % cycleSec
                    if (state.timerElapsedFloatSec > 0f && mod == 0f) 1f else (mod / cycleSec).coerceIn(0f, 1f)
                }

                val gradStart = if (state.breakActive) Color(0xFF10B981) else activeSubjColor
                val gradEnd = if (state.breakActive) Color(0xFF34D399) else p.accent2

                val pulseTransition = rememberInfiniteTransition(label = "pulse")
                val pulseAlpha by pulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0.4f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulseAlpha"
                )
                val pulseScale by pulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0.82f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(900, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "pulseScale"
                )

                Box(
                    modifier = Modifier.size(276.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 7.dp.toPx()
                        val pad = strokePx / 2f + 6.dp.toPx()
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                        val topLeft = Offset(pad, pad)

                        // Sleek Outer Progress Track
                        drawArc(
                            color = p.ringTrack,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx)
                        )
                        // Smooth Progress Arc
                        if (fraction > 0.0005f) {
                            drawArc(
                                brush = Brush.linearGradient(
                                    colors = listOf(gradStart, gradEnd),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height)
                                ),
                                startAngle = -90f,
                                sweepAngle = fraction * 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Center Readout
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        val showBadge = state.breakActive || state.timerRunning || state.timerElapsedSec > 0L
                        val badgeColor = when {
                            state.breakActive && state.breakPaused -> p.amber
                            state.breakActive -> p.emerald
                            state.timerRunning -> p.emerald
                            else -> p.amber
                        }
                        val badgeLabel = when {
                            state.breakActive && state.breakPaused -> "BREAK PAUSED"
                            state.breakActive -> "BREAK TIME"
                            state.timerRunning -> "FOCUSING"
                            else -> "PAUSED"
                        }
                        val isPulsing = (state.timerRunning && !state.breakActive) ||
                            (state.breakActive && !state.breakPaused)

                        if (showBadge) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .scale(if (isPulsing) pulseScale else 1f)
                                        .alpha(if (isPulsing) pulseAlpha else 1f)
                                        .clip(CircleShape)
                                        .background(badgeColor)
                                )
                                Text(
                                    text = badgeLabel,
                                    fontFamily = InterFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.6.sp,
                                    color = badgeColor
                                )
                            }
                        } else {
                            Spacer(Modifier.height(20.dp))
                        }

                        Text(
                            text = DateTimeUtils.formatClockHMS(
                                if (state.breakActive) state.breakRemainingSec else state.timerElapsedSec
                            ),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1).sp,
                            color = p.textPrimary,
                            modifier = Modifier.testTag("timer_clock_text")
                        )

                        Spacer(Modifier.height(8.dp))

                        val subtext = when {
                            state.breakActive && state.breakPaused -> "Tap play to continue break"
                            state.breakActive -> "Rest your eyes & stretch"
                            state.timerRunning -> {
                                if (state.settings.breakReminderEnabled) {
                                    "Next break alert every ${state.settings.breakIntervalMin}m"
                                } else "Studying ${activeSubj.name}"
                            }
                            state.timerElapsedSec > 0L -> "Resume or tap ✓ to save session"
                            else -> "Tap Start to focus"
                        }
                        Text(
                            text = subtext,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.textMuted
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Controls: Break Mode vs Study Mode
                if (state.breakActive) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onToggleBreakPause,
                            shape = RoundedCornerShape(16.dp),
                            color = p.card,
                            border = BorderStroke(1.dp, p.border),
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("break_pause_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.breakPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (state.breakPaused) "Resume break" else "Pause break",
                                    tint = p.textSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onEndBreakAndResume,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF10B981),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("resume_study_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Resume Study",
                                fontFamily = InterFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Surface(
                            onClick = onCancelBreak,
                            shape = RoundedCornerShape(16.dp),
                            color = p.rose.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, p.rose.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("cancel_break_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "End break",
                                    tint = p.rose,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
                    val canReset = state.timerRunning || state.timerElapsedSec > 0L
                    val canFinish = state.timerElapsedSec > 0L

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { if (canReset) onResetTimer() },
                            enabled = canReset,
                            shape = RoundedCornerShape(16.dp),
                            color = p.card,
                            border = BorderStroke(1.dp, p.border),
                            modifier = Modifier
                                .size(50.dp)
                                .alpha(if (canReset) 1f else 0.32f)
                                .testTag("timer_reset_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Reset timer",
                                    tint = p.textMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onToggleTimer,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.accent,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                            contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp),
                            modifier = Modifier
                                .height(56.dp)
                                .testTag("timer_start_pause_btn")
                        ) {
                            Icon(
                                imageVector = if (state.timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    state.timerRunning -> "Pause"
                                    state.timerElapsedSec > 0L -> "Resume"
                                    else -> "Start"
                                },
                                fontFamily = InterFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Surface(
                            onClick = { if (canFinish) onFinishSession() },
                            enabled = canFinish,
                            shape = RoundedCornerShape(16.dp),
                            color = p.emerald.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, p.emerald.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .size(50.dp)
                                .alpha(if (canFinish) 1f else 0.32f)
                                .testTag("timer_finish_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Stop and save session",
                                    tint = p.emerald,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Today's Sessions Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(focusDimAlpha)
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Sessions",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary
                )
                Surface(
                    onClick = { if (!state.focusMode) onOpenManualLogModal() },
                    shape = RoundedCornerShape(10.dp),
                    color = p.accentSoft,
                    modifier = Modifier.testTag("manual_log_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = p.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Log Manually",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.accent
                        )
                    }
                }
            }
        }

        if (todaySessions.isEmpty()) {
            item {
                StudyCard(
                    modifier = Modifier.alpha(focusDimAlpha),
                    padding = 20.dp
                ) {
                    Text(
                        text = "No study sessions recorded today yet.",
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        color = p.textMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        } else {
            items(todaySessions, key = { it.id }) { sess ->
                val subj = state.subjectById(sess.subjectId)
                val dotColor = parseHexColor(subj.colorHex, p.accent)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(focusDimAlpha)
                        .clip(RoundedCornerShape(16.dp))
                        .background(p.card)
                        .border(1.dp, p.border, RoundedCornerShape(16.dp))
                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = subj.name,
                                fontFamily = InterFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = p.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${DateTimeUtils.formatTimeHHMM(sess.startTime)} – ${
                                    DateTimeUtils.formatTimeHHMM(
                                        if (sess.endTime > 0L) sess.endTime else sess.startTime + sess.durationSec * 1000L
                                    )
                                }",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = p.textMuted
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = DateTimeUtils.formatDurationHM(sess.durationSec),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textSecondary
                        )
                        IconButton(
                            onClick = { if (!state.focusMode) onDeleteSession(sess.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete session",
                                tint = p.textSubtle,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
