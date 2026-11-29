package cool.sink.mobile.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import cool.sink.mobile.data.LinkCounters
import cool.sink.mobile.data.SearchItem
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.data.TagCount
import cool.sink.mobile.data.TagMatchMode
import cool.sink.mobile.ui.asString
import cool.sink.mobile.ui.buildShortUrl
import cool.sink.mobile.ui.components.ConfirmDialog
import cool.sink.mobile.ui.components.EmptyState
import cool.sink.mobile.ui.components.InfoRow
import cool.sink.mobile.ui.components.LinkFavicon
import cool.sink.mobile.ui.components.QrCodeDialog
import cool.sink.mobile.ui.components.TagPill
import cool.sink.mobile.ui.components.sinkTextFieldColors
import cool.sink.mobile.ui.copyToClipboard
import cool.sink.mobile.ui.rememberOpenUrl
import cool.sink.mobile.ui.shareText
import cool.sink.mobile.ui.vm.LinksViewModel
import cool.sink.mobile.ui.vm.SortOption
import cool.sink.mobile.ui.vm.StatusFilter
import cool.sink.mobile.util.decodeUrlForDisplay
import cool.sink.mobile.util.formatDate
import cool.sink.mobile.util.formatDateTime
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinksScreen(
    repository: SinkRepository,
    refreshSignal: Boolean,
    onRefreshHandled: () -> Unit,
    onCreate: () -> Unit,
    onEdit: (String) -> Unit,
    onAnalytics: (String) -> Unit,
    onSettings: () -> Unit,
    viewModel: LinksViewModel = viewModel(factory = LinksViewModel.factory(repository)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val openUrl = rememberOpenUrl()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    var selectedLink by remember { mutableStateOf<Link?>(null) }
    var pendingDelete by remember { mutableStateOf<Link?>(null) }
    var qrUrl by remember { mutableStateOf<String?>(null) }
    var showTagPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(message.resolve(context)) }
    }
    LaunchedEffect(refreshSignal) {
        if (refreshSignal) {
            onRefreshHandled()
            viewModel.refresh(showIndicator = false)
        }
    }

    fun copyLink(link: Link) {
        copyToClipboard(context, context.getString(R.string.clip_label_short_link), buildShortUrl(state.baseUrl, link.slug))
        scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_copied)) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val count = state.totalCount
                    val titleText = stringResource(R.string.links_title)
                    Text(if (count != null) "$titleText · $count" else titleText)
                },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreate,
                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.action_new)) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = sinkTextFieldColors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            )

            // Filters and sorting apply to the list; search has its own result set.
            if (state.query.isBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChipDropdown(
                        label = stringResource(state.sort.labelRes),
                        icon = Icons.AutoMirrored.Outlined.Sort,
                        options = SortOption.entries.map { it to stringResource(it.labelRes) },
                        selectedOption = state.sort,
                        onSelect = viewModel::onSortChange,
                    )
                    ChipDropdown(
                        label = stringResource(state.status.labelRes),
                        icon = Icons.Outlined.FilterList,
                        options = StatusFilter.entries.map { it to stringResource(it.labelRes) },
                        selectedOption = state.status,
                        onSelect = viewModel::onStatusChange,
                    )
                    if (state.tags.isNotEmpty() || state.selectedTags.isNotEmpty()) {
                        FilterChip(
                            selected = state.selectedTags.isNotEmpty(),
                            onClick = { showTagPicker = true },
                            label = {
                                Text(
                                    when {
                                        state.selectedTags.isEmpty() -> stringResource(R.string.filter_tag)
                                        state.selectedTags.size == 1 -> state.selectedTags.first()
                                        else -> stringResource(R.string.filter_tags_count, state.selectedTags.size)
                                    },
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Label,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = {
                                Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
                            },
                        )
                    }
                }
                if (state.selectedTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        state.selectedTags.forEach { tag ->
                            InputChip(
                                selected = true,
                                onClick = { viewModel.removeSelectedTag(tag) },
                                label = { Text(tag, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_remove),
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                        if (state.selectedTags.size >= 2) {
                            TextButton(onClick = viewModel::clearSelectedTags) {
                                Text(stringResource(R.string.action_clear))
                            }
                        }
                    }
                }
            }

            if (state.searching) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.loading || (state.loadingMore && state.links.isEmpty()) -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }

                    state.error != null && state.links.isEmpty() && state.searchResults == null -> EmptyState(
                        icon = Icons.Outlined.CloudOff,
                        title = stringResource(R.string.state_load_failed),
                        subtitle = state.error?.asString().orEmpty(),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = { viewModel.refresh() },
                    )

                    state.searchResults != null -> {
                        val results = state.searchResults.orEmpty()
                        if (results.isEmpty() && !state.searching) {
                            EmptyState(
                                icon = Icons.Outlined.Search,
                                title = stringResource(R.string.state_no_results),
                                subtitle = stringResource(R.string.state_no_results_hint),
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 4.dp,
                                    bottom = 100.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(results, key = { it.slug }, contentType = { "search-result" }) { item ->
                                    SearchResultRow(
                                        item = item,
                                        host = state.host,
                                        onClick = { onEdit(item.slug) },
                                        onCopy = {
                                            copyToClipboard(
                                                context,
                                                context.getString(R.string.clip_label_short_link),
                                                buildShortUrl(state.baseUrl, item.slug),
                                            )
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_copied)) }
                                        },
                                        onAnalytics = { onAnalytics(item.slug) },
                                    )
                                }
                            }
                        }
                    }

                    state.links.isEmpty() && !state.listComplete -> EmptyState(
                        icon = Icons.Outlined.Search,
                        title = stringResource(R.string.state_no_results),
                        subtitle = stringResource(R.string.state_no_results_hint),
                        actionLabel = stringResource(R.string.action_load_more),
                        onAction = viewModel::loadMore,
                    )

                    state.links.isEmpty() -> EmptyState(
                        icon = Icons.Outlined.LinkOff,
                        title = stringResource(R.string.state_no_links),
                        subtitle = stringResource(R.string.state_no_links_hint),
                        actionLabel = stringResource(R.string.action_new_link),
                        onAction = onCreate,
                    )

                    else -> PullToRefreshBox(
                        isRefreshing = state.refreshing,
                        onRefresh = { viewModel.refresh(showIndicator = false, fromPull = true) },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        val listState = rememberLazyListState()
                        LaunchedEffect(
                            listState,
                            state.listComplete,
                            state.loadingMore,
                            state.loadMoreFailed,
                            state.manualLoadMoreRequired,
                            state.links.size,
                        ) {
                            if (state.listComplete || state.loadingMore || state.loadMoreFailed || state.manualLoadMoreRequired || state.links.isEmpty()) {
                                return@LaunchedEffect
                            }
                            snapshotFlow {
                                val info = listState.layoutInfo
                                val total = info.totalItemsCount
                                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
                                total > 0 && lastVisible >= total - 5
                            }
                                .distinctUntilChanged()
                                .collect { shouldLoad ->
                                    if (shouldLoad) viewModel.loadMore()
                                }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(scrollBehavior.nestedScrollConnection),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 100.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(state.links, key = { it.slug }, contentType = { "link" }) { link ->
                                LinkCard(
                                    link = link,
                                    counters = link.id?.let { state.counters[it] },
                                    onOpen = { selectedLink = link },
                                    onCopy = { copyLink(link) },
                                    onOpenTarget = {
                                        if (!openUrl(link.url)) {
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_no_browser)) }
                                        }
                                    },
                                    onShare = {
                                        shareText(context, buildShortUrl(state.baseUrl, link.slug))
                                    },
                                    onEdit = { onEdit(link.slug) },
                                    onAnalytics = { onAnalytics(link.slug) },
                                    onDelete = { pendingDelete = link },
                                )
                            }
                            if (!state.listComplete) {
                                item(key = "load-more", contentType = "load-more") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        when {
                                            state.loadingMore -> CircularProgressIndicator(
                                                modifier = Modifier.size(24.dp),
                                                strokeWidth = 2.dp,
                                            )

                                            state.loadMoreFailed -> TextButton(onClick = { viewModel.loadMore() }) {
                                                Text(stringResource(R.string.action_retry))
                                            }

                                            state.manualLoadMoreRequired -> TextButton(onClick = { viewModel.loadMore() }) {
                                                Text(stringResource(R.string.action_load_more))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedLink?.let { link ->
        val shortUrl = buildShortUrl(state.baseUrl, link.slug)
        LinkDetailSheet(
            link = link,
            counters = link.id?.let { state.counters[it] },
            host = state.host,
            shortUrl = shortUrl,
            onDismiss = { selectedLink = null },
            onCopy = { copyLink(link) },
            onOpen = { if (!openUrl(shortUrl)) scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_no_browser)) } },
            onShare = { shareText(context, shortUrl) },
            onQrCode = { qrUrl = shortUrl },
            onEdit = {
                selectedLink = null
                onEdit(link.slug)
            },
            onAnalytics = {
                selectedLink = null
                onAnalytics(link.slug)
            },
            onDelete = {
                selectedLink = null
                pendingDelete = link
            },
        )
    }

    pendingDelete?.let { link ->
        ConfirmDialog(
            title = stringResource(R.string.dialog_delete_title),
            message = stringResource(R.string.dialog_delete_message, link.slug),
            onConfirm = {
                viewModel.delete(link)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    qrUrl?.let { url ->
        QrCodeDialog(text = url, onDismiss = { qrUrl = null })
    }

    if (showTagPicker) {
        TagPickerSheet(
            tags = state.tags,
            initialSelected = state.selectedTags,
            initialMatchMode = state.tagMatchMode,
            onApply = { selected, mode ->
                showTagPicker = false
                viewModel.onTagsFilterChange(selected, mode)
            },
            onDismiss = { showTagPicker = false },
        )
    }
}

@Composable
private fun ChipDropdown(
    label: String,
    icon: ImageVector,
    options: List<Pair<String?, String>>,
    selectedOption: String?,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = true,
            onClick = { expanded = true },
            label = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                    leadingIcon = {
                        if (value == selectedOption) {
                            Icon(Icons.Outlined.Check, contentDescription = null)
                        } else {
                            Spacer(Modifier.width(24.dp))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun ChipDropdown(
    label: String,
    icon: ImageVector,
    options: List<Pair<SortOption, String>>,
    selectedOption: SortOption,
    onSelect: (SortOption) -> Unit,
) = ChipDropdown(
    label = label,
    icon = icon,
    options = options.map { it.first.apiValue to it.second },
    selectedOption = selectedOption.apiValue,
    onSelect = { value -> options.firstOrNull { it.first.apiValue == value }?.let { onSelect(it.first) } },
)

@Composable
private fun ChipDropdown(
    label: String,
    icon: ImageVector,
    options: List<Pair<StatusFilter, String>>,
    selectedOption: StatusFilter,
    onSelect: (StatusFilter) -> Unit,
) = ChipDropdown(
    label = label,
    icon = icon,
    options = options.map { it.first.apiValue to it.second },
    selectedOption = selectedOption.apiValue,
    onSelect = { value -> options.firstOrNull { it.first.apiValue == value }?.let { onSelect(it.first) } },
)

@Composable
private fun LinkCard(
    link: Link,
    counters: LinkCounters?,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onOpenTarget: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onAnalytics: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val summary = remember(link.title, link.description, link.comment) {
        link.title?.trim()?.takeIf { it.isNotEmpty() }
            ?: link.description?.trim()?.takeIf { it.isNotEmpty() }
            ?: link.comment?.trim()?.takeIf { it.isNotEmpty() }
    }
    val createdDate = remember(link.createdAt) { formatDate(link.createdAt) ?: "-" }
    val expirationDate = remember(link.expiration) { link.expiration?.let { formatDate(it) ?: "-" } }
    val displayUrl = remember(link.url) { decodeUrlForDisplay(link.url) }

    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 6.dp, bottom = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinkFavicon(url = link.url, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = link.slug,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (link.unsafe == true) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = stringResource(R.string.link_unsafe),
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                        if (link.isExpired) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.status_expired),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                    if (!summary.isNullOrEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.menu_copy_link),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onOpenTarget) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = stringResource(R.string.cd_open_target),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.cd_more_actions))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_share)) },
                            leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShare()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_analytics)) },
                            leadingIcon = { Icon(Icons.Outlined.Analytics, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onAnalytics()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_edit)) },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = createdDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (expirationDate != null) {
                    VerticalDivider(
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .height(14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Icon(
                        imageVector = Icons.Outlined.HourglassEmpty,
                        contentDescription = null,
                        tint = if (link.isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = expirationDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (link.isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                VerticalDivider(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .height(14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Text(
                    text = displayUrl,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            if (counters != null || link.tags.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (counters != null) {
                        StatBadge(
                            icon = Icons.Outlined.TouchApp,
                            value = counters.visits,
                            label = stringResource(R.string.stat_visits),
                        )
                        Spacer(Modifier.width(6.dp))
                        StatBadge(
                            icon = Icons.Outlined.People,
                            value = counters.visitors,
                            label = stringResource(R.string.stat_visitors),
                        )
                        Spacer(Modifier.width(6.dp))
                        StatBadge(
                            icon = Icons.Outlined.LocalFireDepartment,
                            value = counters.referers,
                            label = stringResource(R.string.stat_referers),
                        )
                    }
                    if (link.tags.isNotEmpty()) {
                        val visibleTags = link.tags.take(2)
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            visibleTags.forEachIndexed { index, tag ->
                                TagPill(tag, modifier = Modifier.weight(1f, fill = false))
                                if (index < visibleTags.lastIndex) Spacer(Modifier.width(6.dp))
                            }
                            if (link.tags.size > visibleTags.size) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "+${link.tags.size - visibleTags.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                        }
                    } else if (counters != null) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBadge(icon: ImageVector, value: Long, label: String) {
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(value.toString(), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SearchResultRow(
    item: SearchItem,
    host: String,
    onClick: () -> Unit,
    onCopy: () -> Unit,
    onAnalytics: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 6.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "$host/${item.slug}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = decodeUrlForDisplay(item.url),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.menu_copy_link),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onAnalytics) {
                Icon(
                    imageVector = Icons.Outlined.Analytics,
                    contentDescription = stringResource(R.string.action_analytics),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagPickerSheet(
    tags: List<TagCount>,
    initialSelected: Set<String>,
    initialMatchMode: TagMatchMode,
    onApply: (Set<String>, TagMatchMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selected by remember(initialSelected) { mutableStateOf(initialSelected) }
    var matchMode by remember(initialMatchMode) { mutableStateOf(initialMatchMode) }
    var search by remember { mutableStateOf("") }

    val availableTags = remember(tags, selected, search) {
        val knownMap = tags.associateBy { it.name }
        val combined = (tags.map { it.name } + selected).distinct().map { name ->
            knownMap[name] ?: TagCount(name = name, count = 0)
        }
        val needle = search.trim()
        if (needle.isEmpty()) combined else combined.filter { it.name.contains(needle, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.filter_tags_sheet_title), style = MaterialTheme.typography.titleMedium)
                if (selected.isNotEmpty()) {
                    TextButton(onClick = { selected = emptySet() }) {
                        Text(stringResource(R.string.action_clear))
                    }
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.filter_tags_search_placeholder)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = sinkTextFieldColors(),
            )

            if (selected.size >= 2) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = matchMode == TagMatchMode.ALL,
                        onClick = { matchMode = TagMatchMode.ALL },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) {
                        Text(stringResource(R.string.filter_tag_match_all))
                    }
                    SegmentedButton(
                        selected = matchMode == TagMatchMode.ANY,
                        onClick = { matchMode = TagMatchMode.ANY },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) {
                        Text(stringResource(R.string.filter_tag_match_any))
                    }
                }
            }

            if (availableTags.isEmpty()) {
                Text(
                    text = stringResource(R.string.state_no_results),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                ) {
                    items(availableTags, key = { it.name }) { tag ->
                        val checked = tag.name in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selected = if (checked) selected - tag.name else selected + tag.name
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selected = if (isChecked) selected + tag.name else selected - tag.name
                                },
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tag.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (tag.count > 0) {
                                Text(
                                    text = tag.count.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onApply(selected, matchMode) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (selected.isEmpty()) {
                        stringResource(R.string.filter_all_tags)
                    } else {
                        stringResource(R.string.filter_tags_apply, selected.size)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkDetailSheet(
    link: Link,
    counters: LinkCounters?,
    host: String,
    shortUrl: String,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onQrCode: () -> Unit,
    onEdit: () -> Unit,
    onAnalytics: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinkFavicon(url = link.url, size = 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = link.slug,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = host,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (link.isExpired) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.status_expired),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            Text(
                text = decodeUrlForDisplay(link.url),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )

            if (!link.comment.isNullOrBlank()) {
                Text(
                    text = link.comment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (link.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    link.tags.forEach { TagPill(it) }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            InfoRow(stringResource(R.string.info_created), formatDateTime(link.createdAt) ?: "-")
            InfoRow(stringResource(R.string.info_updated), formatDateTime(link.updatedAt) ?: "-")
            if (link.expiration != null) {
                InfoRow(stringResource(R.string.info_expires), formatDateTime(link.expiration) ?: "-")
            }
            if (counters != null) {
                Surface(
                    onClick = onAnalytics,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatBadge(
                            icon = Icons.Outlined.TouchApp,
                            value = counters.visits,
                            label = stringResource(R.string.stat_visits),
                        )
                        StatBadge(
                            icon = Icons.Outlined.People,
                            value = counters.visitors,
                            label = stringResource(R.string.stat_visitors),
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Outlined.Analytics,
                            contentDescription = stringResource(R.string.action_analytics),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_copy))
                }
                OutlinedButton(
                    onClick = onQrCode,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.qr_code_title))
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_share))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpen, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_open))
                }
                OutlinedButton(onClick = onAnalytics, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_analytics))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_edit))
                }
                TextButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            }
            Text(
                text = shortUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
