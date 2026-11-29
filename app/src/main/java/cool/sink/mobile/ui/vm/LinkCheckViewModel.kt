package cool.sink.mobile.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cool.sink.mobile.R
import cool.sink.mobile.data.LinkCheckResult
import cool.sink.mobile.data.SinkException
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.util.UiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface LinkCheckTab {
    data object Abnormal : LinkCheckTab
    data class Status(val code: Int) : LinkCheckTab
    data object All : LinkCheckTab
}

data class StatusTabItem(
    val code: Int,
    val count: Int,
)

fun abnormalStatusCounts(results: List<LinkCheckResult>): List<StatusTabItem> =
    results.asSequence()
        .filter { !it.ok }
        .groupingBy { it.status }
        .eachCount()
        .entries
        .sortedBy { it.key }
        .map { (code, count) -> StatusTabItem(code = code, count = count) }

fun filterCheckResults(results: List<LinkCheckResult>, tab: LinkCheckTab): List<LinkCheckResult> = when (tab) {
    LinkCheckTab.Abnormal -> results.filter { !it.ok }
    is LinkCheckTab.Status -> results.filter { !it.ok && it.status == tab.code }
    LinkCheckTab.All -> results
}

class LinkCheckViewModel(private val repository: SinkRepository) : ViewModel() {

    data class UiState(
        val loadingCount: Boolean = true,
        val countLoadFailed: Boolean = false,
        val totalCount: Int? = null,
        val batchSize: Int = 6,
        val timeoutSeconds: Int = 6,
        val checking: Boolean = false,
        val stopRequested: Boolean = false,
        val wasStopped: Boolean = false,
        val completed: Boolean = false,
        val results: List<LinkCheckResult> = emptyList(),
        val selectedTab: LinkCheckTab = LinkCheckTab.Abnormal,
        val abnormalCount: Int = 0,
        val okCount: Int = 0,
        val statusGroups: List<StatusTabItem> = emptyList(),
        val filteredResults: List<LinkCheckResult> = emptyList(),
        val error: UiText? = null,
    ) {
        val canStart: Boolean get() = !checking && !loadingCount && (totalCount == null || totalCount > 0)

        fun withDerived(
            newResults: List<LinkCheckResult> = results,
            newTab: LinkCheckTab = selectedTab,
        ): UiState {
            val abnormal = newResults.count { !it.ok }
            return copy(
                results = newResults,
                selectedTab = newTab,
                abnormalCount = abnormal,
                okCount = newResults.size - abnormal,
                statusGroups = abnormalStatusCounts(newResults),
                filteredResults = filterCheckResults(newResults, newTab),
            )
        }
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _messages = Channel<UiText>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var checkJob: Job? = null

    init {
        loadTotalCount()
    }

    fun loadTotalCount() {
        viewModelScope.launch {
            _state.update { it.copy(loadingCount = true, countLoadFailed = false, error = null) }
            try {
                val count = repository.countLinks(status = "all")
                _state.update { it.copy(loadingCount = false, countLoadFailed = false, totalCount = count) }
            } catch (error: SinkException) {
                _state.update { it.copy(loadingCount = false, countLoadFailed = true, totalCount = null, error = error.text) }
            }
        }
    }

    fun setBatchSize(value: Int) {
        if (_state.value.checking) return
        _state.update { it.copy(batchSize = value.coerceIn(1, 10)) }
    }

    fun setTimeoutSeconds(value: Int) {
        if (_state.value.checking) return
        _state.update { it.copy(timeoutSeconds = value.coerceIn(1, 30)) }
    }

    fun selectTab(tab: LinkCheckTab) {
        _state.update { it.withDerived(newTab = tab) }
    }

    fun startCheck() {
        if (_state.value.checking) return
        checkJob?.cancel()
        checkJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    checking = true,
                    stopRequested = false,
                    wasStopped = false,
                    completed = false,
                    error = null,
                ).withDerived(newResults = emptyList(), newTab = LinkCheckTab.Abnormal)
            }
            try {
                val total = runCatching { repository.countLinks(status = "all") }.getOrNull()
                if (total != null) {
                    _state.update { it.copy(totalCount = total, loadingCount = false, countLoadFailed = false) }
                    if (total == 0) {
                        _state.update { it.copy(checking = false, completed = true) }
                        return@launch
                    }
                } else {
                    _state.update { it.copy(loadingCount = false) }
                }

                val seenSlugs = LinkedHashSet<String>()
                var cursor: String? = null
                while (!_state.value.stopRequested) {
                    val snapshot = _state.value
                    val response = repository.checkLinks(
                        cursor = cursor,
                        limit = snapshot.batchSize,
                        timeout = snapshot.timeoutSeconds,
                    )
                    val newItems = response.results.filter { seenSlugs.add(it.slug) }
                    _state.update { current ->
                        current.withDerived(newResults = current.results + newItems)
                    }
                    if (response.listComplete) {
                        _state.update { current ->
                            current.copy(
                                checking = false,
                                completed = true,
                                totalCount = current.results.size,
                            )
                        }
                        return@launch
                    }
                    val nextCursor = response.cursor
                    if (nextCursor.isNullOrBlank()) {
                        _state.update {
                            it.copy(
                                checking = false,
                                error = UiText(R.string.check_error_missing_cursor),
                            )
                        }
                        return@launch
                    }
                    cursor = nextCursor
                }

                _state.update {
                    it.copy(
                        checking = false,
                        stopRequested = false,
                        wasStopped = true,
                    )
                }
            } catch (error: SinkException) {
                _state.update {
                    it.copy(
                        checking = false,
                        stopRequested = false,
                        error = error.text,
                    )
                }
            }
        }
    }

    fun stopCheck() {
        if (_state.value.checking) {
            _state.update { it.copy(stopRequested = true) }
        }
    }

    fun clearResults() {
        if (_state.value.checking) return
        _state.update {
            it.copy(
                wasStopped = false,
                completed = false,
                error = null,
            ).withDerived(newResults = emptyList(), newTab = LinkCheckTab.Abnormal)
        }
    }

    fun deleteLink(slug: String) {
        viewModelScope.launch {
            try {
                repository.deleteLink(slug)
                _state.update { current ->
                    val updated = current.results.filterNot { it.slug == slug }
                    val nextTab = when (val tab = current.selectedTab) {
                        is LinkCheckTab.Status -> if (updated.any { !it.ok && it.status == tab.code }) tab else LinkCheckTab.Abnormal
                        else -> tab
                    }
                    current.copy(
                        totalCount = current.totalCount?.let { count -> (count - 1).coerceAtLeast(0) },
                    ).withDerived(newResults = updated, newTab = nextTab)
                }
                _messages.send(UiText(R.string.snackbar_deleted, listOf(slug)))
            } catch (error: SinkException) {
                _messages.send(error.text)
            }
        }
    }

    companion object {
        fun factory(repository: SinkRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { LinkCheckViewModel(repository) }
        }
    }
}
