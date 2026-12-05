package cool.sink.mobile.ui.vm

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cool.sink.mobile.R
import cool.sink.mobile.data.HeatmapDataPoint
import cool.sink.mobile.data.Link
import cool.sink.mobile.data.LinkCounters
import cool.sink.mobile.data.MetricItem
import cool.sink.mobile.data.SinkApiFactory
import cool.sink.mobile.data.SinkException
import cool.sink.mobile.data.SinkRepository
import cool.sink.mobile.data.ViewDataPoint
import cool.sink.mobile.util.DateRangePreset
import cool.sink.mobile.util.UiText
import cool.sink.mobile.util.chooseViewUnit
import cool.sink.mobile.util.computeDateRange
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AnalyticsViewMode {
    TREND,
    HEATMAP,
}

enum class HeatmapMetric(val apiKey: String) {
    VISITS("visits"),
    VISITORS("visitors"),
}

enum class MetricDimension(val apiType: String, @StringRes val labelRes: Int) {
    COUNTRY("country", R.string.metric_country),
    REGION("region", R.string.metric_region),
    CITY("city", R.string.metric_city),
    REFERER("referer", R.string.metric_referer),
    SLUG("slug", R.string.metric_slug),
    DOMAIN("domain", R.string.metric_domain),
    LANGUAGE("language", R.string.metric_language),
    TIMEZONE("timezone", R.string.metric_timezone),
    DEVICE("device", R.string.metric_device),
    DEVICE_TYPE("deviceType", R.string.metric_device_type),
    OS("os", R.string.metric_os),
    BROWSER("browser", R.string.metric_browser),
    BROWSER_TYPE("browserType", R.string.metric_browser_type),
}

enum class MetricGroup(
    @StringRes val titleRes: Int,
    val dimensions: List<MetricDimension>,
) {
    LOCATION(R.string.metric_group_location, listOf(MetricDimension.COUNTRY, MetricDimension.REGION, MetricDimension.CITY)),
    TRAFFIC(R.string.metric_group_traffic, listOf(MetricDimension.REFERER, MetricDimension.SLUG, MetricDimension.DOMAIN)),
    LOCALE(R.string.metric_group_locale, listOf(MetricDimension.LANGUAGE, MetricDimension.TIMEZONE)),
    DEVICE(R.string.metric_group_device, listOf(MetricDimension.DEVICE, MetricDimension.DEVICE_TYPE)),
    BROWSER(R.string.metric_group_browser, listOf(MetricDimension.OS, MetricDimension.BROWSER, MetricDimension.BROWSER_TYPE)),
}

class AnalyticsViewModel(
    private val repository: SinkRepository,
    private val targetSlug: String?,
) : ViewModel() {

    data class UiState(
        val isLinkDetail: Boolean = false,
        val targetSlug: String? = null,
        val link: Link? = null,
        val baseUrl: String = "",
        val host: String = "",
        val preset: DateRangePreset? = DateRangePreset.LAST_7D,
        val startAt: Long = 0L,
        val endAt: Long = 0L,
        val selectedSlugs: List<String> = emptyList(),
        val selectedDomain: String? = null,
        val configuredDomains: List<String> = emptyList(),
        val viewMode: AnalyticsViewMode = AnalyticsViewMode.TREND,
        val heatmapMetric: HeatmapMetric = HeatmapMetric.VISITS,
        val loadingLink: Boolean = false,
        val loadingCounters: Boolean = true,
        val loadingChart: Boolean = true,
        val refreshing: Boolean = false,
        val counters: LinkCounters = LinkCounters(),
        val views: List<ViewDataPoint> = emptyList(),
        val heatmap: List<HeatmapDataPoint> = emptyList(),
        val selectedDimensions: Map<MetricGroup, MetricDimension> = mapOf(
            MetricGroup.LOCATION to MetricDimension.COUNTRY,
            MetricGroup.TRAFFIC to MetricDimension.REFERER,
            MetricGroup.LOCALE to MetricDimension.LANGUAGE,
            MetricGroup.DEVICE to MetricDimension.DEVICE,
            MetricGroup.BROWSER to MetricDimension.OS,
        ),
        val metricsCache: Map<MetricDimension, List<MetricItem>> = emptyMap(),
        val loadingMetrics: Set<MetricDimension> = emptySet(),
        val metricErrors: Map<MetricDimension, UiText> = emptyMap(),
        val linkError: UiText? = null,
        val countersError: UiText? = null,
        val chartError: UiText? = null,
    )

    private val _state = MutableStateFlow(
        computeDateRange(DateRangePreset.LAST_7D).let { (start, end) ->
            UiState(
                isLinkDetail = targetSlug != null,
                targetSlug = targetSlug,
                startAt = start,
                endAt = end,
                loadingLink = targetSlug != null,
            )
        },
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = repository.currentSettings()
            _state.update {
                it.copy(
                    baseUrl = settings.baseUrl,
                    host = SinkApiFactory.hostOf(settings.baseUrl),
                )
            }
        }
        if (targetSlug != null) {
            loadLinkAndStats(targetSlug)
        } else {
            loadConfiguredDomains()
            refreshAll()
        }
    }

    fun selectPreset(preset: DateRangePreset) {
        val (start, end) = computeDateRange(preset)
        _state.update {
            it.copy(
                preset = preset,
                startAt = start,
                endAt = end,
                metricsCache = emptyMap(),
                metricErrors = emptyMap(),
            )
        }
        refreshAll()
    }

    fun selectCustomRange(startAt: Long, endAt: Long) {
        _state.update {
            it.copy(
                preset = null,
                startAt = startAt,
                endAt = endAt,
                metricsCache = emptyMap(),
                metricErrors = emptyMap(),
            )
        }
        refreshAll()
    }

    fun onSelectedSlugsChange(slugs: List<String>) {
        if (_state.value.isLinkDetail) return
        val normalized = slugs.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (normalized == _state.value.selectedSlugs) return
        _state.update {
            it.copy(
                selectedSlugs = normalized,
                metricsCache = emptyMap(),
                metricErrors = emptyMap(),
            )
        }
        refreshAll()
    }

    fun onSelectedDomainChange(domain: String?) {
        if (_state.value.isLinkDetail) return
        val normalized = domain?.trim()?.takeIf { it.isNotEmpty() }
        if (normalized == _state.value.selectedDomain) return
        _state.update {
            it.copy(
                selectedDomain = normalized,
                metricsCache = emptyMap(),
                metricErrors = emptyMap(),
            )
        }
        refreshAll()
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

    fun selectViewMode(mode: AnalyticsViewMode) {
        if (_state.value.viewMode == mode) return
        _state.update { it.copy(viewMode = mode) }
        loadChartOnly()
    }

    fun selectHeatmapMetric(metric: HeatmapMetric) {
        _state.update { it.copy(heatmapMetric = metric) }
    }

    fun selectDimension(group: MetricGroup, dimension: MetricDimension) {
        _state.update {
            it.copy(selectedDimensions = it.selectedDimensions + (group to dimension))
        }
        if (!_state.value.metricsCache.containsKey(dimension)) {
            loadSingleMetric(dimension)
        }
    }

    fun retryMetric(dimension: MetricDimension) {
        loadSingleMetric(dimension)
    }

    fun refresh(fromPull: Boolean = false) {
        val slug = _state.value.targetSlug
        if (slug != null && _state.value.link == null) {
            loadLinkAndStats(slug)
        } else {
            _state.update { it.copy(metricsCache = emptyMap(), metricErrors = emptyMap()) }
            refreshAll(fromPull = fromPull)
        }
    }

    private fun loadLinkAndStats(slug: String) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loadingLink = true, linkError = null) }
            try {
                val link = repository.link(slug)
                _state.update { it.copy(loadingLink = false, link = link) }
                refreshAll()
            } catch (error: SinkException) {
                _state.update {
                    it.copy(
                        loadingLink = false,
                        loadingCounters = false,
                        loadingChart = false,
                        linkError = error.text,
                    )
                }
            }
        }
    }

    private fun refreshAll(fromPull: Boolean = false) {
        val snapshot = _state.value
        if (snapshot.isLinkDetail && snapshot.link == null) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val activeDims = snapshot.selectedDimensions.values.distinct()
            _state.update {
                it.copy(
                    refreshing = fromPull,
                    loadingCounters = !fromPull,
                    loadingChart = !fromPull,
                    countersError = null,
                    chartError = null,
                    loadingMetrics = activeDims.toSet(),
                    metricErrors = emptyMap(),
                )
            }
            val linkId = snapshot.link?.id
            val slugQuery = if (snapshot.isLinkDetail) null else snapshot.selectedSlugs.takeIf { it.isNotEmpty() }?.joinToString(",")
            val domainQuery = if (snapshot.isLinkDetail) null else snapshot.selectedDomain
            val tz = ZoneId.systemDefault().id

            coroutineScope {
                val countersDeferred = async {
                    try {
                        val c = repository.statsCounters(
                            id = linkId,
                            slug = slugQuery,
                            domain = domainQuery,
                            startAt = snapshot.startAt,
                            endAt = snapshot.endAt,
                        )
                        _state.update { it.copy(loadingCounters = false, counters = c, countersError = null) }
                    } catch (error: SinkException) {
                        _state.update { it.copy(loadingCounters = false, countersError = error.text) }
                    }
                }

                val chartDeferred = async {
                    loadChartSuspend(snapshot, linkId, slugQuery, domainQuery, tz)
                }

                val metricsDeferred = activeDims.map { dim ->
                    async { loadSingleMetricSuspend(dim, snapshot, linkId, slugQuery, domainQuery) }
                }

                countersDeferred.await()
                chartDeferred.await()
                metricsDeferred.awaitAll()
            }
            _state.update { it.copy(refreshing = false) }
        }
    }

    private fun loadChartOnly() {
        val snapshot = _state.value
        if (snapshot.isLinkDetail && snapshot.link == null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingChart = true, chartError = null) }
            val linkId = snapshot.link?.id
            val slugQuery = if (snapshot.isLinkDetail) null else snapshot.selectedSlugs.takeIf { it.isNotEmpty() }?.joinToString(",")
            val domainQuery = if (snapshot.isLinkDetail) null else snapshot.selectedDomain
            loadChartSuspend(snapshot, linkId, slugQuery, domainQuery, ZoneId.systemDefault().id)
        }
    }

    private suspend fun loadChartSuspend(
        snapshot: UiState,
        linkId: String?,
        slugQuery: String?,
        domainQuery: String?,
        tz: String,
    ) {
        try {
            if (snapshot.viewMode == AnalyticsViewMode.TREND) {
                val unit = chooseViewUnit(snapshot.startAt, snapshot.endAt)
                val points = repository.statsViews(
                    unit = unit,
                    clientTimezone = tz,
                    id = linkId,
                    slug = slugQuery,
                    domain = domainQuery,
                    startAt = snapshot.startAt,
                    endAt = snapshot.endAt,
                )
                _state.update { it.copy(loadingChart = false, views = points, chartError = null) }
            } else {
                val cells = repository.statsHeatmap(
                    clientTimezone = tz,
                    id = linkId,
                    slug = slugQuery,
                    domain = domainQuery,
                    startAt = snapshot.startAt,
                    endAt = snapshot.endAt,
                )
                _state.update { it.copy(loadingChart = false, heatmap = cells, chartError = null) }
            }
        } catch (error: SinkException) {
            _state.update { it.copy(loadingChart = false, chartError = error.text) }
        }
    }

    private fun loadSingleMetric(dimension: MetricDimension) {
        val snapshot = _state.value
        if (snapshot.isLinkDetail && snapshot.link == null) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loadingMetrics = it.loadingMetrics + dimension,
                    metricErrors = it.metricErrors - dimension,
                )
            }
            val linkId = snapshot.link?.id
            val slugQuery = if (snapshot.isLinkDetail) null else snapshot.selectedSlugs.takeIf { it.isNotEmpty() }?.joinToString(",")
            val domainQuery = if (snapshot.isLinkDetail) null else snapshot.selectedDomain
            loadSingleMetricSuspend(dimension, snapshot, linkId, slugQuery, domainQuery)
        }
    }

    private suspend fun loadSingleMetricSuspend(
        dimension: MetricDimension,
        snapshot: UiState,
        linkId: String?,
        slugQuery: String?,
        domainQuery: String?,
    ) {
        try {
            val items = repository.statsMetrics(
                type = dimension.apiType,
                limit = 50,
                id = linkId,
                slug = slugQuery,
                domain = domainQuery,
                startAt = snapshot.startAt,
                endAt = snapshot.endAt,
            )
            _state.update {
                it.copy(
                    loadingMetrics = it.loadingMetrics - dimension,
                    metricsCache = it.metricsCache + (dimension to items),
                    metricErrors = it.metricErrors - dimension,
                )
            }
        } catch (error: SinkException) {
            _state.update {
                it.copy(
                    loadingMetrics = it.loadingMetrics - dimension,
                    metricErrors = it.metricErrors + (dimension to error.text),
                )
            }
        }
    }

    companion object {
        fun factory(repository: SinkRepository, slug: String? = null): ViewModelProvider.Factory = viewModelFactory {
            initializer { AnalyticsViewModel(repository, slug) }
        }
    }
}
