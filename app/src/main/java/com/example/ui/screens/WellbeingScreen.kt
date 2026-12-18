package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateTimeUtils
import com.example.data.SubjectEntity
import com.example.ui.components.SegmentedTabBar
import com.example.ui.components.StudyCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStudyPalette
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.StatsViewMode
import com.example.viewmodel.StudyUiState
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private data class SubjectTotal(val subject: SubjectEntity, val seconds: Long)
private data class DayBarItem(val dateKey: String, val shortLabel: String, val fullLabel: String, val seconds: Long)

@Composable
fun WellbeingScreen(
    state: StudyUiState,
    onSetStatsView: (StatsViewMode) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onSelectStatsDate: (String) -> Unit
) {
    val p = LocalStudyPalette.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + View Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DIGITAL WELLBEING",
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = p.textMuted
                    )
                    Text(
                        text = "Study Activity",
                        fontFamily = InterFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textPrimary
                    )
                }
                SegmentedTabBar(
                    items = StatsViewMode.entries,
                    selected = state.statsView,
                    labelOf = {
                        when (it) {
                            StatsViewMode.DAILY -> "Daily"
                            StatsViewMode.WEEKLY -> "Weekly"
                            StatsViewMode.MONTHLY -> "Monthly"
                        }
                    },
                    onSelect = onSetStatsView
                )
            }
        }

        if (state.statsView == StatsViewMode.DAILY) {
            item {
                DailyStatsSection(
                    state = state,
                    onShiftWeek = onShiftWeek,
                    onSelectStatsDate = onSelectStatsDate
                )
            }
        } else {
            item {
                AggregateStatsSection(state = state, mode = state.statsView)
            }
        }
    }
}

@Composable
private fun DailyStatsSection(
    state: StudyUiState,
    onShiftWeek: (Int) -> Unit,
    onSelectStatsDate: (String) -> Unit
) {
    val p = LocalStudyPalette.current
    val todayKey = state.currentDayKey
    val selDate = state.selectedStatsDate
    val totalSec = remember(state.sessions, selDate) { state.totalSecForDate(selDate) }
    val dateLabel = if (selDate == todayKey) "Today" else DateTimeUtils.formatShortWeekdayDate(selDate)

    // 7-day average
    val avg7 = remember(state.sessions, todayKey) {
        val base = DateTimeUtils.parseDateKey(todayKey)
        var sum = 0L
        for (i in 0 until 7) {
            sum += state.totalSecForDate(DateTimeUtils.dayOffsetKey(-i, base))
        }
        sum / 7.0
    }

    val breakdown = remember(state.sessions, state.subjects, selDate) {
        computeSubjectTotals(state, setOf(selDate))
    }

    var inspectedSubjectId by remember(selDate) { mutableStateOf<String?>(null) }
    val inspectedItem = breakdown.find { it.subject.id == inspectedSubjectId }

    // Week bar items
    val monday = remember(state.statsWeekOffset, todayKey) {
        DateTimeUtils.getMondayOfWeek(Calendar.getInstance(), state.statsWeekOffset)
    }
    val sunday = remember(monday) {
        (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 6) }
    }
    val weekDays = remember(monday, state.sessions) {
        (0 until 7).map { i ->
            val c = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            val key = DateTimeUtils.formatDateKey(c)
            DayBarItem(
                dateKey = key,
                shortLabel = DateTimeUtils.formatShortDayName(c),
                fullLabel = "${DateTimeUtils.formatShortDayName(c)}, ${DateTimeUtils.formatShortMonthDay(c)}",
                seconds = state.totalSecForDate(key)
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Main Donut + 7-Day Bar Card
        StudyCard(padding = 18.dp, cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = dateLabel,
                        fontFamily = InterFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.textMuted
                    )
                    Text(
                        text = DateTimeUtils.formatDurationHM(totalSec),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.textPrimary
                    )
                }
                val diff = totalSec - avg7
                val badgeBg = when {
                    avg7 < 60.0 -> p.border
                    diff >= 0 -> p.emerald.copy(alpha = 0.16f)
                    else -> p.amber.copy(alpha = 0.16f)
                }
                val badgeFg = when {
                    avg7 < 60.0 -> p.textSecondary
                    diff >= 0 -> p.emerald
                    else -> p.amber
                }
                val badgeText = if (avg7 < 60.0) {
                    "-- vs 7d avg"
                } else {
                    val sign = if (diff >= 0) "+" else "-"
                    "$sign${DateTimeUtils.formatDurationHM(kotlin.math.abs(diff).toLong())} vs 7d avg"
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = badgeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = badgeFg
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Interactive Donut Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                InteractiveDonutChart(
                    breakdown = breakdown,
                    totalSec = totalSec,
                    ringTrackColor = p.ringTrack,
                    onSliceTap = { id ->
                        inspectedSubjectId = if (inspectedSubjectId == id) null else id
                    },
                    centerLabel = inspectedItem?.subject?.name ?: "TOTAL",
                    centerValue = DateTimeUtils.formatDurationHM(inspectedItem?.seconds ?: totalSec),
                    centerSub = if (inspectedItem != null && totalSec > 0L) {
                        "${((inspectedItem.seconds.toDouble() / totalSec) * 100).roundToInt()}% of day"
                    } else if (breakdown.isNotEmpty()) {
                        "${breakdown.size} subject${if (breakdown.size > 1) "s" else ""}"
                    } else "No study"
                )
            }

            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(p.border)
            )
            Spacer(Modifier.height(14.dp))

            // Compact 7-Day Bar Chart
            val selectedDayItem = weekDays.find { it.dateKey == selDate } ?: weekDays.first()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onShiftWeek(-1) },
                        shape = RoundedCornerShape(10.dp),
                        color = p.bg,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous week",
                                tint = p.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${DateTimeUtils.formatShortMonthDay(monday)} – ${DateTimeUtils.formatShortMonthDay(sunday)}",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.textSecondary
                        )
                        Text(
                            text = "${selectedDayItem.fullLabel}: ${DateTimeUtils.formatDurationHM(selectedDayItem.seconds)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.accent
                        )
                    }
                    Surface(
                        onClick = { onShiftWeek(1) },
                        shape = RoundedCornerShape(10.dp),
                        color = p.bg,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next week",
                                tint = p.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                VerticalBarChart(
                    days = weekDays,
                    selectedIndex = weekDays.indexOfFirst { it.dateKey == selDate }.coerceAtLeast(0),
                    dashedLineSec = (state.settings.dailyGoalMin.coerceAtLeast(1) * 60L),
                    isWeeklyOrDaily7 = true,
                    onSelectIndex = { idx -> onSelectStatsDate(weekDays[idx].dateKey) }
                )

                Text(
                    text = "Tap any day bar to inspect its time & breakdown",
                    fontFamily = InterFontFamily,
                    fontSize = 11.sp,
                    color = p.textSubtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
            }
        }

        // Subject Breakdown Card
        StudyCard {
            Text(
                text = "Subject Breakdown",
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            SubjectBreakdownList(breakdown = breakdown, totalSec = totalSec)
        }

        // Hourly Timeline Card (00:00 – 23:00)
        StudyCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Hourly Timeline",
                    fontFamily = InterFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.textSecondary
                )
                Text(
                    text = "00:00 – 23:00",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    color = p.textMuted
                )
            }
            Spacer(Modifier.height(12.dp))
            HourlyTimelineChart(state = state, dateKey = selDate)
        }

        // Time-of-Day Heatmap Card
        StudyCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Time-of-Day Heatmap",
                        fontFamily = InterFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = p.textSecondary
                    )
                    Text(
                        text = "Focus intensity across the selected week",
                        fontFamily = InterFontFamily,
                        fontSize = 11.sp,
                        color = p.textMuted
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Less", fontSize = 10.sp, color = p.textMuted)
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(p.emptyCell))
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(p.accent.copy(alpha = 0.4f)))
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(p.accent.copy(alpha = 0.75f)))
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(p.accent))
                    Text("More", fontSize = 10.sp, color = p.textMuted)
                }
            }
            Spacer(Modifier.height(12.dp))
            TimeOfDayHeatmapGrid(state = state, monday = monday)
        }
    }
}

@Composable
private fun AggregateStatsSection(
    state: StudyUiState,
    mode: StatsViewMode
) {
    val p = LocalStudyPalette.current
    val now = Calendar.getInstance()
    val days = remember(state.sessions, mode, state.currentDayKey) {
        if (mode == StatsViewMode.WEEKLY) {
            val mon = DateTimeUtils.getMondayOfWeek(now, 0)
            (0 until 7).map { i ->
                val c = (mon.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
                val key = DateTimeUtils.formatDateKey(c)
                DayBarItem(
                    dateKey = key,
                    shortLabel = DateTimeUtils.formatShortDayName(c),
                    fullLabel = "${DateTimeUtils.formatShortDayName(c)}, ${DateTimeUtils.formatShortMonthDay(c)}",
                    seconds = state.totalSecForDate(key)
                )
            }
        } else {
            val y = now.get(Calendar.YEAR)
            val m = now.get(Calendar.MONTH)
            val daysInMonth = now.getActualMaximum(Calendar.DAY_OF_MONTH)
            (1..daysInMonth).map { day ->
                val c = Calendar.getInstance().apply { set(y, m, day, 0, 0, 0) }
                val key = DateTimeUtils.formatDateKey(c)
                DayBarItem(
                    dateKey = key,
                    shortLabel = day.toString(),
                    fullLabel = DateTimeUtils.formatShortMonthDay(c),
                    seconds = state.totalSecForDate(key)
                )
            }
        }
    }
    val periodLabel = if (mode == StatsViewMode.WEEKLY) "THIS WEEK" else DateTimeUtils.formatMonthYear(now).uppercase()
    val totalSec = remember(days) { days.sumOf { it.seconds } }
    val avgSec = if (days.isNotEmpty()) totalSec / days.size else 0L
    val breakdown = remember(state.sessions, state.subjects, days) {
        computeSubjectTotals(state, days.map { it.dateKey }.toSet())
    }

    var selectedIdx by remember(mode) {
        mutableIntStateOf(
            days.indexOfFirst { it.dateKey == state.currentDayKey }.coerceAtLeast(0)
        )
    }
    val safeIdx = selectedIdx.coerceIn(0, (days.size - 1).coerceAtLeast(0))
    val calloutDay = days.getOrNull(safeIdx)

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        StudyCard(padding = 18.dp, cornerRadius = 20.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = periodLabel,
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = p.textMuted
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = DateTimeUtils.formatDurationHM(totalSec),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = p.textPrimary
                    )
                    Text(
                        text = "Avg ${DateTimeUtils.formatDurationHM(avgSec)} / day",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.emerald
                    )
                }
                if (calloutDay != null) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.bg)
                            .border(1.dp, p.accentBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = calloutDay.fullLabel,
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            color = p.textMuted
                        )
                        Text(
                            text = DateTimeUtils.formatDurationHM(calloutDay.seconds),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.accent
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                VerticalBarChart(
                    days = days,
                    selectedIndex = safeIdx,
                    dashedLineSec = avgSec,
                    isWeeklyOrDaily7 = mode == StatsViewMode.WEEKLY,
                    onSelectIndex = { selectedIdx = it },
                    modifier = if (mode == StatsViewMode.WEEKLY) {
                        Modifier.widthIn(max = 340.dp)
                    } else Modifier.fillMaxWidth()
                )
            }

            Text(
                text = "Tap any bar to see its exact study time",
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                color = p.textSubtle,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )
        }

        StudyCard {
            Text(
                text = "Subjects in Period",
                fontFamily = InterFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.textSecondary
            )
            Spacer(Modifier.height(12.dp))
            SubjectBreakdownList(breakdown = breakdown, totalSec = totalSec)
        }
    }
}

@Composable
private fun InteractiveDonutChart(
    breakdown: List<SubjectTotal>,
    totalSec: Long,
    ringTrackColor: Color,
    onSliceTap: (String) -> Unit,
    centerLabel: String,
    centerValue: String,
    centerSub: String
) {
    val p = LocalStudyPalette.current
    val slices = remember(breakdown, totalSec) {
        if (totalSec <= 0L) emptyList()
        else {
            var startDeg = -90f
            val gapDeg = if (breakdown.size > 1) 2.5f else 0f
            breakdown.map { item ->
                val sweep = (item.seconds.toFloat() / totalSec.toFloat()) * 360f
                val s = Triple(item, startDeg, (sweep - gapDeg).coerceAtLeast(1f))
                startDeg += sweep
                s
            }
        }
    }

    Box(
        modifier = Modifier
            .size(224.dp)
            .pointerInput(slices) {
                detectTapGestures { offset ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = offset.x - cx
                    val dy = offset.y - cy
                    val dist = hypot(dx, dy)
                    val innerR = size.width * 0.27f
                    val outerR = size.width * 0.49f
                    if (dist in innerR..outerR && slices.isNotEmpty()) {
                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        if (angle < -90f) angle += 360f
                        val hit = slices.find { (_, start, sweep) ->
                            val normStart = start
                            val normEnd = start + sweep
                            angle in normStart..normEnd
                        }
                        if (hit != null) onSliceTap(hit.first.subject.id)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 26.dp.toPx()
            val pad = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
            val topLeft = Offset(pad, pad)

            drawArc(
                color = ringTrackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx)
            )

            slices.forEach { (item, startDeg, sweepDeg) ->
                drawArc(
                    color = parseHexColor(item.subject.colorHex, p.accent),
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 36.dp)
        ) {
            Text(
                text = centerLabel.uppercase(),
                fontFamily = InterFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp,
                color = p.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = centerValue,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = p.textPrimary,
                maxLines = 1
            )
            Text(
                text = centerSub,
                fontFamily = InterFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = p.accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VerticalBarChart(
    days: List<DayBarItem>,
    selectedIndex: Int,
    dashedLineSec: Long,
    isWeeklyOrDaily7: Boolean,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val maxDataSec = max(days.maxOfOrNull { it.seconds } ?: 0L, 3600L)
    val maxHrs = max(2, ceil(max(maxDataSec, dashedLineSec).toDouble() / 3600.0).toInt())
    val maxSec = maxHrs * 3600f
    val midLabel = if (maxHrs % 2 == 0) "${maxHrs / 2}h" else "${((maxHrs / 2.0) * 10).roundToInt() / 10.0}h"
    val lineFraction = (dashedLineSec.toFloat() / maxSec).coerceIn(0f, 1f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(172.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Y-axis hour labels
        Column(
            modifier = Modifier
                .width(26.dp)
                .fillMaxHeight()
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End
        ) {
            Text("${maxHrs}h", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = p.textSubtle)
            Text(midLabel, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = p.textSubtle)
            Text("0h", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = p.textSubtle)
        }

        // Plot Area + Bars
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Dashed gridlines + Goal/Average line
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 28.dp)
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                drawLine(
                    color = p.border,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
                drawLine(
                    color = p.border,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
                drawLine(
                    color = p.border,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                if (dashedLineSec > 0L) {
                    val goalY = size.height * (1f - lineFraction)
                    drawLine(
                        color = p.emerald.copy(alpha = 0.8f),
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 1.3.dp.toPx(),
                        pathEffect = dash
                    )
                }
            }

            // Bars Row
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(if (isWeeklyOrDaily7) 2.dp else 1.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEachIndexed { idx, day ->
                    val isSel = idx == selectedIndex
                    val heightFrac = if (day.seconds > 0L) (day.seconds.toFloat() / maxSec).coerceIn(0.06f, 1f) else 0f
                    val fillColor = when {
                        day.seconds <= 0L -> p.emptyCell
                        isSel -> p.accent2
                        else -> p.accent
                    }
                    val showLabel = isWeeklyOrDaily7 || idx == 0 || (idx + 1) % 5 == 0 || idx == days.size - 1

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onSelectIndex(idx) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (isWeeklyOrDaily7) Modifier.width(18.dp)
                                        else Modifier.fillMaxWidth(0.75f)
                                    )
                                    .then(
                                        if (day.seconds > 0L) Modifier.fillMaxHeight(heightFrac)
                                        else Modifier.height(4.dp)
                                    )
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(fillColor)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Column(
                            modifier = Modifier.height(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (showLabel) day.shortLabel else "",
                                fontFamily = if (isWeeklyOrDaily7) InterFontFamily else JetBrainsMonoFontFamily,
                                fontSize = if (isWeeklyOrDaily7) 10.sp else 9.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) p.accent2 else p.textMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (isWeeklyOrDaily7) {
                                Spacer(Modifier.height(3.dp))
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) p.accent2 else Color.Transparent)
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
private fun SubjectBreakdownList(
    breakdown: List<SubjectTotal>,
    totalSec: Long
) {
    val p = LocalStudyPalette.current
    if (breakdown.isEmpty() || totalSec <= 0L) {
        Text(
            text = "No recorded study time in this period.",
            fontFamily = InterFontFamily,
            fontSize = 12.sp,
            color = p.textSubtle,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        breakdown.forEach { item ->
            val pct = ((item.seconds.toFloat() / totalSec.toFloat()) * 100f).roundToInt()
            val color = parseHexColor(item.subject.colorHex, p.accent)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = item.subject.name,
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = DateTimeUtils.formatDurationHM(item.seconds),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textPrimary
                        )
                        Text(
                            text = "$pct%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = p.textSubtle,
                            modifier = Modifier.width(34.dp),
                            textAlign = TextAlign.End
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(p.bg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyTimelineChart(state: StudyUiState, dateKey: String) {
    val p = LocalStudyPalette.current
    val hours = remember(state.sessions, dateKey) {
        LongArray(24).also { arr ->
            state.sessions.filter { it.dateStr == dateKey }.forEach { s ->
                val h = DateTimeUtils.hourOfDay(s.startTime).coerceIn(0, 23)
                arr[h] += s.durationSec
            }
        }
    }
    var tappedHour by remember(dateKey) { mutableStateOf<Int?>(null) }
    val maxSec = max(hours.maxOrNull() ?: 0L, 1800L).toFloat()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (tappedHour != null) {
            val h = tappedHour!!
            Text(
                text = String.format("%02d:00 – %s", h, DateTimeUtils.formatDurationHM(hours[h])),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.accent
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .pointerInput(hours) {
                    detectTapGestures { offset ->
                        val slotW = size.width / 24f
                        val idx = (offset.x / slotW).toInt().coerceIn(0, 23)
                        tappedHour = if (tappedHour == idx) null else idx
                    }
                }
        ) {
            val slotW = size.width / 24f
            val barW = slotW * 0.65f
            hours.forEachIndexed { h, sec ->
                val x = h * slotW + (slotW - barW) / 2f
                val bh = if (sec > 0L) (sec / maxSec * size.height).coerceAtLeast(4.dp.toPx()) else 2.dp.toPx()
                val y = size.height - bh
                val fill = when {
                    tappedHour == h -> p.accent2
                    sec > 0L -> p.accent
                    else -> p.emptyCell
                }
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(x, y),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("00h", "06h", "12h", "18h", "23h").forEach { lbl ->
                Text(lbl, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = p.textSubtle)
            }
        }
    }
}

@Composable
private fun TimeOfDayHeatmapGrid(state: StudyUiState, monday: Calendar) {
    val p = LocalStudyPalette.current
    val slots = listOf("00–04", "04–08", "08–12", "12–16", "16–20", "20–24")
    val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val matrix = remember(state.sessions, monday) {
        val dayKeys = (0 until 7).map { i ->
            val c = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
            DateTimeUtils.formatDateKey(c)
        }
        Array(7) { LongArray(6) }.also { m ->
            state.sessions.forEach { s ->
                val dIdx = dayKeys.indexOf(s.dateStr)
                if (dIdx >= 0) {
                    val h = DateTimeUtils.hourOfDay(s.startTime)
                    val sIdx = (h / 4).coerceIn(0, 5)
                    m[dIdx][sIdx] += s.durationSec
                }
            }
        }
    }
    val maxCell = max(matrix.maxOfOrNull { it.maxOrNull() ?: 0L } ?: 0L, 1800L).toFloat()
    var inspected by remember(monday) { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Spacer(Modifier.width(30.dp))
            slots.forEach { slot ->
                Text(
                    text = slot,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = p.textSubtle,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(42.dp)
                )
            }
        }
        for (d in 0 until 7) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = dayLabels[d],
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = p.textMuted,
                    modifier = Modifier.width(30.dp)
                )
                for (b in 0 until 6) {
                    val sec = matrix[d][b]
                    val bg = if (sec > 0L) {
                        p.accent.copy(alpha = (sec / maxCell).coerceIn(0.22f, 1f))
                    } else p.emptyCell
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(bg)
                            .clickable {
                                inspected = "${dayLabels[d]} ${slots[b]}: ${DateTimeUtils.formatDurationHM(sec)}"
                            }
                    )
                }
            }
        }
        if (inspected != null) {
            Text(
                text = inspected!!,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = p.accent,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

private fun computeSubjectTotals(state: StudyUiState, dateSet: Set<String>): List<SubjectTotal> {
    val totals = mutableMapOf<String, Long>()
    state.sessions.forEach { s ->
        if (s.dateStr in dateSet) {
            totals[s.subjectId] = (totals[s.subjectId] ?: 0L) + s.durationSec
        }
    }
    return totals.entries
        .map { (id, sec) -> SubjectTotal(state.subjectById(id), sec) }
        .sortedByDescending { it.seconds }
}
