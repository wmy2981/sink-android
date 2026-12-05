package cool.sink.mobile.data

import cool.sink.mobile.R
import cool.sink.mobile.util.UiText
import cool.sink.mobile.util.parseConfiguredDomains
import cool.sink.mobile.util.parseSlugDefaultLength
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

class SinkException(val text: UiText, val code: Int? = null) : Exception()

/** Single entry point for every Sink API call used by the app. */
class SinkRepository(
    private val settingsStore: SettingsStore,
    private val apiFactory: SinkApiFactory,
) {
    val settings: Flow<Settings> = settingsStore.settings

    suspend fun currentSettings(): Settings = settingsStore.current()

    suspend fun verify(baseUrl: String, token: String): VerifyResponse = wrap {
        apiFactory.create(baseUrl, token).verify()
    }

    suspend fun verifyCurrent(): VerifyResponse = wrap {
        val current = settingsStore.current()
        if (!current.isConnected) throw SinkException(UiText(R.string.error_not_connected))
        val info = apiFactory.create(current.baseUrl, current.token).verify()
        saveConnection(current.baseUrl, current.token, info)
        info
    }

    suspend fun saveConnection(baseUrl: String, token: String, verify: VerifyResponse) {
        settingsStore.saveConnection(
            baseUrl = baseUrl,
            token = token,
            email = verify.userEmail,
            authMethod = verify.authMethod,
            accessEnabled = verify.accessEnabled,
            isAdmin = verify.isAdmin,
            defaultDisableOg = verify.disableOg,
            defaultRedirectWithQuery = verify.redirectWithQuery,
        )
    }

    suspend fun listLinks(
        cursor: String? = null,
        sort: String = "newest",
        status: String = "active",
        tag: String? = null,
        domain: String? = null,
        owner: String? = null,
        limit: Int = 30,
    ): LinkList = wrap {
        api().listLinks(
            limit = limit,
            cursor = cursor,
            sort = sort,
            tag = tag,
            domain = domain,
            owner = owner,
            status = status,
        )
    }

    /**
     * Sink's `/api/link/list` accepts a single `tag` parameter. For multi-tag queries, fetch
     * strictly bounded pages incrementally via [MultiTagPageState] instead of pulling every
     * matching link up front.
     */
    suspend fun listLinksByTagsPage(
        tags: Set<String>,
        matchMode: TagMatchMode,
        sort: String = "newest",
        status: String = "active",
        domain: String? = null,
        owner: String? = null,
        pageSize: Int = 20,
        pageState: MultiTagPageState? = null,
        tagCounts: List<TagCount> = emptyList(),
    ): MultiTagPageResult {
        if (tags.isEmpty()) {
            return MultiTagPageResult(
                links = emptyList(),
                nextState = MultiTagPageState.AllTags(pivotTag = "", complete = true),
                listComplete = true,
            )
        }
        return when (matchMode) {
            TagMatchMode.ALL -> listAllTagsPage(
                tags = tags,
                sort = sort,
                status = status,
                domain = domain,
                owner = owner,
                pageSize = pageSize,
                initialState = pageState as? MultiTagPageState.AllTags,
                tagCounts = tagCounts,
            )
            TagMatchMode.ANY -> listAnyTagsPage(
                tags = tags,
                sort = sort,
                status = status,
                domain = domain,
                owner = owner,
                pageSize = pageSize,
                initialState = pageState as? MultiTagPageState.AnyTags,
            )
        }
    }

    private suspend fun listAllTagsPage(
        tags: Set<String>,
        sort: String,
        status: String,
        domain: String?,
        owner: String?,
        pageSize: Int,
        initialState: MultiTagPageState.AllTags?,
        tagCounts: List<TagCount>,
    ): MultiTagPageResult {
        val state = initialState ?: run {
            val countMap = tagCounts.associate { it.name to it.count }
            val pivot = tags.minByOrNull { countMap[it] ?: Int.MAX_VALUE } ?: tags.first()
            MultiTagPageState.AllTags(pivotTag = pivot)
        }
        if (state.complete) {
            return MultiTagPageResult(emptyList(), state, true)
        }
        val normalizedTags = tags.map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotEmpty() }.toSet()
        val fetchLimit = (pageSize * 2).coerceIn(40, 100)
        val collected = mutableListOf<Link>()
        val seen = state.seenSlugs.toMutableSet()
        var cursor = state.cursor
        var complete = false
        var requests = 0

        while (collected.size < pageSize && !complete && requests < 3) {
            currentCoroutineContext().ensureActive()
            val page = wrap {
                api().listLinks(
                    limit = fetchLimit,
                    cursor = cursor,
                    sort = sort,
                    tag = state.pivotTag,
                    domain = domain,
                    owner = owner,
                    status = status,
                )
            }
            requests++
            for (link in page.links) {
                if (link.matchesAllNormalizedTags(normalizedTags) && seen.add(link.slug)) {
                    collected.add(link)
                }
            }
            val nextCursor = page.cursor
            if (page.listComplete || nextCursor.isNullOrBlank() || nextCursor == cursor) {
                complete = true
                cursor = null
            } else {
                cursor = nextCursor
            }
        }

        val nextState = state.copy(cursor = cursor, complete = complete, seenSlugs = seen)
        return MultiTagPageResult(collected, nextState, complete)
    }

    private suspend fun listAnyTagsPage(
        tags: Set<String>,
        sort: String,
        status: String,
        domain: String?,
        owner: String?,
        pageSize: Int,
        initialState: MultiTagPageState.AnyTags?,
    ): MultiTagPageResult {
        val comparator = linkComparator(sort)
        var streams = initialState?.streams ?: tags.associateWith { TagStreamState() }
        var seen = initialState?.seenSlugs ?: emptySet()
        val emitted = mutableListOf<Link>()
        var rounds = 0

        while (rounds < 2) {
            val updated = streams.toMutableMap()
            for ((tag, stream) in streams) {
                if (stream.buffer.isEmpty() && !stream.complete) {
                    currentCoroutineContext().ensureActive()
                    val page = wrap {
                        api().listLinks(
                            limit = pageSize,
                            cursor = stream.cursor,
                            sort = sort,
                            tag = tag,
                            domain = domain,
                            owner = owner,
                            status = status,
                        )
                    }
                    val nextCursor = page.cursor
                    val done = page.listComplete || nextCursor.isNullOrBlank() || nextCursor == stream.cursor
                    val sortedLinks = page.links
                        .filterNot { it.slug in seen }
                        .sortedWith(comparator)
                    updated[tag] = TagStreamState(
                        cursor = if (done) null else nextCursor,
                        complete = done,
                        buffer = sortedLinks,
                    )
                }
            }
            val (merged, remainingStreams, nextSeen) = mergeAnyTagStreams(
                streams = updated,
                seenSlugs = seen,
                sortApiValue = sort,
                pageSize = pageSize - emitted.size,
            )
            emitted.addAll(merged)
            streams = remainingStreams
            seen = nextSeen
            rounds++

            val allDone = streams.values.all { it.complete && it.buffer.isEmpty() }
            if (emitted.isNotEmpty() || allDone) break
        }

        val listComplete = streams.values.all { it.complete && it.buffer.isEmpty() }
        val nextState = MultiTagPageState.AnyTags(streams = streams, seenSlugs = seen)
        return MultiTagPageResult(emitted, nextState, listComplete)
    }

    suspend fun searchLinks(
        query: String,
        domain: String? = null,
        owner: String? = null,
    ): List<SearchItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return if (trimmed.any { it.code > 127 }) {
            searchLinksLocally(trimmed, domain = domain, owner = owner)
        } else {
            wrap { api().searchLinks(query = trimmed, domain = domain, owner = owner) }
        }
    }

    /**
     * Sink stores target URLs as submitted, so Chinese characters are usually percent-encoded
     * and SQL LIKE over the raw URL cannot match the decoded text a user types. Scan every link
     * page by page and match against decoded fields instead. Capped to keep it bounded.
     */
    private suspend fun searchLinksLocally(
        query: String,
        domain: String? = null,
        owner: String? = null,
    ): List<SearchItem> {
        val results = LinkedHashMap<String, SearchItem>()
        var cursor: String? = null
        var pages = 0
        while (pages < 15 && results.size < 50) {
            currentCoroutineContext().ensureActive()
            val page = wrap {
                api().listLinks(
                    limit = 200,
                    cursor = cursor,
                    sort = "newest",
                    domain = domain,
                    owner = owner,
                    status = "all",
                )
            }
            page.links
                .asSequence()
                .filter { it.matchesQuery(query) }
                .take(50 - results.size)
                .forEach { link ->
                    results[link.slug] = SearchItem(
                        slug = link.slug,
                        url = link.url,
                        domain = link.domain,
                        comment = link.comment,
                        tags = link.tags,
                    )
                }
            pages++
            val nextCursor = page.cursor
            if (page.listComplete || nextCursor.isNullOrBlank() || nextCursor == cursor) break
            cursor = nextCursor
        }
        return results.values.toList()
    }

    suspend fun tags(): List<TagCount> = wrap { api().tags() }

    suspend fun owners(): List<LinkOwner> = wrap { api().owners() }

    suspend fun setLinkOwner(slug: String, ownerEmail: String?): SetLinkOwnerResponse = wrap {
        api().setLinkOwner(SetLinkOwnerPayload(slug = slug, ownerEmail = ownerEmail))
    }

    suspend fun countLinks(
        status: String = "active",
        tag: String? = null,
        domain: String? = null,
        owner: String? = null,
        query: String? = null,
    ): Int = wrap {
        api().countLinks(status = status, tag = tag, domain = domain, owner = owner, query = query).count
    }

    suspend fun linkCounters(ids: List<String>): List<LinkCounters> {
        if (ids.isEmpty()) return emptyList()
        return wrap { api().linkCounters(ids.joinToString(",")).data.orEmpty() }
    }

    suspend fun statsCounters(
        id: String? = null,
        slug: String? = null,
        domain: String? = null,
        startAt: Long? = null,
        endAt: Long? = null,
    ): LinkCounters = wrap {
        api().statsCounters(id = id, slug = slug, domain = domain, startAt = startAt, endAt = endAt)
            .data?.firstOrNull() ?: LinkCounters()
    }

    suspend fun statsViews(
        unit: String,
        clientTimezone: String,
        id: String? = null,
        slug: String? = null,
        domain: String? = null,
        startAt: Long? = null,
        endAt: Long? = null,
    ): List<ViewDataPoint> = wrap {
        api().statsViews(
            unit = unit,
            clientTimezone = clientTimezone,
            id = id,
            slug = slug,
            domain = domain,
            startAt = startAt,
            endAt = endAt,
        ).data.orEmpty()
    }

    suspend fun statsHeatmap(
        clientTimezone: String,
        id: String? = null,
        slug: String? = null,
        domain: String? = null,
        startAt: Long? = null,
        endAt: Long? = null,
    ): List<HeatmapDataPoint> = wrap {
        api().statsHeatmap(
            clientTimezone = clientTimezone,
            id = id,
            slug = slug,
            domain = domain,
            startAt = startAt,
            endAt = endAt,
        ).data.orEmpty()
    }

    suspend fun statsMetrics(
        type: String,
        limit: Int = 50,
        id: String? = null,
        slug: String? = null,
        domain: String? = null,
        startAt: Long? = null,
        endAt: Long? = null,
    ): List<MetricItem> = wrap {
        api().statsMetrics(
            type = type,
            limit = limit,
            id = id,
            slug = slug,
            domain = domain,
            startAt = startAt,
            endAt = endAt,
        ).data.orEmpty()
    }

    suspend fun realtimeEvents(
        limit: Int = 100,
        slug: String? = null,
        domain: String? = null,
        startAt: Long? = null,
        endAt: Long? = null,
    ): List<RealtimeLogEvent> = wrap {
        api().realtimeEvents(limit = limit, slug = slug, domain = domain, startAt = startAt, endAt = endAt)
    }

    suspend fun realtimeLocations(
        limit: Int = 50,
        slug: String? = null,
        domain: String? = null,
        startAt: Long? = null,
        endAt: Long? = null,
    ): List<RealtimeLocation> = wrap {
        api().realtimeLocations(limit = limit, slug = slug, domain = domain, startAt = startAt, endAt = endAt).data.orEmpty()
    }

    suspend fun checkLinks(
        cursor: String? = null,
        limit: Int = 6,
        timeout: Int = 6,
    ): LinkCheckResponse = wrap {
        api().checkLinks(LinkCheckRequest(cursor = cursor, limit = limit, timeout = timeout))
    }

    suspend fun exportLinks(
        cursor: String? = null,
        status: String = "all",
    ): ExportLinksResponse = wrap {
        api().exportLinks(cursor = cursor, status = status)
    }

    suspend fun importLinks(payload: ImportLinksPayload): ImportResult = wrap {
        api().importLinks(payload)
    }

    suspend fun exportAccessStats(
        startAt: Long? = null,
        endAt: Long? = null,
        slug: String? = null,
        domain: String? = null,
    ): String = wrap {
        api().exportAccessStats(startAt = startAt, endAt = endAt, slug = slug, domain = domain).use { it.string() }
    }

    suspend fun backup(): BackupResponse = wrap {
        api().backup()
    }

    suspend fun migrationStatus(): LinkMigrationStatus = wrap {
        api().migrationStatus()
    }

    suspend fun runMigration(
        cursor: String? = null,
        force: Boolean = false,
    ): LinkMigrationRunResult = wrap {
        api().runMigration(LinkMigrationRunRequest(cursor = cursor, force = force))
    }

    suspend fun link(slug: String): Link = wrap { api().queryLink(slug) }

    suspend fun createLink(payload: CreateLinkPayload): Link = wrap { api().createLink(payload).link }

    suspend fun editLink(payload: EditLinkPayload): Link = wrap { api().editLink(payload).link }

    suspend fun deleteLink(slug: String, deleteAssets: Boolean = false) = wrap {
        api().deleteLink(DeleteLinkPayload(slug = slug, deleteAssets = deleteAssets))
    }

    suspend fun generateSlug(url: String): String = wrap { api().generateSlug(url).slug }

    /** The instance's configured random-slug length, or null when it can't be read. */
    suspend fun slugDefaultLength(): Int? = wrap {
        api().dashboardHtml().use { body -> parseSlugDefaultLength(body.string()) }
    }

    /** The instance's configured `NUXT_PUBLIC_DOMAINS`, or empty when none are configured. */
    suspend fun configuredDomains(): List<String> = wrap {
        api().dashboardHtml().use { body -> parseConfiguredDomains(body.string()) }
    }

    suspend fun generateOg(url: String, locale: String?): AiOgResponse = wrap { api().generateOg(url, locale) }

    /** Uploads an OpenGraph image or custom favicon; the instance must have R2 configured. */
    suspend fun uploadImage(
        slug: String,
        bytes: ByteArray,
        mimeType: String,
        kind: String = "image",
    ): String = wrap {
        val extension = when (mimeType) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/x-icon", "image/vnd.microsoft.icon" -> "ico"
            else -> "img"
        }
        val file = MultipartBody.Part.createFormData(
            "file",
            "$kind.$extension",
            bytes.toRequestBody(mimeType.toMediaType()),
        )
        val slugPart = slug.toRequestBody("text/plain".toMediaType())
        val kindPart = kind.toRequestBody("text/plain".toMediaType())
        api().uploadImage(file, slugPart, kindPart).url
    }

    private suspend fun api(): SinkApi {
        val settings = settingsStore.current()
        if (!settings.isConnected) throw SinkException(UiText(R.string.error_not_connected))
        return apiFactory.create(settings.baseUrl, settings.token)
    }

    private suspend fun <T> wrap(block: suspend () -> T): T = try {
        block()
    } catch (error: SinkException) {
        throw error
    } catch (error: HttpException) {
        throw SinkException(messageFor(error.code()), error.code())
    } catch (_: SerializationException) {
        throw SinkException(UiText(R.string.error_unrecognized_data))
    } catch (_: IOException) {
        throw SinkException(UiText(R.string.error_network))
    }

    private fun messageFor(code: Int): UiText = when (code) {
        400 -> UiText(R.string.error_bad_request)
        401 -> UiText(R.string.error_unauthorized)
        403 -> UiText(R.string.error_forbidden)
        404 -> UiText(R.string.error_not_found)
        409 -> UiText(R.string.error_conflict)
        423 -> UiText(R.string.error_storage_not_ready)
        429 -> UiText(R.string.error_rate_limited)
        501 -> UiText(R.string.error_not_supported)
        in 500..599 -> UiText(R.string.error_server, listOf(code))
        else -> UiText(R.string.error_http, listOf(code))
    }
}
