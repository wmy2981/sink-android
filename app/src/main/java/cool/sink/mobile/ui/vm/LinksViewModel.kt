package cool.sink.mobile.ui.vm

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cool.sink.mobile.R
import cool.sink.mobile.data.Link
import cool.sink.mobile.data.LinkCounters
import cool.sink.mobile.data.MultiTagPageState
import cool.sink.mobile.data.SearchItem
import cool.sink.mobile.data.SinkApiFactory
import cool.sink.mobile.data.SinkException
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.data.TagCount
import cool.sink.mobile.data.TagMatchMode
import cool.sink.mobile.util.UiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SortOption(val apiValue: String, @StringRes val labelRes: Int) {
    NEWEST("newest", R.string.sort_newest),
    OLDEST("oldest", R.string.sort_oldest),
    AZ("az", R.string.sort_az),
    ZA("za", R.string.sort_za),
}

enum class StatusFilter(val apiValue: String, @StringRes val labelRes: Int) {
    ACTIVE("active", R.string.status_active),
    EXPIRED("expired", R.string.status_expired),
    ALL("all", R.string.status_all),
}

class LinksViewModel(private val repository: SinkRepository) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val loadingMore: Boolean = false,
        val searching: Boolean = false,
        val links: List<Link> = emptyList(),
        val searchResults: List<SearchItem>? = null,
        val query: String = "",
        val sort: SortOption = SortOption.NEWEST,
        val status: StatusFilter = StatusFilter.ACTIVE,
        val selectedTags: Set<String> = emptySet(),
        val tagMatchMode: TagMatchMode = TagMatchMode.ALL,
        val tags: List<TagCount> = emptyList(),
        val counters: Map<String, LinkCounters> = emptyMap(),
        val listComplete: Boolean = true,
        val loadMoreFailed: Boolean = false,
        val manualLoadMoreRequired: Boolean = false,
        val cursor: String? = null,
        val multiTagState: MultiTagPageState? = null,
        val totalCount: Int? = null,
        val error: UiText? = null,
        val baseUrl: String = "",
        val host: String = "",
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var searchJob: Job? = null
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null
    private var countersJob: Job? = null
    private var tagsJob: Job? = null
    private var countJob: Job? = null
    private var currentPageSize: Int = 20

    init {
        viewModelScope.launch {
            val settings = repository.currentSettings()
            currentPageSize = settings.linksPageSize
            _state.update {
                it.copy(
                    baseUrl = settings.baseUrl,
                    host = SinkApiFactory.hostOf(settings.baseUrl),
                )
            }
            refresh()
        }
        viewModelScope.launch {
            repository.settings
                .map { it.linksPageSize }
                .distinctUntilChanged()
                .collect { pageSize ->
                    currentPageSize = pageSize
                }
        }
    }

    fun refresh(showIndicator: Boolean = true, fromPull: Boolean = false) {
        val snapshot = _state.value
        if (snapshot.query.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch { runSearch(snapshot.query) }
            return
        }
        refreshJob?.cancel()
        loadMoreJob?.cancel()
        countersJob?.cancel()
        countJob?.cancel()
        refreshJob = viewModelScope.launch {
            val pageSize = currentPageSize
            _state.update {
                it.copy(
                    loading = showIndicator && it.links.isEmpty(),
                    refreshing = fromPull,
                    loadingMore = false,
                    error = null,
                    loadMoreFailed = false,
                    manualLoadMoreRequired = false,
                )
            }
            try {
                if (snapshot.selectedTags.size <= 1) {
                    val singleTag = snapshot.selectedTags.firstOrNull()
                    val page = repository.listLinks(
                        sort = snapshot.sort.apiValue,
                        status = snapshot.status.apiValue,
                        tag = singleTag,
                        limit = pageSize,
                    )
                    val isComplete = page.listComplete || page.cursor.isNullOrBlank()
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            loadingMore = false,
                            links = page.links,
                            cursor = if (isComplete) null else page.cursor,
                            multiTagState = null,
                            listComplete = isComplete,
                            loadMoreFailed = false,
                            manualLoadMoreRequired = false,
                            searchResults = null,
                        )
                    }
                    loadCounters(page.links, replaceJob = true)
                    loadTags()
                    loadTotalCount(snapshot.status.apiValue, singleTag)
                } else {
                    val page = repository.listLinksByTagsPage(
                        tags = snapshot.selectedTags,
                        matchMode = snapshot.tagMatchMode,
                        sort = snapshot.sort.apiValue,
                        status = snapshot.status.apiValue,
                        pageSize = pageSize,
                        pageState = null,
                        tagCounts = snapshot.tags,
                    )
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            loadingMore = false,
                            links = page.links,
                            cursor = null,
                            multiTagState = page.nextState,
                            listComplete = page.listComplete,
                            loadMoreFailed = false,
                            manualLoadMoreRequired = !page.listComplete && page.links.isEmpty(),
                            searchResults = null,
                            totalCount = if (page.listComplete) page.links.size else null,
                        )
                    }
                    loadCounters(page.links, replaceJob = true)
                    loadTags()
                }
            } catch (error: SinkException) {
                _state.update {
                    it.copy(loading = false, refreshing = false, error = error.text)
                }
                if (_state.value.links.isNotEmpty() || _state.value.searchResults != null) {
                    _messages.send(error.text)
                }
            }
        }
    }

    fun loadMore() {
        val snapshot = _state.value
        if (snapshot.loadingMore || snapshot.listComplete || snapshot.query.isNotBlank()) return
        val isMultiTag = snapshot.selectedTags.size > 1
        if (!isMultiTag && snapshot.cursor == null) return
        if (isMultiTag && snapshot.multiTagState == null) return

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            val pageSize = currentPageSize
            _state.update {
                it.copy(
                    loadingMore = true,
                    loadMoreFailed = false,
                    manualLoadMoreRequired = false,
                )
            }
            try {
                if (!isMultiTag) {
                    val cursor = snapshot.cursor ?: return@launch
                    val page = repository.listLinks(
                        cursor = cursor,
                        sort = snapshot.sort.apiValue,
                        status = snapshot.status.apiValue,
                        tag = snapshot.selectedTags.firstOrNull(),
                        limit = pageSize,
                    )
                    val existingSlugs = snapshot.links.mapTo(HashSet()) { it.slug }
                    val added = page.links.filter { existingSlugs.add(it.slug) }
                    val nextCursor = page.cursor
                    val isComplete = page.listComplete || nextCursor.isNullOrBlank() || nextCursor == cursor
                    _state.update {
                        it.copy(
                            loadingMore = false,
                            links = it.links + added,
                            cursor = if (isComplete) null else nextCursor,
                            listComplete = isComplete,
                            manualLoadMoreRequired = !isComplete && added.isEmpty(),
                        )
                    }
                    if (added.isNotEmpty()) loadCounters(added, replaceJob = false)
                } else {
                    val page = repository.listLinksByTagsPage(
                        tags = snapshot.selectedTags,
                        matchMode = snapshot.tagMatchMode,
                        sort = snapshot.sort.apiValue,
                        status = snapshot.status.apiValue,
                        pageSize = pageSize,
                        pageState = snapshot.multiTagState,
                        tagCounts = snapshot.tags,
                    )
                    val existingSlugs = snapshot.links.mapTo(HashSet()) { it.slug }
                    val added = page.links.filter { existingSlugs.add(it.slug) }
                    _state.update {
                        val updatedLinks = it.links + added
                        it.copy(
                            loadingMore = false,
                            links = updatedLinks,
                            multiTagState = page.nextState,
                            listComplete = page.listComplete,
                            manualLoadMoreRequired = !page.listComplete && added.isEmpty(),
                            totalCount = if (page.listComplete) updatedLinks.size else null,
                        )
                    }
                    if (added.isNotEmpty()) loadCounters(added, replaceJob = false)
                }
            } catch (error: SinkException) {
                _state.update { it.copy(loadingMore = false, loadMoreFailed = true) }
                _messages.send(error.text)
            }
        }
    }

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value, error = null) }
        searchJob?.cancel()
        if (value.isBlank()) {
            _state.update { it.copy(searchResults = null, searching = false) }
            refresh(showIndicator = false)
            return
        }
        refreshJob?.cancel()
        loadMoreJob?.cancel()
        _state.update { it.copy(loading = false, refreshing = false, loadingMore = false) }
        searchJob = viewModelScope.launch {
            delay(350)
            runSearch(value)
        }
    }

    fun onSortChange(sort: SortOption) {
        _state.update { it.copy(sort = sort) }
        refresh()
    }

    fun onStatusChange(status: StatusFilter) {
        _state.update { it.copy(status = status) }
        refresh()
    }

    fun onTagsFilterChange(tags: Set<String>, matchMode: TagMatchMode) {
        _state.update { it.copy(selectedTags = tags, tagMatchMode = matchMode) }
        refresh()
    }

    fun removeSelectedTag(tag: String) {
        _state.update { it.copy(selectedTags = it.selectedTags - tag) }
        refresh()
    }

    fun clearSelectedTags() {
        _state.update { it.copy(selectedTags = emptySet()) }
        refresh()
    }

    fun delete(link: Link) {
        viewModelScope.launch {
            try {
                repository.deleteLink(link.slug)
                _state.update { state ->
                    state.copy(
                        links = state.links.filterNot { it.slug == link.slug },
                        searchResults = state.searchResults?.filterNot { it.slug == link.slug },
                        counters = link.id?.let { id -> state.counters - id } ?: state.counters,
                        totalCount = state.totalCount?.let { count -> (count - 1).coerceAtLeast(0) },
                    )
                }
                _messages.send(UiText(R.string.snackbar_deleted, listOf(link.slug)))
                loadTags()
                if (_state.value.selectedTags.size <= 1) {
                    loadTotalCount(_state.value.status.apiValue, _state.value.selectedTags.firstOrNull())
                }
            } catch (error: SinkException) {
                _messages.send(error.text)
            }
        }
    }

    private suspend fun runSearch(query: String) {
        _state.update { it.copy(searching = true, error = null) }
        try {
            val results = repository.searchLinks(query)
            if (_state.value.query.trim() == query.trim()) {
                _state.update { it.copy(searching = false, searchResults = results, error = null) }
            }
        } catch (error: SinkException) {
            _state.update { it.copy(searching = false, error = error.text) }
            if (_state.value.links.isNotEmpty() || _state.value.searchResults != null) {
                _messages.send(error.text)
            }
        }
    }

    private fun loadCounters(links: List<Link>, replaceJob: Boolean) {
        val ids = links.mapNotNull { it.id }.distinct()
        if (ids.isEmpty()) return
        val job = viewModelScope.launch {
            for (chunk in ids.chunked(30)) {
                runCatching { repository.linkCounters(chunk) }
                    .onSuccess { list ->
                        val fetched = list.associateBy { it.id }
                        val values = chunk.associateWith { id -> fetched[id] ?: LinkCounters(id = id) }
                        _state.update { state -> state.copy(counters = state.counters + values) }
                    }
            }
        }
        if (replaceJob) {
            countersJob?.cancel()
            countersJob = job
        }
    }

    private fun loadTags() {
        tagsJob?.cancel()
        tagsJob = viewModelScope.launch {
            runCatching { repository.tags() }
                .onSuccess { tags -> _state.update { it.copy(tags = tags) } }
        }
    }

    private fun loadTotalCount(status: String, tag: String?) {
        countJob?.cancel()
        countJob = viewModelScope.launch {
            runCatching { repository.countLinks(status = status, tag = tag) }
                .onSuccess { count ->
                    val current = _state.value
                    if (current.status.apiValue == status &&
                        current.selectedTags.size <= 1 &&
                        current.selectedTags.firstOrNull() == tag
                    ) {
                        _state.update { it.copy(totalCount = count) }
                    }
                }
        }
    }

    companion object {
        fun factory(repository: SinkRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { LinksViewModel(repository) }
        }
    }
}
