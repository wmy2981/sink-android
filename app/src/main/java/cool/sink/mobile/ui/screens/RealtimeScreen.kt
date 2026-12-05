package cool.sink.mobile.ui.screens

import android.text.format.DateUtils
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cool.sink.mobile.R
import cool.sink.mobile.data.RealtimeLocation
import cool.sink.mobile.data.RealtimeLogEvent
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.ui.LocalSettings
import cool.sink.mobile.ui.rememberAppHaptics
import cool.sink.mobile.ui.asString
import cool.sink.mobile.ui.layout.CenteredContentBox
import cool.sink.mobile.ui.layout.LocalAppWidthClass
import cool.sink.mobile.ui.components.CountersRow
import cool.sink.mobile.ui.components.ErrorBannerCard
import cool.sink.mobile.ui.components.SinkLoadingIndicator
import cool.sink.mobile.ui.components.SinkPullToRefreshBox
import cool.sink.mobile.ui.components.sinkTopAppBarColors
import cool.sink.mobile.ui.components.SlugFilterRow
import cool.sink.mobile.ui.components.TrendChartCard
import cool.sink.mobile.ui.components.countryFlag
import cool.sink.mobile.ui.vm.RealtimeViewModel
import cool.sink.mobile.util.RealtimeWindow
import cool.sink.mobile.util.formatCompactNumber
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RealtimeScreen(
    repository: SinkRepository,
    onSettings: () -> Unit,
    onOpenLinkAnalytics: (String) -> Unit,
    viewModel: RealtimeViewModel = viewModel(factory = RealtimeViewModel.factory(repository)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val refreshSeconds = LocalSettings.current.realtimeRefreshSeconds.coerceIn(5, 60)
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val widthClass = LocalAppWidthClass.current
    val haptics = rememberAppHaptics()
    val horizontalPadding = widthClass.horizontalPadding

    LaunchedEffect(lifecycleOwner, state.paused, refreshSeconds) {
        if (state.paused) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(refreshSeconds * 1_000L)
                viewModel.refresh(silent = true)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.realtime_title)) },
                actions = {
                    val pauseDesc = stringResource(
                        if (state.paused) R.string.realtime_resume else R.string.realtime_pause,
                    )
                    if (state.paused) {
                        FilledTonalIconButton(onClick = { haptics.tick(); viewModel.togglePaused() }) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = pauseDesc)
                        }
                    } else {
                        IconButton(onClick = { haptics.tick(); viewModel.togglePaused() }) {
                            Icon(Icons.Rounded.Pause, contentDescription = pauseDesc)
                        }
                    }
                    IconButton(onClick = { haptics.tap(); viewModel.refresh() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.action_retry))
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                },
                colors = sinkTopAppBarColors(),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        SinkPullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.refresh(fromPull = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            CenteredContentBox(maxWidth = 1200.dp) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(start = horizontalPadding, end = horizontalPadding, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SlugFilterRow(
                            repository = repository,
                            selectedSlugs = state.selectedSlugs,
                            onSlugsChange = viewModel::onSelectedSlugsChange,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RealtimeWindowChip(
                                    selected = state.window,
                                    onSelect = viewModel::selectWindow,
                                )
                                if (state.configuredDomains.isNotEmpty() || state.selectedDomain != null) {
                                    DomainFilterChip(
                                        domains = state.configuredDomains,
                                        selectedDomain = state.selectedDomain,
                                        onSelect = viewModel::onSelectedDomainChange,
                                    )
                                }
                            }
                            RealtimeStatusBadge(
                                paused = state.paused,
                                hasError = state.hasAnyError,
                                refreshSeconds = refreshSeconds,
                            )
                        }
                    }
                }

                item(key = "counters") {
                    CountersRow(
                        counters = state.counters,
                        loading = state.loading,
                        errorText = state.countersError?.asString(),
                        onRetry = { viewModel.refresh() },
                    )
                }

                if (widthClass.isWide && state.locations.isNotEmpty()) {
                    item(key = "chart-and-locations") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(modifier = Modifier.weight(1.5f)) {
                                TrendChartCard(
                                    views = state.views,
                                    startAt = state.startAt,
                                    endAt = state.endAt,
                                    loading = state.loading,
                                    errorText = state.chartError?.asString(),
                                    onRetry = { viewModel.refresh() },
                                    showVisitors = false,
                                    barMode = true,
                                )
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                RealtimeLocationsCard(locations = state.locations)
                            }
                        }
                    }
                } else {
                    item(key = "chart") {
                        TrendChartCard(
                            views = state.views,
                            startAt = state.startAt,
                            endAt = state.endAt,
                            loading = state.loading,
                            errorText = state.chartError?.asString(),
                            onRetry = { viewModel.refresh() },
                            showVisitors = false,
                            barMode = true,
                        )
                    }

                    if (state.locations.isNotEmpty()) {
                        item(key = "locations") {
                            RealtimeLocationsCard(locations = state.locations)
                        }
                    }
                }

                item(key = "events-header") {
                    Text(
                        text = stringResource(R.string.realtime_events_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                when {
                    state.loading && state.events.isEmpty() -> {
                        item(key = "events-loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                SinkLoadingIndicator(modifier = Modifier.size(36.dp))
                            }
                        }
                    }

                    state.eventsError != null && state.events.isEmpty() -> {
                        item(key = "events-error") {
                            ErrorBannerCard(
                                message = state.eventsError?.asString().orEmpty(),
                                onRetry = { viewModel.refresh() },
                            )
                        }
                    }

                    state.events.isEmpty() -> {
                        item(key = "events-empty") {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                shape = MaterialTheme.shapes.extraLarge,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Public,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .padding(12.dp)
                                                .size(24.dp),
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.realtime_no_events),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = stringResource(R.string.realtime_no_events_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    else -> if (widthClass.isWide) {
                        val rows = state.events.chunked(2)
                        items(
                            items = rows,
                            key = { row ->
                                row.joinToString("|") { it.id.ifBlank { "${it.slug}:${it.timestamp}:${it.city}" } }
                            },
                            contentType = { "realtime-event-row" },
                        ) { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                row.forEach { event ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        RealtimeEventCard(
                                            event = event,
                                            onClickSlug = {
                                                if (event.slug.isNotBlank()) onOpenLinkAnalytics(event.slug)
                                            },
                                        )
                                    }
                                }
                                if (row.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(
                            items = state.events,
                            key = { it.id.ifBlank { "${it.slug}:${it.timestamp}:${it.city}" } },
                            contentType = { "realtime-event" },
                        ) { event ->
                            RealtimeEventCard(
                                event = event,
                                onClickSlug = {
                                    if (event.slug.isNotBlank()) onOpenLinkAnalytics(event.slug)
                                },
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
private fun RealtimeWindowChip(
    selected: RealtimeWindow,
    onSelect: (RealtimeWindow) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = true,
            onClick = { expanded = true },
            label = { Text(stringResource(realtimeWindowLabelRes(selected))) },
            leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            RealtimeWindow.entries.forEach { window ->
                DropdownMenuItem(
                    text = { Text(stringResource(realtimeWindowLabelRes(window))) },
                    onClick = {
                        expanded = false
                        onSelect(window)
                    },
                    leadingIcon = {
                        if (window == selected) {
                            Icon(Icons.Rounded.Check, contentDescription = null)
                        } else {
                            Spacer(Modifier.width(24.dp))
                        }
                    },
                )
            }
        }
    }
}

private fun realtimeWindowLabelRes(window: RealtimeWindow): Int = when (window) {
    RealtimeWindow.LAST_5M -> R.string.realtime_window_5m
    RealtimeWindow.LAST_10M -> R.string.realtime_window_10m
    RealtimeWindow.LAST_30M -> R.string.realtime_window_30m
    RealtimeWindow.LAST_1H -> R.string.realtime_window_1h
    RealtimeWindow.LAST_6H -> R.string.realtime_window_6h
    RealtimeWindow.LAST_12H -> R.string.realtime_window_12h
    RealtimeWindow.LAST_24H -> R.string.realtime_window_24h
    RealtimeWindow.TODAY -> R.string.date_preset_today
}

@Composable
private fun RealtimeStatusBadge(
    paused: Boolean,
    hasError: Boolean,
    refreshSeconds: Int,
) {
    val dotColor = when {
        hasError -> MaterialTheme.colorScheme.error
        paused -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.primary
    }
    val dotAlpha = if (!paused && !hasError) {
        val transition = rememberInfiniteTransition(label = "realtime-pulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "dot-alpha",
        ).value
    } else {
        1f
    }
    val label = when {
        hasError -> stringResource(R.string.realtime_status_error)
        paused -> stringResource(R.string.realtime_status_paused)
        else -> stringResource(R.string.realtime_status_live, refreshSeconds)
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun RealtimeLocationsCard(locations: List<RealtimeLocation>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.realtime_locations_title),
                style = MaterialTheme.typography.titleSmall,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                locations.take(10).forEach { loc ->
                    val name = loc.city.ifBlank { "${loc.latitude}, ${loc.longitude}" }
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                text = "$name · ${formatCompactNumber(loc.count)}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RealtimeEventCard(
    event: RealtimeLogEvent,
    onClickSlug: () -> Unit,
) {
    val flag = remember(event.country) {
        event.country?.takeIf { it.length == 2 && it.all(Char::isLetter) }?.let { countryFlag(it) }
    }
    val haptics = rememberAppHaptics()
    val details = remember(event) {
        listOfNotNull(
            event.domain?.takeIf { it.isNotBlank() },
            event.os?.takeIf { it.isNotBlank() },
            event.browser?.takeIf { it.isNotBlank() },
            event.city?.takeIf { it.isNotBlank() },
            event.colo?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
    }
    val relativeTime = remember(event.timestamp) {
        if (event.timestamp > 0L) {
            DateUtils.getRelativeTimeSpanString(
                event.timestamp * 1000L,
                System.currentTimeMillis(),
                DateUtils.SECOND_IN_MILLIS,
            ).toString()
        } else {
            ""
        }
    }

    Card(
        onClick = {
            haptics.tap()
            onClickSlug()
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (flag != null) {
                Text(text = flag, style = MaterialTheme.typography.headlineSmall)
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = event.slug.ifBlank { "-" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    if (relativeTime.isNotEmpty()) {
                        Text(
                            text = relativeTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (details.isNotEmpty()) {
                    Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
