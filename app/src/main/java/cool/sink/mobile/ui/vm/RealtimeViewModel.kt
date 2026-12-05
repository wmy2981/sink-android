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
        val selectedSlugs: List<String> = emptyList(),
        val selectedDomain: String? = null,
        val configuredDomains: List<String> = emptyList(),
        val paused: Boolean = false,
        val loading: Boolean = true,
        val refreshing: Boolean = false,
        val counters: LinkCounters = LinkCounters(),
        val views: List<ViewDataPoint> = emptyList(),
        val events: List<RealtimeLogEvent> = emptyList(),
        val locations: List<RealtimeLocation> = emptyList(),
        val lastUpdatedEpochSeconds: Long? = null,
        val countersError: UiText? = null,
        val chartError: UiText? = null,
        val eventsError: UiText? = null,
    ) {
        val hasAnyError: Boolean get() = countersError != null || chartError != null || eventsError != null
    }

    private val _state = MutableStateFlow(
        computeRealtimeRange(RealtimeWindow.LAST_1H).let { (start, end) ->
            UiState(startAt = start, endAt = end)
        },
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var refreshJob: Job? = null

    init {
        loadConfiguredDomains()
        refresh()
    }

    private fun loadConfiguredDomains() {
        viewModelScope.launch {
            runCatching { repository.configuredDomains() }
                .onSuccess { domains ->
                    if (domains.isNotEmpty()) {
                        _state.update { it.copy(configuredDomains = domains) }
                    }
                }
        }
    }

    fun selectWindow(window: RealtimeWindow) {
        val (start, end) = computeRealtimeRange(window)
        _state.update { it.copy(window = window, startAt = start, endAt = end) }
        refresh()
    }

    fun onSelectedSlugsChange(slugs: List<String>) {
        val normalized = slugs.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (normalized == _state.value.selectedSlugs) return
        _state.update { it.copy(selectedSlugs = normalized, events = emptyList()) }
        refresh()
    }

    fun onSelectedDomainChange(domain: String?) {
        val normalized = domain?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized == _state.value.selectedDomain) return
        _state.update { it.copy(selectedDomain = normalized, events = emptyList()) }
        refresh()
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
                    countersError = if (silent) it.countersError else null,
                    chartError = if (silent) it.chartError else null,
                    eventsError = if (silent) it.eventsError else null,
                )
            }
            val slugQuery = snapshot.selectedSlugs.takeIf { it.isNotEmpty() }?.joinToString(",")
            val domainQuery = snapshot.selectedDomain
            val tz = ZoneId.systemDefault().id
            val unit = chooseViewUnit(start, end)
            coroutineScope {
                val countersDef = async {
                    try {
                        Result.success(repository.statsCounters(slug = slugQuery, domain = domainQuery, startAt = start, endAt = end))
                    } catch (error: SinkException) {
                        Result.failure(error)
                    }
                }
                val viewsDef = async {
                    try {
                        Result.success(
                            repository.statsViews(
                                unit = unit,
                                clientTimezone = tz,
                                slug = slugQuery,
                                domain = domainQuery,
                                startAt = start,
                                endAt = end,
                            ),
                        )
                    } catch (error: SinkException) {
                        Result.failure(error)
                    }
                }
                val eventsDef = async {
                    try {
                        Result.success(
                            repository.realtimeEvents(
                                limit = 100,
                                slug = slugQuery,
                                domain = domainQuery,
                                startAt = start,
                                endAt = end,
                            ),
                        )
                    } catch (error: SinkException) {
                        Result.failure(error)
                    }
                }
                val locationsDef = async {
                    runCatching {
                        repository.realtimeLocations(
                            limit = 20,
                            slug = slugQuery,
                            domain = domainQuery,
                            startAt = start,
                            endAt = end,
                        )
                    }.getOrDefault(emptyList())
                }

                val countersRes = countersDef.await()
                val viewsRes = viewsDef.await()
                val eventsRes = eventsDef.await()
                val locations = locationsDef.await()

                val incomingEvents = eventsRes.getOrNull()
                val mergedEvents = if (incomingEvents != null) {
                    (incomingEvents + _state.value.events)
                        .filter { it.timestamp in start..end }
                        .distinctBy { it.id.ifBlank { "${it.slug}:${it.timestamp}:${it.city}" } }
                        .sortedByDescending { it.timestamp }
                        .take(100)
                } else {
                    _state.value.events
                }

                _state.update { current ->
                    val currentSlug = current.selectedSlugs.takeIf { it.isNotEmpty() }?.joinToString(",")
                    current.copy(
                        loading = false,
                        refreshing = false,
                        counters = countersRes.getOrElse { current.counters },
                        views = viewsRes.getOrElse { current.views },
                        events = when {
                            incomingEvents == null -> current.events
                            slugQuery != currentSlug -> incomingEvents
                            else -> mergedEvents
                        },
                        locations = locations,
                        lastUpdatedEpochSeconds = System.currentTimeMillis() / 1000,
                        countersError = (countersRes.exceptionOrNull() as? SinkException)?.text,
                        chartError = (viewsRes.exceptionOrNull() as? SinkException)?.text,
                        eventsError = (eventsRes.exceptionOrNull() as? SinkException)?.text,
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
