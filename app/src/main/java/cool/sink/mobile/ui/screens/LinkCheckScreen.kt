package cool.sink.mobile.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cool.sink.mobile.R
import cool.sink.mobile.data.LinkCheckResult
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.ui.asString
import cool.sink.mobile.ui.components.ConfirmDialog
import cool.sink.mobile.ui.components.EmptyState
import cool.sink.mobile.ui.components.ErrorBannerCard
import cool.sink.mobile.ui.layout.CenteredContentBox
import cool.sink.mobile.ui.layout.LocalAppWidthClass
import cool.sink.mobile.ui.rememberAppHaptics
import cool.sink.mobile.ui.rememberOpenUrl
import cool.sink.mobile.ui.vm.LinkCheckTab
import cool.sink.mobile.ui.vm.LinkCheckViewModel
import cool.sink.mobile.util.decodeUrlForDisplay
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkCheckScreen(
    repository: SinkRepository,
    onSettings: () -> Unit,
    onEditLink: (String) -> Unit,
    onAnalyticsLink: (String) -> Unit,
    viewModel: LinkCheckViewModel = viewModel(factory = LinkCheckViewModel.factory(repository)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val openUrl = rememberOpenUrl()
    val haptics = rememberAppHaptics()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val widthClass = LocalAppWidthClass.current

    var showClearDialog by remember { mutableStateOf(false) }
    var pendingDeleteSlug by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it.resolve(context)) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.check_title)) },
                actions = {
                    if (state.results.isNotEmpty() && !state.checking) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.check_clear))
                        }
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        CenteredContentBox(
            maxWidth = 960.dp,
            modifier = Modifier.padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(
                    start = widthClass.horizontalPadding,
                    end = widthClass.horizontalPadding,
                    top = 6.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            item(key = "config") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = state.totalCount?.let { stringResource(R.string.check_total_links, it) }
                                    ?: stringResource(R.string.check_total_links_unknown),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (state.countLoadFailed && !state.checking) {
                                TextButton(onClick = viewModel::loadTotalCount) {
                                    Text(stringResource(R.string.action_retry))
                                }
                            }
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(stringResource(R.string.check_batch_size), style = MaterialTheme.typography.bodyMedium)
                                Text(state.batchSize.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = state.batchSize.toFloat(),
                                onValueChange = { val next = it.roundToInt(); if (next != state.batchSize) { haptics.tick(); viewModel.setBatchSize(next) } },
                                valueRange = 1f..10f,
                                steps = 8,
                                enabled = !state.checking,
                            )
                        }
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(stringResource(R.string.check_timeout_seconds), style = MaterialTheme.typography.bodyMedium)
                                Text("${state.timeoutSeconds}s", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            Slider(
                                value = state.timeoutSeconds.toFloat(),
                                onValueChange = { val next = it.roundToInt(); if (next != state.timeoutSeconds) { haptics.tick(); viewModel.setTimeoutSeconds(next) } },
                                valueRange = 1f..30f,
                                enabled = !state.checking,
                            )
                        }

                        if (state.checking || state.results.isNotEmpty()) {
                            val knownTotal = state.totalCount?.coerceAtLeast(state.results.size)
                            if (knownTotal != null && knownTotal > 0) {
                                val progress = (state.results.size.toFloat() / knownTotal.toFloat()).coerceIn(0f, 1f)
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                )
                                Text(
                                    text = stringResource(
                                        R.string.check_progress_summary,
                                        state.results.size,
                                        knownTotal,
                                        state.okCount,
                                        state.abnormalCount,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                if (state.checking) {
                                    LinearProgressIndicator(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp)),
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        R.string.check_progress_summary_unknown,
                                        state.results.size,
                                        state.okCount,
                                        state.abnormalCount,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        state.error?.let { err ->
                            ErrorBannerCard(message = err.asString())
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (state.checking) {
                                OutlinedButton(
                                    onClick = { haptics.reject(); viewModel.stopCheck() },
                                    enabled = !state.stopRequested,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        stringResource(
                                            if (state.stopRequested) R.string.check_stopping else R.string.check_stop,
                                        ),
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { haptics.confirm(); viewModel.startCheck() },
                                    enabled = state.canStart,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.check_start))
                                }
                            }
                        }
                    }
                }
            }

            if (state.results.isNotEmpty()) {
                item(key = "tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = state.selectedTab == LinkCheckTab.Abnormal,
                            onClick = { haptics.tick(); viewModel.selectTab(LinkCheckTab.Abnormal) },
                            label = { Text(stringResource(R.string.check_tab_abnormal, state.abnormalCount)) },
                        )
                        state.statusGroups.forEach { group ->
                            val tab = LinkCheckTab.Status(group.code)
                            FilterChip(
                                selected = state.selectedTab == tab,
                                onClick = { haptics.tick(); viewModel.selectTab(tab) },
                                label = { Text("${group.code} (${group.count})") },
                            )
                        }
                        FilterChip(
                            selected = state.selectedTab == LinkCheckTab.All,
                            onClick = { haptics.tick(); viewModel.selectTab(LinkCheckTab.All) },
                            label = { Text(stringResource(R.string.check_tab_all, state.results.size)) },
                        )
                    }
                }

                val filtered = state.filteredResults
                if (filtered.isEmpty()) {
                    item(key = "filtered-empty") {
                        EmptyState(
                            icon = Icons.Rounded.CheckCircleOutline,
                            title = stringResource(R.string.check_no_abnormal),
                            subtitle = stringResource(R.string.check_no_abnormal_hint),
                        )
                    }
                } else if (widthClass.isWide) {
                    val rows = filtered.chunked(2)
                    items(rows, key = { row -> row.joinToString(",") { it.slug } }, contentType = { "check-result-row" }) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            row.forEach { item ->
                                Box(modifier = Modifier.weight(1f)) {
                                    LinkCheckResultCard(
                                        item = item,
                                        onOpenUrl = {
                                            if (!openUrl(item.url)) {
                                                scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_no_browser)) }
                                            }
                                        },
                                        onEdit = { onEditLink(item.slug) },
                                        onAnalytics = { onAnalyticsLink(item.slug) },
                                        onDelete = { pendingDeleteSlug = item.slug },
                                    )
                                }
                            }
                            if (row.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.slug }, contentType = { "check-result" }) { item ->
                        LinkCheckResultCard(
                            item = item,
                            onOpenUrl = {
                                if (!openUrl(item.url)) {
                                    scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_no_browser)) }
                                }
                            },
                            onEdit = { onEditLink(item.slug) },
                            onAnalytics = { onAnalyticsLink(item.slug) },
                            onDelete = { pendingDeleteSlug = item.slug },
                        )
                    }
                }
            } else if (!state.checking) {
                item(key = "idle-empty") {
                    EmptyState(
                        icon = Icons.Rounded.HealthAndSafety,
                        title = stringResource(R.string.check_idle_title),
                        subtitle = stringResource(R.string.check_idle_hint),
                    )
                }
            }
            }
        }
    }

    if (showClearDialog) {
        ConfirmDialog(
            title = stringResource(R.string.check_clear_title),
            message = stringResource(R.string.check_clear_message),
            confirmLabel = stringResource(R.string.check_clear),
            onConfirm = {
                showClearDialog = false
                viewModel.clearResults()
            },
            onDismiss = { showClearDialog = false },
        )
    }

    pendingDeleteSlug?.let { slug ->
        ConfirmDialog(
            title = stringResource(R.string.dialog_delete_title),
            message = stringResource(R.string.dialog_delete_message, slug),
            onConfirm = {
                pendingDeleteSlug = null
                viewModel.deleteLink(slug)
            },
            onDismiss = { pendingDeleteSlug = null },
        )
    }
}

@Composable
private fun LinkCheckResultCard(
    item: LinkCheckResult,
    onOpenUrl: () -> Unit,
    onEdit: () -> Unit,
    onAnalytics: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val badgeBg = if (item.ok) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer
    val badgeFg = if (item.ok) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 6.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg,
                    contentColor = badgeFg,
                ) {
                    Text(
                        text = if (item.status > 0) item.status.toString() else "ERR",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = item.slug,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${item.duration} ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more_actions))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_open)) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onOpenUrl()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_analytics)) },
                            leadingIcon = { Icon(Icons.Rounded.Analytics, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onAnalytics()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_edit)) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }
            Text(
                text = decodeUrlForDisplay(item.url),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 10.dp),
            )
            if (!item.error.isNullOrBlank()) {
                Text(
                    text = item.error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(end = 10.dp),
                )
            }
        }
    }
}
