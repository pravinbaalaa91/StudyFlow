package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DateTimeUtils
import com.example.ui.components.StudyCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStudyPalette
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.StudyUiState
import com.example.viewmodel.TimerClockState
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TimerScreen(
    state: StudyUiState,
    timerClockFlow: StateFlow<TimerClockState>,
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
    val goalSec = (state.settings.dailyGoalMin.coerceAtLeast(1) * 60L)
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
                        text = "StudyFlow",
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
                DailyGoalProgressCard(
                    todaySavedSec = todaySavedSec,
                    goalSec = goalSec,
                    dailyGoalMin = state.settings.dailyGoalMin,
                    focusMode = state.focusMode,
                    timerClockFlow = timerClockFlow,
                    onOpenGoalModal = onOpenGoalModal,
                    modifier = Modifier.weight(1.15f)
                )
            }
        }

        // Minimalist Outer-Ring-Only Smooth Progress Dial (isolated 60fps recomposition scope)
        item {
            TimerDialSection(
                state = state,
                timerClockFlow = timerClockFlow,
                activeSubjName = activeSubj.name,
                activeSubjColor = activeSubjColor,
                onToggleTimer = onToggleTimer,
                onResetTimer = onResetTimer,
                onFinishSession = onFinishSession,
                onToggleBreakPause = onToggleBreakPause,
                onEndBreakAndResume = onEndBreakAndResume,
                onCancelBreak = onCancelBreak
            )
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

@Composable
private fun DailyGoalProgressCard(
    todaySavedSec: Long,
    goalSec: Long,
    dailyGoalMin: Int,
    focusMode: Boolean,
    timerClockFlow: StateFlow<TimerClockState>,
    onOpenGoalModal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val clock by timerClockFlow.collectAsStateWithLifecycle()
    val totalTodaySec = todaySavedSec + clock.timerElapsedSec
    val goalPct = ((totalTodaySec.toFloat() / goalSec.toFloat()) * 100f).toInt().coerceIn(0, 100)
    val animatedFill by animateFloatAsState(
        targetValue = (goalPct / 100f).coerceIn(0f, 1f),
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "goalBarFill"
    )

    StudyCard(
        padding = 12.dp,
        cornerRadius = 18.dp,
        modifier = modifier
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
            val gH = dailyGoalMin / 60
            val gM = dailyGoalMin % 60
            Surface(
                onClick = { if (!focusMode) onOpenGoalModal() },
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
                    .fillMaxWidth(animatedFill)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(p.accent, p.accent2)))
            )
        }
    }
}

@Composable
private fun TimerDialSection(
    state: StudyUiState,
    timerClockFlow: StateFlow<TimerClockState>,
    activeSubjName: String,
    activeSubjColor: Color,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onFinishSession: () -> Unit,
    onToggleBreakPause: () -> Unit,
    onEndBreakAndResume: () -> Unit,
    onCancelBreak: () -> Unit
) {
    val p = LocalStudyPalette.current
    val clock by timerClockFlow.collectAsStateWithLifecycle()

    val isActivelyTicking = (state.timerRunning && !state.breakActive) ||
        (state.breakActive && !state.breakPaused)

    // Both break timer and study timer deload smoothly from end (full ring) back to beginning (0)
    val rawFraction = if (state.breakActive) {
        if (state.breakTotalSec > 0L) {
            (clock.breakRemainingFloatSec / state.breakTotalSec.toFloat()).coerceIn(0f, 1f)
        } else 0f
    } else {
        val cycleSec = if (state.settings.breakReminderEnabled && state.settings.breakIntervalMin > 0) {
            state.settings.breakIntervalMin * 60f
        } else 3600f
        val elapsed = clock.timerElapsedFloatSec
        if (elapsed <= 0f) {
            1f
        } else {
            val mod = elapsed % cycleSec
            ((cycleSec - mod) / cycleSec).coerceIn(0f, 1f)
        }
    }

    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = if (isActivelyTicking) snap() else tween(220, easing = FastOutSlowInEasing),
        label = "dialFraction"
    )

    val targetGradStart = if (state.breakActive) Color(0xFF10B981) else activeSubjColor
    val targetGradEnd = if (state.breakActive) Color(0xFF34D399) else p.accent2
    val gradStart by animateColorAsState(targetGradStart, tween(200), label = "dialGradStart")
    val gradEnd by animateColorAsState(targetGradEnd, tween(200), label = "dialGradEnd")

    val pulseTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val ringGlowAlpha by pulseTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringGlowAlpha"
    )
    val ringBreathScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.012f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringBreathScale"
    )

    val ringInteraction = remember { MutableInteractionSource() }
    val isRingPressed by ringInteraction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = when {
            isRingPressed -> 0.962f
            isActivelyTicking -> ringBreathScale
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = 0.65f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "ringPressScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(276.dp)
                .scale(pressScale)
                .clip(CircleShape)
                .clickable(
                    interactionSource = ringInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = if (state.breakActive) {
                        if (state.breakPaused) "Resume break" else "Pause break"
                    } else {
                        if (state.timerRunning) "Pause timer" else "Start or resume timer"
                    }
                ) {
                    if (state.breakActive) onToggleBreakPause() else onToggleTimer()
                }
                .testTag("timer_ring_touch_area"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 7.5.dp.toPx()
                val pad = strokePx / 2f + 10.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val topLeft = Offset(pad, pad)
                val radius = arcSize.width / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f

                // Precision watchmaker inner ticks (60 fine marks)
                val tickInnerR = radius - strokePx / 2f - 6.dp.toPx()
                for (i in 0 until 60) {
                    val isMajor = i % 5 == 0
                    val tickRatio = i / 60f
                    val withinRemaining = tickRatio <= animatedFraction
                    val rad = Math.toRadians((i * 6.0) - 90.0)
                    val len = if (isMajor) 6.dp.toPx() else 3.dp.toPx()
                    val rOut = tickInnerR
                    val rIn = tickInnerR - len
                    val tickColor = if (withinRemaining && (isActivelyTicking || clock.timerElapsedSec > 0L || state.breakActive)) {
                        gradEnd.copy(alpha = if (isMajor) 0.42f else 0.2f)
                    } else {
                        p.ringTrack.copy(alpha = if (isMajor) 0.9f else 0.45f)
                    }
                    drawLine(
                        color = tickColor,
                        start = Offset(cx + (rIn * cos(rad)).toFloat(), cy + (rIn * sin(rad)).toFloat()),
                        end = Offset(cx + (rOut * cos(rad)).toFloat(), cy + (rOut * sin(rad)).toFloat()),
                        strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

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

                // Soft breathing outer aura while running
                if (isActivelyTicking && animatedFraction > 0.002f) {
                    drawArc(
                        color = gradStart.copy(alpha = ringGlowAlpha),
                        startAngle = -90f,
                        sweepAngle = animatedFraction * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx * 2.25f, cap = StrokeCap.Round)
                    )
                }

                // Smooth Gradient Progress Arc (rotated so seam stays cleanly at 12 o'clock)
                if (animatedFraction > 0.0005f) {
                    rotate(degrees = -90f, pivot = Offset(cx, cy)) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                0f to gradStart,
                                0.55f to gradEnd,
                                1f to gradStart,
                                center = Offset(cx, cy)
                            ),
                            startAngle = 0f,
                            sweepAngle = animatedFraction * 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                // Luminous deloading tip indicator along the moving edge
                if (animatedFraction in 0.002f..0.999f || isActivelyTicking) {
                    val endAngleDeg = -90.0 + (animatedFraction * 360.0)
                    val rad = Math.toRadians(endAngleDeg)
                    val tipX = cx + (radius * cos(rad)).toFloat()
                    val tipY = cy + (radius * sin(rad)).toFloat()
                    val tipCenter = Offset(tipX, tipY)
                    drawCircle(
                        color = gradEnd.copy(alpha = if (isActivelyTicking) ringGlowAlpha + 0.14f else 0.2f),
                        radius = 10.dp.toPx(),
                        center = tipCenter
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = if (isActivelyTicking) 0.92f else 0.7f),
                        radius = 3.2.dp.toPx(),
                        center = tipCenter
                    )
                }
            }

            // Center Readout
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                val showBadge = state.breakActive || state.timerRunning || clock.timerElapsedSec > 0L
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

                if (showBadge) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .scale(if (isActivelyTicking) pulseScale else 1f)
                                .alpha(if (isActivelyTicking) pulseAlpha else 1f)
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
                        if (state.breakActive) clock.breakRemainingSec else clock.timerElapsedSec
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
                    state.breakActive && state.breakPaused -> "Tap ring to resume break"
                    state.breakActive -> "Tap ring to pause • Rest eyes"
                    state.timerRunning -> {
                        if (state.settings.breakReminderEnabled) {
                            "Tap ring to pause • Break every ${state.settings.breakIntervalMin}m"
                        } else "Tap ring to pause • $activeSubjName"
                    }
                    clock.timerElapsedSec > 0L -> "Tap ring to resume or ✓ to save"
                    else -> "Tap ring or Start to focus"
                }
                Text(
                    text = subtext,
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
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
            val canReset = state.timerRunning || clock.timerElapsedSec > 0L
            val canFinish = clock.timerElapsedSec > 0L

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
                            clock.timerElapsedSec > 0L -> "Resume"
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

