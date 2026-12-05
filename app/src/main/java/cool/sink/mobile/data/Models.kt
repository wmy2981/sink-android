package cool.sink.mobile.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Sentinel owner filter value meaning "links with no owner", admin-only. */
const val UNASSIGNED_OWNER = "__unassigned__"

/** A short link as returned by the Sink API. Unknown fields are ignored while parsing. */
@Serializable
data class Link(
    val id: String? = null,
    val slug: String,
    val url: String,
    val domain: String? = null,
    val comment: String? = null,
    val expiration: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val image: String? = null,
    val favicon: String? = null,
    val apple: String? = null,
    val google: String? = null,
    val cloaking: Boolean? = null,
    val redirectWithQuery: Boolean? = null,
    val disableOg: Boolean? = null,
    val proxy: Boolean? = null,
    val password: String? = null,
    val unsafe: Boolean? = null,
    val geo: Map<String, String>? = null,
    val tags: List<String> = emptyList(),
    val ownerEmail: String? = null,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
) {
    val isExpired: Boolean
        get() = expiration != null && expiration < System.currentTimeMillis() / 1000
}

@Serializable
data class LinkList(
    val links: List<Link> = emptyList(),
    @SerialName("list_complete") val listComplete: Boolean = true,
    val cursor: String? = null,
)

@Serializable
data class LinkResponse(
    val link: Link,
    val shortLink: String = "",
)

@Serializable
data class SearchItem(
    val slug: String,
    val url: String,
    val domain: String? = null,
    val comment: String? = null,
    val tags: List<String> = emptyList(),
)

@Serializable
data class TagCount(
    val name: String,
    @Serializable(with = TolerantIntSerializer::class) val count: Int = 0,
)

@Serializable
data class LinkOwner(
    val email: String? = null,
    @Serializable(with = TolerantIntSerializer::class) val count: Int = 0,
)

@Serializable
data class SetLinkOwnerPayload(
    val slug: String,
    val ownerEmail: String?,
)

@Serializable
data class SetLinkOwnerResponse(
    val slug: String = "",
    val ownerEmail: String? = null,
)

@Serializable
data class LinkCountResponse(
    @Serializable(with = TolerantIntSerializer::class) val count: Int = 0,
)

/** Usage counters shown on link cards; absent rows mean zero activity. */
@Serializable
data class LinkCounters(
    val id: String = "",
    @Serializable(with = TolerantLongSerializer::class) val visits: Long = 0,
    @Serializable(with = TolerantLongSerializer::class) val visitors: Long = 0,
    @Serializable(with = TolerantLongSerializer::class) val referers: Long = 0,
)

@Serializable
data class LinkCountersResponse(
    val data: List<LinkCounters>? = null,
)

@Serializable
data class ViewDataPoint(
    val time: String = "",
    @Serializable(with = TolerantLongSerializer::class) val visits: Long = 0,
    @Serializable(with = TolerantLongSerializer::class) val visitors: Long = 0,
)

@Serializable
data class ViewsResponse(
    val data: List<ViewDataPoint>? = null,
)

@Serializable
data class HeatmapDataPoint(
    @Serializable(with = TolerantIntSerializer::class) val weekday: Int = 1,
    @Serializable(with = TolerantIntSerializer::class) val hour: Int = 0,
    @Serializable(with = TolerantLongSerializer::class) val visits: Long = 0,
    @Serializable(with = TolerantLongSerializer::class) val visitors: Long = 0,
)

@Serializable
data class HeatmapResponse(
    val data: List<HeatmapDataPoint>? = null,
)

@Serializable
data class MetricItem(
    val name: String = "",
    @Serializable(with = TolerantLongSerializer::class) val count: Long = 0,
)

@Serializable
data class MetricsResponse(
    val data: List<MetricItem>? = null,
)

@Serializable
data class RealtimeLogEvent(
    val id: String = "",
    val slug: String = "",
    val url: String = "",
    val domain: String? = null,
    val os: String? = null,
    val browser: String? = null,
    val country: String? = null,
    val region: String? = null,
    val city: String? = null,
    val referer: String? = null,
    val deviceType: String? = null,
    @SerialName("COLO") val colo: String? = null,
    @Serializable(with = TolerantNullableDoubleSerializer::class) val latitude: Double? = null,
    @Serializable(with = TolerantNullableDoubleSerializer::class) val longitude: Double? = null,
    @Serializable(with = TolerantLongSerializer::class) val timestamp: Long = 0L,
)

@Serializable
data class RealtimeLocation(
    val city: String = "",
    @Serializable(with = TolerantDoubleSerializer::class) val latitude: Double = 0.0,
    @Serializable(with = TolerantDoubleSerializer::class) val longitude: Double = 0.0,
    @Serializable(with = TolerantLongSerializer::class) val count: Long = 0L,
)

@Serializable
data class RealtimeLocationsResponse(
    val data: List<RealtimeLocation>? = null,
)

@Serializable
data class LinkCheckRequest(
    val cursor: String? = null,
    val limit: Int,
    val timeout: Int,
)

@Serializable
data class LinkCheckResult(
    val slug: String,
    val url: String,
    @Serializable(with = TolerantIntSerializer::class) val status: Int = 0,
    val ok: Boolean = false,
    val error: String? = null,
    @Serializable(with = TolerantLongSerializer::class) val duration: Long = 0,
    val checkedAt: String = "",
)

@Serializable
data class LinkCheckResponse(
    val results: List<LinkCheckResult> = emptyList(),
    val cursor: String? = null,
    @SerialName("list_complete") val listComplete: Boolean = true,
)

@Serializable
data class ExportLinksResponse(
    val version: String = "1.0",
    val exportedAt: String = "",
    val count: Int = 0,
    val links: List<Link> = emptyList(),
    val cursor: String? = null,
    @SerialName("list_complete") val listComplete: Boolean = true,
)

@Serializable
data class ExportFilePayload(
    val version: String,
    val exportedAt: String,
    val count: Int,
    val links: List<Link>,
)

@Serializable
data class ImportLinksPayload(
    val version: String,
    val links: List<Link>,
)

@Serializable
data class ImportResultItem(
    val index: Int = 0,
    val slug: String = "",
    val url: String = "",
    val reason: String? = null,
)

@Serializable
data class ImportResult(
    val success: Int = 0,
    val skipped: Int = 0,
    val failed: Int = 0,
    val successItems: List<ImportResultItem> = emptyList(),
    val skippedItems: List<ImportResultItem> = emptyList(),
    val failedItems: List<ImportResultItem> = emptyList(),
)

@Serializable
data class BackupResponse(
    val success: Boolean = false,
    val message: String = "",
)

@Serializable
data class LinkMigrationMarker(
    val version: Int = 1,
    val completedAt: String = "",
    val scanned: Int = 0,
    val inserted: Int = 0,
    val skipped: Int = 0,
    val expired: Int = 0,
)

@Serializable
data class LinkMigrationStatus(
    val completed: Boolean = false,
    val marker: LinkMigrationMarker? = null,
)

@Serializable
data class LinkMigrationRunRequest(
    val cursor: String? = null,
    val force: Boolean = false,
)

@Serializable
data class LinkMigrationFailedItem(
    val key: String = "",
    val reason: String = "",
)

@Serializable
data class LinkMigrationRunResult(
    val completed: Boolean = false,
    @SerialName("list_complete") val listComplete: Boolean = true,
    val cursor: String? = null,
    val scanned: Int = 0,
    val inserted: Int = 0,
    val skipped: Int = 0,
    val expired: Int = 0,
    val failed: Int = 0,
    val failedItems: List<LinkMigrationFailedItem> = emptyList(),
)

@Serializable
data class VerifyResponse(
    val name: String = "Sink",
    val url: String = "",
    val authMethod: String = "",
    val userID: String = "",
    val userEmail: String = "",
    val accessEnabled: Boolean = false,
    val isAdmin: Boolean = false,
    val disableOg: Boolean = false,
    val redirectWithQuery: Boolean = false,
)

@Serializable
data class CreateLinkPayload(
    val url: String,
    val slug: String? = null,
    val domain: String? = null,
    val comment: String? = null,
    val expiration: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val image: String? = null,
    val favicon: String? = null,
    val apple: String? = null,
    val google: String? = null,
    val cloaking: Boolean? = null,
    val redirectWithQuery: Boolean? = null,
    val disableOg: Boolean? = null,
    val proxy: Boolean? = null,
    val unsafe: Boolean? = null,
    val password: String? = null,
    val geo: Map<String, String>? = null,
    val tags: List<String> = emptyList(),
)

/**
 * The edit endpoint replaces the stored link, so every field from the fetched link has to be
 * sent back. [from] takes the full editable state; `password` is null when the stored password
 * should be kept, an empty string to clear it, or the new password.
 */
@Serializable
data class EditLinkPayload(
    val url: String,
    val slug: String,
    val domain: String? = null,
    val comment: String? = null,
    val expiration: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val image: String? = null,
    val favicon: String? = null,
    val apple: String? = null,
    val google: String? = null,
    val cloaking: Boolean? = null,
    val redirectWithQuery: Boolean? = null,
    val disableOg: Boolean? = null,
    val proxy: Boolean? = null,
    val unsafe: Boolean? = null,
    val password: String? = null,
    val geo: Map<String, String>? = null,
    val tags: List<String> = emptyList(),
) {
    companion object {
        fun from(
            original: Link,
            url: String,
            comment: String?,
            expiration: Long?,
            title: String?,
            description: String?,
            image: String?,
            apple: String?,
            google: String?,
            cloaking: Boolean,
            redirectWithQuery: Boolean?,
            proxy: Boolean,
            unsafe: Boolean,
            password: String?,
            geo: Map<String, String>?,
            tags: List<String>,
            domain: String? = original.domain,
            favicon: String? = original.favicon,
            disableOg: Boolean? = original.disableOg,
        ) = EditLinkPayload(
            url = url,
            slug = original.slug,
            domain = domain,
            comment = comment,
            expiration = expiration,
            title = title,
            description = description,
            image = image,
            favicon = favicon,
            apple = apple,
            google = google,
            cloaking = cloaking,
            redirectWithQuery = redirectWithQuery,
            disableOg = disableOg,
            proxy = proxy,
            unsafe = unsafe,
            password = password,
            geo = geo,
            tags = tags,
        )
    }
}

@Serializable
data class AiSlugResponse(val slug: String = "")

@Serializable
data class AiOgResponse(
    val title: String? = null,
    val description: String? = null,
)

@Serializable
data class UploadImageResponse(
    val url: String,
    val key: String? = null,
)

@Serializable
data class DeleteLinkPayload(
    val slug: String,
    val deleteAssets: Boolean = false,
)
