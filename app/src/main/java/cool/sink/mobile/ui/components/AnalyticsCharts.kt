package cool.sink.mobile.ui.components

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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cool.sink.mobile.R
import cool.sink.mobile.data.HeatmapDataPoint
import cool.sink.mobile.data.LinkCounters
import cool.sink.mobile.data.MetricItem
import cool.sink.mobile.data.ViewDataPoint
import cool.sink.mobile.ui.vm.HeatmapMetric
import cool.sink.mobile.ui.vm.MetricDimension
import cool.sink.mobile.ui.vm.MetricGroup
import cool.sink.mobile.util.DateRangePreset
import cool.sink.mobile.util.MetricWithPercent
import cool.sink.mobile.util.chooseViewUnit
import cool.sink.mobile.util.computeMetricPercentages
import cool.sink.mobile.util.datePickerMillis
import cool.sink.mobile.util.endOfLocalDayEpochSeconds
import cool.sink.mobile.util.formatBucketLabel
import cool.sink.mobile.util.formatCompactNumber
import cool.sink.mobile.util.formatDate
import cool.sink.mobile.util.startOfLocalDayEpochSeconds
import java.time.DayOfWeek
import java.time.format.TextStyle
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun DateRangeSelector(
    preset: DateRangePreset?,
    startAt: Long,
    endAt: Long,
    onSelectPreset: (DateRangePreset) -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showCustomPicker by remember { mutableStateOf(false) }
    val label = if (preset != null) {
        stringResource(presetLabelRes(preset))
    } else {
        "${formatDate(startAt) ?: "-"} - ${formatDate(endAt) ?: "-"}"
    }

    Box(modifier = modifier) {
        FilterChip(
            selected = true,
            onClick = { menuExpanded = true },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
            DateRangePreset.entries.forEach { item ->
                DropdownMenuItem(
                    text = { Text(stringResource(presetLabelRes(item))) },
                    onClick = {
                        menuExpanded = false
                        onSelectPreset(item)
                    },
                    leadingIcon = {
                        if (preset == item) {
                            Icon(Icons.Rounded.Check, contentDescription = null)
                        } else {
                            Spacer(Modifier.width(24.dp))
                        }
                    },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.date_preset_custom)) },
                onClick = {
                    menuExpanded = false
                    showCustomPicker = true
                },
                leadingIcon = {
                    if (preset == null) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                    } else {
                        Spacer(Modifier.width(24.dp))
                    }
                },
            )
        }
    }

    if (showCustomPicker) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = datePickerMillis(startAt),
            initialSelectedEndDateMillis = datePickerMillis(endAt),
        )
        Dialog(
            onDismissRequest = { showCustomPicker = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { showCustomPicker = false }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                            )
                        }
                        Text(
                            text = stringResource(R.string.date_preset_custom),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                        )
                        TextButton(
                            enabled = rangeState.selectedStartDateMillis != null && rangeState.selectedEndDateMillis != null,
                            onClick = {
                                val s = rangeState.selectedStartDateMillis ?: return@TextButton
                                val e = rangeState.selectedEndDateMillis ?: return@TextButton
                                val startSec = startOfLocalDayEpochSeconds(s)
                                val endSec = endOfLocalDayEpochSeconds(e)
                                if (endSec >= startSec) {
                                    onSelectCustomRange(startSec, endSec)
                                }
                                showCustomPicker = false
                            },
                        ) {
                            Text(stringResource(R.string.action_confirm))
                        }
                    }
                    HorizontalDivider()
                    val startLabel = rangeState.selectedStartDateMillis
                        ?.let { formatDate(startOfLocalDayEpochSeconds(it)) }
                        ?: stringResource(R.string.date_range_start)
                    val endLabel = rangeState.selectedEndDateMillis
                        ?.let { formatDate(startOfLocalDayEpochSeconds(it)) }
                        ?: stringResource(R.string.date_range_end)
                    DateRangePicker(
                        state = rangeState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        title = null,
                        showModeToggle = true,
                        headline = {
                            Text(
                                text = "$startLabel — $endLabel",
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    start = 24.dp,
                                    end = 12.dp,
                                    top = 8.dp,
                                    bottom = 12.dp,
                                ),
                            )
                        },
                    )
                }
            }
        }
    }
}

private fun presetLabelRes(preset: DateRangePreset): Int = when (preset) {
    DateRangePreset.TODAY -> R.string.date_preset_today
    DateRangePreset.LAST_24H -> R.string.date_preset_last_24h
    DateRangePreset.THIS_WEEK -> R.string.date_preset_this_week
    DateRangePreset.LAST_7D -> R.string.date_preset_last_7d
    DateRangePreset.THIS_MONTH -> R.string.date_preset_this_month
    DateRangePreset.LAST_30D -> R.string.date_preset_last_30d
    DateRangePreset.LAST_90D -> R.string.date_preset_last_90d
}

@Composable
fun CountersRow(
    counters: LinkCounters,
    loading: Boolean,
    errorText: String?,
    onRetry: () -> Unit,
) {
    if (errorText != null) {
        ErrorBannerCard(message = errorText, onRetry = onRetry)
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CounterStatCard(
            title = stringResource(R.string.stat_visits),
            value = counters.visits,
            icon = Icons.Rounded.TouchApp,
            loading = loading,
            modifier = Modifier.weight(1f),
        )
        CounterStatCard(
            title = stringResource(R.string.stat_visitors),
            value = counters.visitors,
            icon = Icons.Rounded.People,
            loading = loading,
            modifier = Modifier.weight(1f),
        )
        CounterStatCard(
            title = stringResource(R.string.stat_referers),
            value = counters.referers,
            icon = Icons.Rounded.LocalFireDepartment,
            loading = loading,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CounterStatCard(
    title: String,
    value: Long,
    icon: ImageVector,
    loading: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            if (loading) {
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .fillMaxWidth(0.6f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
            } else {
                Text(
                    text = formatCompactNumber(value),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun TrendChartCard(
    views: List<ViewDataPoint>,
    startAt: Long,
    endAt: Long,
    loading: Boolean,
    errorText: String?,
    onRetry: () -> Unit,
    showVisitors: Boolean = true,
    barMode: Boolean = false,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrendChartBody(
                views = views,
                startAt = startAt,
                endAt = endAt,
                loading = loading,
                errorText = errorText,
                onRetry = onRetry,
                showVisitors = showVisitors,
                barMode = barMode,
            )
        }
    }
}

@Composable
fun TrendChartBody(
    views: List<ViewDataPoint>,
    startAt: Long,
    endAt: Long,
    loading: Boolean,
    errorText: String?,
    onRetry: () -> Unit,
    showVisitors: Boolean = true,
    barMode: Boolean = false,
) {
    val unit = remember(startAt, endAt) { chooseViewUnit(startAt, endAt) }
    var selectedIndex by remember(views) { mutableIntStateOf(-1) }
    val visitsColor = MaterialTheme.colorScheme.primary
    val visitorsColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

    when {
        loading && views.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
                contentAlignment = Alignment.Center,
            ) {
                SinkLoadingIndicator(modifier = Modifier.size(36.dp))
            }
        }

        errorText != null -> {
            ErrorBannerCard(
                message = errorText,
                onRetry = onRetry,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }

        views.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.analytics_no_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        else -> {
            val maxVal = remember(views, showVisitors) {
                val peak = views.maxOf { p ->
                    if (showVisitors) maxOf(p.visits, p.visitors) else p.visits
                }
                peak.coerceAtLeast(1L)
            }
            val selectedPoint = views.getOrNull(selectedIndex)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    LegendDot(visitsColor, stringResource(R.string.stat_visits))
                    if (showVisitors) {
                        LegendDot(visitorsColor, stringResource(R.string.stat_visitors))
                    }
                }
                if (selectedPoint != null) {
                    val label = formatBucketLabel(selectedPoint.time, unit)
                    val summary = if (showVisitors) {
                        "$label · ${selectedPoint.visits} / ${selectedPoint.visitors}"
                    } else {
                        "$label · ${selectedPoint.visits}"
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .width(38.dp)
                        .height(160.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = formatCompactNumber(maxVal),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatCompactNumber(maxVal / 2),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(160.dp)
                        .pointerInput(views) {
                            detectTapGestures { offset ->
                                if (views.isEmpty()) return@detectTapGestures
                                val idx = if (views.size == 1) {
                                    0
                                } else {
                                    ((offset.x / size.width.coerceAtLeast(1)) * (views.size - 1))
                                        .roundToInt()
                                        .coerceIn(0, views.lastIndex)
                                }
                                selectedIndex = if (selectedIndex == idx) -1 else idx
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val topPad = 8f
                    val bottomPad = 6f
                    val plotH = (h - topPad - bottomPad).coerceAtLeast(1f)

                    listOf(0f, 0.5f, 1f).forEach { fraction ->
                        val y = topPad + plotH * fraction
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.5f,
                        )
                    }

                    if (barMode || views.size == 1) {
                        val slotW = w / views.size.coerceAtLeast(1)
                        val barW = (slotW * 0.55f).coerceIn(6f, 32f)
                        views.forEachIndexed { idx, point ->
                            val x = slotW * idx + (slotW - barW) / 2f
                            val ratio = point.visits.toFloat() / maxVal.toFloat()
                            val barH = (plotH * ratio).coerceAtLeast(if (point.visits > 0) 4f else 0f)
                            val y = topPad + plotH - barH
                            drawRoundRect(
                                color = if (selectedIndex == idx) visitsColor else visitsColor.copy(alpha = 0.85f),
                                topLeft = Offset(x, y),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                    } else {
                        val stepX = w / (views.size - 1).coerceAtLeast(1)
                        val visitsPoints = views.mapIndexed { idx, point ->
                            val x = idx * stepX
                            val y = topPad + plotH * (1f - (point.visits.toFloat() / maxVal.toFloat()))
                            Offset(x, y)
                        }
                        val areaPath = Path().apply {
                            moveTo(visitsPoints.first().x, topPad + plotH)
                            visitsPoints.forEach { lineTo(it.x, it.y) }
                            lineTo(visitsPoints.last().x, topPad + plotH)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                listOf(visitsColor.copy(alpha = 0.32f), visitsColor.copy(alpha = 0.02f)),
                            ),
                        )
                        val linePath = Path().apply {
                            visitsPoints.forEachIndexed { i, pt ->
                                if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = visitsColor,
                            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )

                        if (showVisitors) {
                            val visitorsPoints = views.mapIndexed { idx, point ->
                                val x = idx * stepX
                                val y = topPad + plotH * (1f - (point.visitors.toFloat() / maxVal.toFloat()))
                                Offset(x, y)
                            }
                            val vPath = Path().apply {
                                visitorsPoints.forEachIndexed { i, pt ->
                                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                                }
                            }
                            drawPath(
                                path = vPath,
                                color = visitorsColor,
                                style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }

                        if (selectedIndex in visitsPoints.indices) {
                            val pt = visitsPoints[selectedIndex]
                            drawLine(
                                color = visitsColor.copy(alpha = 0.45f),
                                start = Offset(pt.x, topPad),
                                end = Offset(pt.x, topPad + plotH),
                                strokeWidth = 2f,
                            )
                            drawCircle(color = visitsColor, radius = 8f, center = pt)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 46.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatBucketLabel(views.first().time, unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (views.size >= 3) {
                    Text(
                        text = formatBucketLabel(views[views.size / 2].time, unit),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (views.size >= 2) {
                    Text(
                        text = formatBucketLabel(views.last().time, unit),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun WeeklyHeatmapCard(
    data: List<HeatmapDataPoint>,
    metric: HeatmapMetric,
    loading: Boolean,
    errorText: String?,
    onMetricChange: (HeatmapMetric) -> Unit,
    onRetry: () -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val weekdays = remember(locale) {
        DayOfWeek.entries.map { it.getDisplayName(TextStyle.SHORT, locale) }
    }
    val cellMap = remember(data, metric) {
        data.associate { (it.weekday to it.hour) to (if (metric == HeatmapMetric.VISITS) it.visits else it.visitors) }
    }
    val maxCount = remember(cellMap) { cellMap.values.maxOrNull()?.coerceAtLeast(1L) ?: 1L }
    var selectedCell by remember(data, metric) { mutableStateOf<Pair<Int, Int>?>(null) }
    val baseColor = if (metric == HeatmapMetric.VISITS) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.tertiary
    }
    val emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = metric == HeatmapMetric.VISITS,
                        onClick = { onMetricChange(HeatmapMetric.VISITS) },
                        label = { Text(stringResource(R.string.stat_visits)) },
                    )
                    FilterChip(
                        selected = metric == HeatmapMetric.VISITORS,
                        onClick = { onMetricChange(HeatmapMetric.VISITORS) },
                        label = { Text(stringResource(R.string.stat_visitors)) },
                    )
                }
                selectedCell?.let { (weekday, hour) ->
                    val dayName = weekdays.getOrElse(weekday - 1) { weekday.toString() }
                    val value = cellMap[weekday to hour] ?: 0L
                    Text(
                        text = "$dayName ${hour}:00 · $value",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            when {
                loading && data.isEmpty() -> Box(
                    modifier = Modifier.fillMaxWidth().height(170.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SinkLoadingIndicator(modifier = Modifier.size(36.dp))
                }

                errorText != null -> ErrorBannerCard(
                    message = errorText,
                    onRetry = onRetry,
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                data.isEmpty() -> Box(
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.analytics_no_data),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 42.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            for (hour in 0..23) {
                                Text(
                                    text = if (hour % 3 == 0) hour.toString() else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(18.dp),
                                )
                            }
                        }
                        for (weekday in 1..7) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = weekdays.getOrElse(weekday - 1) { "" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    modifier = Modifier.width(38.dp).padding(end = 4.dp),
                                )
                                for (hour in 0..23) {
                                    val count = cellMap[weekday to hour] ?: 0L
                                    val alpha = if (count <= 0L) 0f else (0.18f + 0.82f * (count.toFloat() / maxCount.toFloat())).coerceIn(0.18f, 1f)
                                    val cellColor = if (count <= 0L) emptyColor else baseColor.copy(alpha = alpha)
                                    val isSelected = selectedCell == (weekday to hour)
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(cellColor)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(4.dp))
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .clickable { selectedCell = weekday to hour },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetricGroupCard(
    group: MetricGroup,
    dimensions: List<MetricDimension>,
    selectedDimension: MetricDimension,
    items: List<MetricItem>?,
    loading: Boolean,
    errorText: String?,
    onSelectDimension: (MetricDimension) -> Unit,
    onRetry: () -> Unit,
    onSlugClick: ((String) -> Unit)? = null,
) {
    var showFullSheet by remember { mutableStateOf(false) }
    val withPercent = remember(items) { computeMetricPercentages(items.orEmpty()) }
    val previewItems = remember(withPercent) { withPercent.take(5) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(group.titleRes),
                style = MaterialTheme.typography.titleMedium,
            )
            if (dimensions.size > 1) {
                val selectedIdx = dimensions.indexOf(selectedDimension).coerceAtLeast(0)
                PrimaryTabRow(
                    selectedTabIndex = selectedIdx,
                    containerColor = Color.Transparent,
                ) {
                    dimensions.forEach { dim ->
                        Tab(
                            selected = dim == selectedDimension,
                            onClick = { onSelectDimension(dim) },
                            text = {
                                Text(
                                    text = stringResource(dim.labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(dimensions.first().labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            when {
                loading && items == null -> Box(
                    modifier = Modifier.fillMaxWidth().height(110.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SinkLoadingIndicator(modifier = Modifier.size(32.dp))
                }

                errorText != null -> ErrorBannerCard(
                    message = errorText,
                    onRetry = onRetry,
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                previewItems.isEmpty() -> Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.analytics_no_data),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        previewItems.forEach { item ->
                            MetricBarRow(
                                item = item,
                                dimension = selectedDimension,
                                onSlugClick = onSlugClick,
                            )
                        }
                    }
                    if (withPercent.size > 5) {
                        TextButton(
                            onClick = { showFullSheet = true },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.analytics_view_all, withPercent.size))
                        }
                    }
                }
            }
        }
    }

    if (showFullSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val sheetScope = rememberCoroutineScope()
        ModalBottomSheet(
            onDismissRequest = { showFullSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "${stringResource(group.titleRes)} · ${stringResource(selectedDimension.labelRes)}",
                    style = MaterialTheme.typography.titleMedium,
                )
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(withPercent) { item ->
                        MetricBarRow(
                            item = item,
                            dimension = selectedDimension,
                            onSlugClick = onSlugClick?.let { callback ->
                                { slug ->
                                    sheetScope.launch {
                                        try {
                                            sheetState.hide()
                                        } finally {
                                            showFullSheet = false
                                            callback(slug)
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBarRow(
    item: MetricWithPercent,
    dimension: MetricDimension,
    onSlugClick: ((String) -> Unit)? = null,
) {
    val locale = LocalConfiguration.current.locales[0]
    val displayName = remember(item.name, dimension, locale) {
        when {
            item.name.isBlank() -> null
            dimension == MetricDimension.COUNTRY -> {
                val country = countryDisplayName(item.name, locale)
                if (country.isBlank()) item.name else "${countryFlag(item.name)}  $country"
            }
            else -> item.name
        }
    }
    val unknownText = stringResource(R.string.metric_unknown)
    val clickableSlug = dimension == MetricDimension.SLUG && item.name.isNotBlank() && onSlugClick != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (clickableSlug) {
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSlugClick?.invoke(item.name) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                } else {
                    Modifier
                },
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = displayName ?: unknownText,
                style = MaterialTheme.typography.bodyMedium,
                color = if (clickableSlug) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
            )
            Text(
                text = "${formatCompactNumber(item.count)} (${item.percent}%)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { item.percent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }
}
