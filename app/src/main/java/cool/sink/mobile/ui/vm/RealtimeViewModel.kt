package cool.sink.mobile.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cool.sink.mobile.data.LinkCounters
import cool.sink.mobile.data.RealtimeLocation
import cool.sink.mobile.data.RealtimeLogEvent
import cool.sink.mobile.data.SinkException
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.data.ViewDataPoint
import cool.sink.mobile.util.RealtimeWindow
import cool.sink.mobile.util.UiText
import cool.sink.mobile.util.chooseViewUnit
import cool.sink.mobile.util.computeRealtimeRange
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RealtimeViewModel(private val repository: SinkRepository) : ViewModel() {

    data class UiState(
        val window: RealtimeWindow = RealtimeWindow.LAST_1H,
        val startAt: Long = 0L,
        val endAt: Long = 0L,
        val slugFilter: String = "",
        val paused: Boolean = false,
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val counters: LinkCounters = LinkCounters(),
        val views: List<ViewDataPoint> = emptyList(),
        val events: List<RealtimeLogEvent> = emptyList(),
        val locations: List<RealtimeLocation> = emptyList(),
        val lastUpdatedEpochSeconds: Long? = null,
        val error: UiText? = null,
    )

    private val _state = MutableStateFlow(
        computeRealtimeRange(RealtimeWindow.LAST_1H).let { (start, end) ->
            UiState(startAt = start, endAt = end)
        },
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var refreshJob: Job? = null
    private var filterDebounceJob: Job? = null

    init {
        refresh()
    }

    fun selectWindow(window: RealtimeWindow) {
        val (start, end) = computeRealtimeRange(window)
        _state.update { it.copy(window = window, startAt = start, endAt = end) }
        refresh()
    }

    fun onSlugFilterChange(value: String) {
        _state.update { it.copy(slugFilter = value) }
        filterDebounceJob?.cancel()
        filterDebounceJob = viewModelScope.launch {
            delay(450)
            refresh()
        }
    }

    fun togglePaused() {
        val nextPaused = !_state.value.paused
        _state.update { it.copy(paused = nextPaused) }
        if (!nextPaused) refresh(silent = true)
    }

    fun refresh(fromPull: Boolean = false, silent: Boolean = false) {
        val snapshot = _state.value
        val (start, end) = computeRealtimeRange(snapshot.window)
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    startAt = start,
                    endAt = end,
                    loading = !fromPull && !silent && it.events.isEmpty() && it.views.isEmpty(),
                    refreshing = fromPull,
                    error = if (silent) it.error else null,
                )
            }
            val slugQuery = snapshot.slugFilter.trim().ifEmpty { null }
            val tz = ZoneId.systemDefault().id
            val unit = chooseViewUnit(start, end)
            try {
                coroutineScope {
                    val countersDef = async {
                        repository.statsCounters(slug = slugQuery, startAt = start, endAt = end)
                    }
                    val viewsDef = async {
                        repository.statsViews(
                            unit = unit,
                            clientTimezone = tz,
                            slug = slugQuery,
                            startAt = start,
                            endAt = end,
                        )
                    }
                    val eventsDef = async {
                        repository.realtimeEvents(
                            limit = 100,
                            slug = slugQuery,
                            startAt = start,
                            endAt = end,
                        )
                    }
                    val locationsDef = async {
                        runCatching {
                            repository.realtimeLocations(
                                limit = 20,
                                slug = slugQuery,
                                startAt = start,
                                endAt = end,
                            )
                        }.getOrDefault(emptyList())
                    }

                    val counters = countersDef.await()
                    val views = viewsDef.await()
                    val incomingEvents = eventsDef.await()
                    val locations = locationsDef.await()

                    val mergedEvents = (incomingEvents + _state.value.events)
                        .filter { it.timestamp in start..end }
                        .distinctBy { it.id.ifBlank { "${it.slug}:${it.timestamp}:${it.city}" } }
                        .sortedByDescending { it.timestamp }
                        .take(100)

                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            counters = counters,
                            views = views,
                            events = if (slugQuery != it.slugFilter.trim().ifEmpty { null }) incomingEvents else mergedEvents,
                            locations = locations,
                            lastUpdatedEpochSeconds = System.currentTimeMillis() / 1000,
                            error = null,
                        )
                    }
                }
            } catch (error: SinkException) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = error.text,
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repository: SinkRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { RealtimeViewModel(repository) }
        }
    }
}
