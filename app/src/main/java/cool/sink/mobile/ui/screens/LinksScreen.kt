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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearWavyProgressIndicator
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
import cool.sink.mobile.data.UNASSIGNED_OWNER
import cool.sink.mobile.ui.asString
import cool.sink.mobile.ui.buildShortUrl
import cool.sink.mobile.ui.components.ConfirmDialog
import cool.sink.mobile.ui.components.EmptyState
import cool.sink.mobile.ui.components.InfoRow
import cool.sink.mobile.ui.components.LinkFavicon
import cool.sink.mobile.ui.components.QrCodeDialog
import cool.sink.mobile.ui.components.SinkLoadingIndicator
import cool.sink.mobile.ui.components.SinkPullToRefreshBox
import cool.sink.mobile.ui.components.TagPill
import cool.sink.mobile.ui.components.sinkTextFieldColors
import cool.sink.mobile.ui.components.sinkTopAppBarColors
import cool.sink.mobile.ui.copyToClipboard
import cool.sink.mobile.ui.layout.LocalAppWidthClass
import cool.sink.mobile.ui.rememberAppHaptics
import cool.sink.mobile.ui.rememberOpenUrl
import cool.sink.mobile.ui.shareText
import cool.sink.mobile.ui.vm.LinksViewModel
import cool.sink.mobile.ui.vm.SortOption
import cool.sink.mobile.ui.vm.StatusFilter
import cool.sink.mobile.util.decodeUrlForDisplay
import cool.sink.mobile.util.formatDate
import cool.sink.mobile.util.formatDateTime
import cool.sink.mobile.util.shortLinkDisplay
import cool.sink.mobile.util.shortLinkUrl
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
    val haptics = rememberAppHaptics()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val widthClass = LocalAppWidthClass.current
    val horizontalPadding = widthClass.horizontalPadding

    var selectedLink by remember { mutableStateOf<Link?>(null) }
    var pendingDelete by remember { mutableStateOf<Link?>(null) }
    var pendingReassignOwner by remember { mutableStateOf<Link?>(null) }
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
        haptics.confirm()
        copyToClipboard(context, context.getString(R.string.clip_label_short_link), shortLinkUrl(state.baseUrl, link.slug, link.domain))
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
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings))
                    }
                },
                colors = sinkTopAppBarColors(),
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { haptics.tap(); onCreate() },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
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
                    .padding(horizontal = horizontalPadding, vertical = 4.dp),
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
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
                        .padding(horizontal = horizontalPadding, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChipDropdown(
                        label = stringResource(state.sort.labelRes),
                        icon = Icons.AutoMirrored.Rounded.Sort,
                        options = SortOption.entries.map { it to stringResource(it.labelRes) },
                        selectedOption = state.sort,
                        onSelect = viewModel::onSortChange,
                    )
                    ChipDropdown(
                        label = stringResource(state.status.labelRes),
                        icon = Icons.Rounded.FilterList,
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
                                    Icons.AutoMirrored.Rounded.Label,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = {
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null)
                            },
                        )
                    }
                    if (state.configuredDomains.isNotEmpty() || state.selectedDomain != null) {
                        val allDomainsLabel = stringResource(R.string.filter_all_domains)
                        val domainOptions = buildList<Pair<String?, String>> {
                            add(null to allDomainsLabel)
                            state.configuredDomains.forEach { domain -> add(domain to domain) }
                            state.selectedDomain?.let { current ->
                                if (state.configuredDomains.none { it.equals(current, ignoreCase = true) }) {
                                    add(current to current)
                                }
                            }
                        }
                        ChipDropdown(
                            label = state.selectedDomain ?: stringResource(R.string.filter_domain),
                            icon = Icons.Rounded.Language,
                            options = domainOptions,
                            selectedOption = state.selectedDomain,
                            onSelect = viewModel::onDomainChange,
                            highlighted = state.selectedDomain != null,
                        )
                    }
                    if (state.showOwnerControls && (state.owners.isNotEmpty() || state.selectedOwner != null)) {
                        val allOwnersLabel = stringResource(R.string.filter_all_owners)
                        val unassignedLabel = stringResource(R.string.owner_unassigned)
                        val ownerOptions = buildList<Pair<String?, String>> {
                            add(null to allOwnersLabel)
                            state.owners.forEach { item ->
                                val key = item.email ?: UNASSIGNED_OWNER
                                val name = item.email ?: unassignedLabel
                                add(key to "$name (${item.count})")
                            }
                        }
                        val ownerChipLabel = when (val current = state.selectedOwner) {
                            null -> stringResource(R.string.filter_owner)
                            UNASSIGNED_OWNER -> unassignedLabel
                            else -> current
                        }
                        ChipDropdown(
                            label = ownerChipLabel,
                            icon = Icons.Rounded.Person,
                            options = ownerOptions,
                            selectedOption = state.selectedOwner,
                            onSelect = viewModel::onOwnerChange,
                            highlighted = state.selectedOwner != null,
                        )
                    }
                }
                if (state.selectedTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = horizontalPadding, vertical = 2.dp),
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
                                        Icons.Rounded.Close,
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
                LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.loading || (state.loadingMore && state.links.isEmpty()) -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        SinkLoadingIndicator(contained = true)
                    }

                    state.error != null && state.links.isEmpty() && state.searchResults == null -> EmptyState(
                        icon = Icons.Rounded.CloudOff,
                        title = stringResource(R.string.state_load_failed),
                        subtitle = state.error?.asString().orEmpty(),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = { viewModel.refresh() },
                    )

                    state.searchResults != null -> {
                        val results = state.searchResults.orEmpty()
                        if (results.isEmpty() && !state.searching) {
                            EmptyState(
                                icon = Icons.Rounded.Search,
                                title = stringResource(R.string.state_no_results),
                                subtitle = stringResource(R.string.state_no_results_hint),
                            )
                        } else if (widthClass.isWide) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 340.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                                contentPadding = PaddingValues(
                                    start = horizontalPadding,
                                    end = horizontalPadding,
                                    top = 4.dp,
                                    bottom = 100.dp,
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                gridItems(results, key = { it.slug }, contentType = { "search-result" }) { item ->
                                    SearchResultRow(
                                        item = item,
                                        host = state.host,
                                        onClick = { onEdit(item.slug) },
                                        onCopy = {
                                            haptics.confirm()
                                            copyToClipboard(
                                                context,
                                                context.getString(R.string.clip_label_short_link),
                                                shortLinkUrl(state.baseUrl, item.slug, item.domain),
                                            )
                                            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_copied)) }
                                        },
                                        onAnalytics = { onAnalytics(item.slug) },
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                                contentPadding = PaddingValues(
                                    start = horizontalPadding,
                                    end = horizontalPadding,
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
                                            haptics.confirm()
                                            copyToClipboard(
                                                context,
                                                context.getString(R.string.clip_label_short_link),
                                                shortLinkUrl(state.baseUrl, item.slug, item.domain),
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
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.state_no_results),
                        subtitle = stringResource(R.string.state_no_results_hint),
                        actionLabel = stringResource(R.string.action_load_more),
                        onAction = viewModel::loadMore,
                    )

                    state.links.isEmpty() -> EmptyState(
                        icon = Icons.Rounded.LinkOff,
                        title = stringResource(R.string.state_no_links),
                        subtitle = stringResource(R.string.state_no_links_hint),
                        actionLabel = stringResource(R.string.action_new_link),
                        onAction = onCreate,
                    )

                    else -> SinkPullToRefreshBox(
                        isRefreshing = state.refreshing,
                        onRefresh = { viewModel.refresh(showIndicator = false, fromPull = true) },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (widthClass.isWide) {
                            val gridState = rememberLazyGridState()
                            LaunchedEffect(
                                gridState,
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
                                    val info = gridState.layoutInfo
                                    val total = info.totalItemsCount
                                    val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
                                    total > 0 && lastVisible >= total - 6
                                }
                                    .distinctUntilChanged()
                                    .collect { shouldLoad ->
                                        if (shouldLoad) viewModel.loadMore()
                                    }
                            }

                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Adaptive(minSize = 360.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                                contentPadding = PaddingValues(
                                    start = horizontalPadding,
                                    end = horizontalPadding,
                                    top = 4.dp,
                                    bottom = 100.dp,
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                gridItems(state.links, key = { it.slug }, contentType = { "link" }) { link ->
                                    LinkCard(
                                        link = link,
                                        host = state.host,
                                        counters = link.id?.let { state.counters[it] },
                                        showOwnerControls = state.showOwnerControls,
                                        onOpen = { selectedLink = link },
                                        onCopy = { copyLink(link) },
                                        onOpenTarget = {
                                            if (!openUrl(link.url)) {
                                                scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_no_browser)) }
                                            }
                                        },
                                        onShare = {
                                            shareText(context, shortLinkUrl(state.baseUrl, link.slug, link.domain))
                                        },
                                        onEdit = { onEdit(link.slug) },
                                        onAnalytics = { onAnalytics(link.slug) },
                                        onReassignOwner = { pendingReassignOwner = link },
                                        onDelete = { pendingDelete = link },
                                    )
                                }
                                if (!state.listComplete) {
                                    item(
                                        key = "load-more",
                                        contentType = "load-more",
                                        span = { GridItemSpan(maxLineSpan) },
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            when {
                                                state.loadingMore -> SinkLoadingIndicator(modifier = Modifier.size(32.dp))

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
                        } else {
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
                                    start = horizontalPadding,
                                    end = horizontalPadding,
                                    top = 4.dp,
                                    bottom = 100.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(state.links, key = { it.slug }, contentType = { "link" }) { link ->
                                    LinkCard(
                                        link = link,
                                        host = state.host,
                                        counters = link.id?.let { state.counters[it] },
                                        showOwnerControls = state.showOwnerControls,
                                        onOpen = { selectedLink = link },
                                        onCopy = { copyLink(link) },
                                        onOpenTarget = {
                                            if (!openUrl(link.url)) {
                                                scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.snackbar_no_browser)) }
                                            }
                                        },
                                        onShare = {
                                            shareText(context, shortLinkUrl(state.baseUrl, link.slug, link.domain))
                                        },
                                        onEdit = { onEdit(link.slug) },
                                        onAnalytics = { onAnalytics(link.slug) },
                                        onReassignOwner = { pendingReassignOwner = link },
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
                                                state.loadingMore -> SinkLoadingIndicator(modifier = Modifier.size(32.dp))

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
    }

    selectedLink?.let { link ->
        val shortUrl = shortLinkUrl(state.baseUrl, link.slug, link.domain)
        LinkDetailSheet(
            link = link,
            counters = link.id?.let { state.counters[it] },
            host = link.domain ?: state.host,
            shortUrl = shortUrl,
            showOwnerControls = state.showOwnerControls,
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
            onReassignOwner = {
                selectedLink = null
                pendingReassignOwner = link
            },
            onDelete = {
                selectedLink = null
                pendingDelete = link
            },
        )
    }

    pendingDelete?.let { link ->
        DeleteLinkDialog(
            slug = link.slug,
            onConfirm = { deleteAssets ->
                viewModel.delete(link, deleteAssets = deleteAssets)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    pendingReassignOwner?.let { link ->
        ReassignOwnerDialog(
            link = link,
            onConfirm = { email ->
                viewModel.reassignOwner(link, email)
                pendingReassignOwner = null
            },
            onDismiss = { pendingReassignOwner = null },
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
    highlighted: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()
    Box {
        FilterChip(
            selected = highlighted,
            onClick = {
                haptics.tap()
                expanded = true
            },
            label = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        haptics.tick()
                        expanded = false
                        onSelect(value)
                    },
                    leadingIcon = {
                        if (value == selectedOption) {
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
    host: String,
    counters: LinkCounters?,
    showOwnerControls: Boolean,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onOpenTarget: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onAnalytics: () -> Unit,
    onReassignOwner: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val commentTitle = remember(link.comment) { link.comment?.trim()?.takeIf { it.isNotEmpty() } }
    val shortDisplay = remember(host, link.slug, link.domain) {
        if (!link.domain.isNullOrBlank()) shortLinkDisplay(host, link.slug, link.domain) else link.slug
    }
    val primaryTitle = commentTitle ?: shortDisplay
    val subtitle = remember(commentTitle, shortDisplay, link.title, link.description) {
        if (commentTitle != null) {
            shortDisplay
        } else {
            link.title?.trim()?.takeIf { it.isNotEmpty() }
                ?: link.description?.trim()?.takeIf { it.isNotEmpty() }
        }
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
                LinkFavicon(url = link.url, size = 40.dp, customFavicon = link.favicon)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = primaryTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (link.unsafe == true) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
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
                    if (!subtitle.isNullOrEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (showOwnerControls && !link.ownerEmail.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = link.ownerEmail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.menu_copy_link),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onOpenTarget) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = stringResource(R.string.cd_open_target),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more_actions))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_share)) },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShare()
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
                        if (showOwnerControls) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.menu_reassign_owner)) },
                                leadingIcon = { Icon(Icons.Rounded.ManageAccounts, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onReassignOwner()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Delete,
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
                    imageVector = Icons.Rounded.CalendarMonth,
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
                        imageVector = Icons.Rounded.HourglassEmpty,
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
                            icon = Icons.Rounded.TouchApp,
                            value = counters.visits,
                            label = stringResource(R.string.stat_visits),
                        )
                        Spacer(Modifier.width(6.dp))
                        StatBadge(
                            icon = Icons.Rounded.People,
                            value = counters.visitors,
                            label = stringResource(R.string.stat_visitors),
                        )
                        Spacer(Modifier.width(6.dp))
                        StatBadge(
                            icon = Icons.Rounded.LocalFireDepartment,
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
                    text = shortLinkDisplay(host, item.slug, item.domain),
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
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.menu_copy_link),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onAnalytics) {
                Icon(
                    imageVector = Icons.Rounded.Analytics,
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
    val scope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()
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
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_clear_search))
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
                        onClick = {
                            haptics.tick()
                            matchMode = TagMatchMode.ALL
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) {
                        Text(stringResource(R.string.filter_tag_match_all))
                    }
                    SegmentedButton(
                        selected = matchMode == TagMatchMode.ANY,
                        onClick = {
                            haptics.tick()
                            matchMode = TagMatchMode.ANY
                        },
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
                onClick = {
                    haptics.confirm()
                    val appliedTags = selected
                    val appliedMode = matchMode
                    scope.launch {
                        try {
                            sheetState.hide()
                        } finally {
                            onApply(appliedTags, appliedMode)
                        }
                    }
                },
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
    showOwnerControls: Boolean,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onQrCode: () -> Unit,
    onEdit: () -> Unit,
    onAnalytics: () -> Unit,
    onReassignOwner: () -> Unit,
    onDelete: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun dismissAndRun(action: () -> Unit) {
        scope.launch {
            try {
                sheetState.hide()
            } finally {
                action()
            }
        }
    }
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
                LinkFavicon(url = link.url, size = 44.dp, customFavicon = link.favicon)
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
            if (showOwnerControls) {
                InfoRow(
                    stringResource(R.string.filter_owner),
                    link.ownerEmail?.takeIf { it.isNotBlank() } ?: stringResource(R.string.owner_unassigned),
                )
            }
            if (counters != null) {
                Surface(
                    onClick = { dismissAndRun(onAnalytics) },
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
                            icon = Icons.Rounded.TouchApp,
                            value = counters.visits,
                            label = stringResource(R.string.stat_visits),
                        )
                        StatBadge(
                            icon = Icons.Rounded.People,
                            value = counters.visitors,
                            label = stringResource(R.string.stat_visitors),
                        )
                        Spacer(Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Rounded.Analytics,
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
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_copy))
                }
                OutlinedButton(
                    onClick = onQrCode,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.qr_code_title))
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_share))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpen, modifier = Modifier.weight(1f)) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_open))
                }
                OutlinedButton(onClick = { dismissAndRun(onAnalytics) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_analytics))
                }
            }
            if (showOwnerControls) {
                OutlinedButton(onClick = { dismissAndRun(onReassignOwner) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.menu_reassign_owner))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { dismissAndRun(onEdit) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_edit))
                }
                TextButton(onClick = { dismissAndRun(onDelete) }, modifier = Modifier.weight(1f)) {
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

@Composable
private fun DeleteLinkDialog(
    slug: String,
    onConfirm: (deleteAssets: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var deleteAssets by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_delete_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.dialog_delete_message, slug))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            deleteAssets = !deleteAssets
                            haptics.toggle(deleteAssets)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = deleteAssets,
                        onCheckedChange = {
                            deleteAssets = it
                            haptics.toggle(it)
                        },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dialog_delete_assets_label),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                haptics.reject()
                onConfirm(deleteAssets)
            }) {
                Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun ReassignOwnerDialog(
    link: Link,
    onConfirm: (ownerEmail: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var email by remember(link.slug, link.ownerEmail) { mutableStateOf(link.ownerEmail.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_owner_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.field_owner_email),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    if (email.isNotBlank()) {
                        TextButton(onClick = { email = "" }) {
                            Text(stringResource(R.string.action_unassign))
                        }
                    }
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("user@example.com") },
                    supportingText = { Text(stringResource(R.string.field_owner_email_hint)) },
                    shape = MaterialTheme.shapes.medium,
                    colors = sinkTextFieldColors(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(email.trim().ifEmpty { null }) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
