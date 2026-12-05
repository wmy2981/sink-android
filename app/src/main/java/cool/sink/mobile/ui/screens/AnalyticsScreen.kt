package cool.sink.mobile.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cool.sink.mobile.R
import cool.sink.mobile.data.Link
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.ui.asString
import cool.sink.mobile.ui.buildShortUrl
import cool.sink.mobile.ui.components.CountersRow
import cool.sink.mobile.ui.components.DateRangeSelector
import cool.sink.mobile.ui.components.EmptyState
import cool.sink.mobile.ui.components.LinkFavicon
import cool.sink.mobile.ui.components.MetricGroupCard
import cool.sink.mobile.ui.components.QrCodeDialog
import cool.sink.mobile.ui.components.SinkPullToRefreshBox
import cool.sink.mobile.ui.components.SlugFilterRow
import cool.sink.mobile.ui.components.sinkTopAppBarColors
import cool.sink.mobile.ui.components.TrendChartCard
import cool.sink.mobile.ui.components.WeeklyHeatmapCard
import cool.sink.mobile.ui.components.sinkTextFieldColors
import cool.sink.mobile.ui.copyToClipboard
import cool.sink.mobile.ui.layout.CenteredContentBox
import cool.sink.mobile.ui.layout.LocalAppWidthClass
import cool.sink.mobile.ui.rememberAppHaptics
import cool.sink.mobile.ui.rememberOpenUrl
import cool.sink.mobile.ui.vm.AnalyticsViewModel
import cool.sink.mobile.ui.vm.AnalyticsViewMode
import cool.sink.mobile.ui.vm.MetricDimension
import cool.sink.mobile.ui.vm.MetricGroup
import cool.sink.mobile.util.decodeUrlForDisplay
import cool.sink.mobile.util.shortLinkUrl
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    repository: SinkRepository,
    slug: String? = null,
    refreshSignal: Boolean = false,
    onRefreshHandled: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    onOpenLinkAnalytics: (String) -> Unit = {},
    onEditLink: (String) -> Unit = {},
    viewModel: AnalyticsViewModel = viewModel(
        key = "analytics:${slug.orEmpty()}",
        factory = AnalyticsViewModel.factory(repository, slug),
    ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val openUrl = rememberOpenUrl()
    val haptics = rememberAppHaptics()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val widthClass = LocalAppWidthClass.current
    val horizontalPadding = widthClass.horizontalPadding
    var qrUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshSignal) {
        if (refreshSignal) {
            onRefreshHandled()
            viewModel.refresh()
        }
    }

    Scaffold(
        topBar = {
            if (state.isLinkDetail) {
                TopAppBar(
                    title = {
                        Text(
                            text = state.targetSlug ?: stringResource(R.string.analytics_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        if (onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                            }
                        }
                    },
                    actions = {
                        state.link?.let { link ->
                            IconButton(onClick = { onEditLink(link.slug) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_edit))
                            }
                        }
                    },
                    colors = sinkTopAppBarColors(),
                )
            } else {
                TopAppBar(
                    title = { Text(stringResource(R.string.analytics_title)) },
                    actions = {
                        if (onSettings != null) {
                            IconButton(onClick = onSettings) {
                                Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings))
                            }
                        }
                    },
                    colors = sinkTopAppBarColors(),
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.isLinkDetail && state.linkError != null && state.link == null) {
            EmptyState(
                icon = Icons.Rounded.CloudOff,
                title = stringResource(R.string.state_load_failed),
                subtitle = state.linkError?.asString().orEmpty(),
                actionLabel = stringResource(R.string.action_retry),
                onAction = { viewModel.refresh() },
                modifier = Modifier.padding(innerPadding),
            )
            return@Scaffold
        }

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
                    .then(if (!state.isLinkDetail) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier),
                contentPadding = PaddingValues(start = horizontalPadding, end = horizontalPadding, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                state.link?.let { link ->
                    item(key = "link-header") {
                        val shortUrl = shortLinkUrl(state.baseUrl, link.slug, link.domain)
                        LinkSummaryHeader(
                            link = link,
                            shortUrl = shortUrl,
                            onCopy = {
                                haptics.confirm()
                                copyToClipboard(context, context.getString(R.string.clip_label_short_link), shortUrl)
                                scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_copied)) }
                            },
                            onOpen = {
                                if (!openUrl(shortUrl)) {
                                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_no_browser)) }
                                }
                            },
                            onQrCode = { qrUrl = shortUrl },
                        )
                    }
                }

                item(key = "controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!state.isLinkDetail) {
                            SlugFilterRow(
                                repository = repository,
                                selectedSlugs = state.selectedSlugs,
                                onSlugsChange = viewModel::onSelectedSlugsChange,
                            )
                            if (state.configuredDomains.isNotEmpty() || state.selectedDomain != null) {
                                DomainFilterChip(
                                    domains = state.configuredDomains,
                                    selectedDomain = state.selectedDomain,
                                    onSelect = viewModel::onSelectedDomainChange,
                                )
                            }
                        }
                        DateRangeSelector(
                            preset = state.preset,
                            startAt = state.startAt,
                            endAt = state.endAt,
                            onSelectPreset = viewModel::selectPreset,
                            onSelectCustomRange = viewModel::selectCustomRange,
                        )
                    }
                }

                item(key = "counters") {
                    CountersRow(
                        counters = state.counters,
                        loading = state.loadingCounters || state.loadingLink,
                        errorText = state.countersError?.asString(),
                        onRetry = { viewModel.refresh() },
                    )
                }

                item(key = "chart-mode") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = state.viewMode == AnalyticsViewMode.TREND,
                            onClick = { if (state.viewMode != AnalyticsViewMode.TREND) haptics.tick(); viewModel.selectViewMode(AnalyticsViewMode.TREND) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) {
                            Text(stringResource(R.string.analytics_trend))
                        }
                        SegmentedButton(
                            selected = state.viewMode == AnalyticsViewMode.HEATMAP,
                            onClick = { if (state.viewMode != AnalyticsViewMode.HEATMAP) haptics.tick(); viewModel.selectViewMode(AnalyticsViewMode.HEATMAP) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) {
                            Text(stringResource(R.string.analytics_heatmap))
                        }
                    }
                }

                item(key = "chart") {
                    AnimatedContent(
                        targetState = state.viewMode,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "analytics-chart-mode",
                    ) { mode ->
                        if (mode == AnalyticsViewMode.TREND) {
                            TrendChartCard(
                                views = state.views,
                                startAt = state.startAt,
                                endAt = state.endAt,
                                loading = state.loadingChart || state.loadingLink,
                                errorText = state.chartError?.asString(),
                                onRetry = { viewModel.refresh() },
                            )
                        } else {
                            WeeklyHeatmapCard(
                                data = state.heatmap,
                                metric = state.heatmapMetric,
                                loading = state.loadingChart || state.loadingLink,
                                errorText = state.chartError?.asString(),
                                onMetricChange = { metric ->
                                    haptics.tick()
                                    viewModel.selectHeatmapMetric(metric)
                                },
                                onRetry = { viewModel.refresh() },
                            )
                        }
                    }
                }

                if (widthClass.isWide) {
                    MetricGroup.entries.chunked(2).forEachIndexed { rowIndex, rowGroups ->
                        item(key = "metric-row-$rowIndex", contentType = "metric-group-row") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                rowGroups.forEach { group ->
                                    val availableDims = if (state.isLinkDetail && group == MetricGroup.TRAFFIC) {
                                        listOf(MetricDimension.REFERER)
                                    } else {
                                        group.dimensions
                                    }
                                    val selectedDim = state.selectedDimensions[group]
                                        ?.takeIf { it in availableDims }
                                        ?: availableDims.first()
                                    Box(modifier = Modifier.weight(1f)) {
                                        MetricGroupCard(
                                            group = group,
                                            dimensions = availableDims,
                                            selectedDimension = selectedDim,
                                            items = state.metricsCache[selectedDim],
                                            loading = selectedDim in state.loadingMetrics || state.loadingLink,
                                            errorText = state.metricErrors[selectedDim]?.asString(),
                                            onSelectDimension = { dim -> viewModel.selectDimension(group, dim) },
                                            onRetry = { viewModel.retryMetric(selectedDim) },
                                            onSlugClick = if (state.isLinkDetail) null else onOpenLinkAnalytics,
                                        )
                                    }
                                }
                                if (rowGroups.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    MetricGroup.entries.forEach { group ->
                        item(key = "metric-${group.name}", contentType = "metric-group") {
                            val availableDims = if (state.isLinkDetail && group == MetricGroup.TRAFFIC) {
                                listOf(MetricDimension.REFERER)
                            } else {
                                group.dimensions
                            }
                            val selectedDim = state.selectedDimensions[group]
                                ?.takeIf { it in availableDims }
                                ?: availableDims.first()
                            MetricGroupCard(
                                group = group,
                                dimensions = availableDims,
                                selectedDimension = selectedDim,
                                items = state.metricsCache[selectedDim],
                                loading = selectedDim in state.loadingMetrics || state.loadingLink,
                                errorText = state.metricErrors[selectedDim]?.asString(),
                                onSelectDimension = { dim -> viewModel.selectDimension(group, dim) },
                                onRetry = { viewModel.retryMetric(selectedDim) },
                                onSlugClick = if (state.isLinkDetail) null else onOpenLinkAnalytics,
                            )
                        }
                    }
                }
            }
            }
        }
    }

    qrUrl?.let { url ->
        QrCodeDialog(text = url, onDismiss = { qrUrl = null })
    }
}

@Composable
private fun LinkSummaryHeader(
    link: Link,
    shortUrl: String,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
    onQrCode: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LinkFavicon(url = link.url, size = 40.dp, customFavicon = link.favicon)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = shortUrl,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = decodeUrlForDisplay(link.url),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.action_copy), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onQrCode) {
                Icon(Icons.Rounded.QrCode2, contentDescription = stringResource(R.string.qr_code_title), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpen) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = stringResource(R.string.action_open), modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
internal fun DomainFilterChip(
    domains: List<String>,
    selectedDomain: String?,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val allLabel = stringResource(R.string.filter_all_domains)
    val options = remember(domains, selectedDomain, allLabel) {
        buildList<Pair<String?, String>> {
            add(null to allLabel)
            domains.forEach { domain -> add(domain to domain) }
            selectedDomain?.let { current ->
                if (domains.none { it.equals(current, ignoreCase = true) }) {
                    add(current to current)
                }
            }
        }
    }
    Box {
        FilterChip(
            selected = selectedDomain != null,
            onClick = { expanded = true },
            label = { Text(selectedDomain ?: stringResource(R.string.filter_domain)) },
            leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                    leadingIcon = {
                        if (value == selectedDomain) {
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
