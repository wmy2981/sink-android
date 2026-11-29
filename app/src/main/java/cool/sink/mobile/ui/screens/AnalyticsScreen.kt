package cool.sink.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import cool.sink.mobile.ui.components.TrendChartCard
import cool.sink.mobile.ui.components.WeeklyHeatmapCard
import cool.sink.mobile.ui.components.sinkTextFieldColors
import cool.sink.mobile.ui.copyToClipboard
import cool.sink.mobile.ui.openUrl
import cool.sink.mobile.ui.vm.AnalyticsViewModel
import cool.sink.mobile.ui.vm.AnalyticsViewMode
import cool.sink.mobile.ui.vm.MetricDimension
import cool.sink.mobile.ui.vm.MetricGroup
import cool.sink.mobile.util.decodeUrlForDisplay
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
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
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
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                            }
                        }
                    },
                    actions = {
                        state.link?.let { link ->
                            IconButton(onClick = { onEditLink(link.slug) }) {
                                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit))
                            }
                        }
                    },
                )
            } else {
                LargeTopAppBar(
                    title = { Text(stringResource(R.string.analytics_title)) },
                    actions = {
                        if (onSettings != null) {
                            IconButton(onClick = onSettings) {
                                Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.cd_settings))
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior,
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        if (state.isLinkDetail && state.linkError != null && state.link == null) {
            EmptyState(
                icon = Icons.Outlined.CloudOff,
                title = stringResource(R.string.state_load_failed),
                subtitle = state.linkError?.asString().orEmpty(),
                actionLabel = stringResource(R.string.action_retry),
                onAction = { viewModel.refresh() },
                modifier = Modifier.padding(innerPadding),
            )
            return@Scaffold
        }

        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { viewModel.refresh(fromPull = true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (!state.isLinkDetail) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                state.link?.let { link ->
                    item(key = "link-header") {
                        val shortUrl = buildShortUrl(state.baseUrl, link.slug)
                        LinkSummaryHeader(
                            link = link,
                            shortUrl = shortUrl,
                            onCopy = {
                                copyToClipboard(context, context.getString(R.string.clip_label_short_link), shortUrl)
                                scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_copied)) }
                            },
                            onOpen = {
                                if (!openUrl(context, shortUrl)) {
                                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_no_browser)) }
                                }
                            },
                            onQrCode = { qrUrl = shortUrl },
                        )
                    }
                }

                item(key = "controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!state.isLinkDetail) {
                            OutlinedTextField(
                                value = state.slugFilter,
                                onValueChange = viewModel::onSlugFilterChange,
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text(stringResource(R.string.analytics_slug_filter_placeholder)) },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (state.slugFilter.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.onSlugFilterChange("") }) {
                                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_clear_search))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(28.dp),
                                colors = sinkTextFieldColors(
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DateRangeSelector(
                                preset = state.preset,
                                startAt = state.startAt,
                                endAt = state.endAt,
                                onSelectPreset = viewModel::selectPreset,
                                onSelectCustomRange = viewModel::selectCustomRange,
                            )
                            Spacer(Modifier.weight(1f))
                            FilterChip(
                                selected = state.viewMode == AnalyticsViewMode.TREND,
                                onClick = { viewModel.selectViewMode(AnalyticsViewMode.TREND) },
                                label = { Text(stringResource(R.string.analytics_trend)) },
                            )
                            FilterChip(
                                selected = state.viewMode == AnalyticsViewMode.HEATMAP,
                                onClick = { viewModel.selectViewMode(AnalyticsViewMode.HEATMAP) },
                                label = { Text(stringResource(R.string.analytics_heatmap)) },
                            )
                        }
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

                item(key = "chart") {
                    if (state.viewMode == AnalyticsViewMode.TREND) {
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
                            onMetricChange = viewModel::selectHeatmapMetric,
                            onRetry = { viewModel.refresh() },
                        )
                    }
                }

                MetricGroup.entries.forEach { group ->
                    item(key = "metric-${group.name}") {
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LinkFavicon(url = link.url, size = 40.dp)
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
                Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.action_copy), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onQrCode) {
                Icon(Icons.Outlined.QrCode2, contentDescription = stringResource(R.string.qr_code_title), modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onOpen) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = stringResource(R.string.action_open), modifier = Modifier.size(20.dp))
            }
        }
    }
}
