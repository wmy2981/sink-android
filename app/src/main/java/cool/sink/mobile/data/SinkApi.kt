package cool.sink.mobile.data

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Query

interface SinkApi {
    @GET("api/verify")
    suspend fun verify(): VerifyResponse

    @GET("api/link/list")
    suspend fun listLinks(
        @Query("limit") limit: Int = 30,
        @Query("cursor") cursor: String? = null,
        @Query("sort") sort: String = "newest",
        @Query("tag") tag: String? = null,
        @Query("domain") domain: String? = null,
        @Query("owner") owner: String? = null,
        @Query("status") status: String = "active",
    ): LinkList

    @GET("api/link/search")
    suspend fun searchLinks(
        @Query("q") query: String,
        @Query("limit") limit: Int = 50,
        @Query("domain") domain: String? = null,
        @Query("owner") owner: String? = null,
    ): List<SearchItem>

    @GET("api/link/tags")
    suspend fun tags(): List<TagCount>

    @GET("api/link/owners")
    suspend fun owners(): List<LinkOwner>

    @POST("api/link/owner")
    suspend fun setLinkOwner(@Body payload: SetLinkOwnerPayload): SetLinkOwnerResponse

    @GET("api/link/count")
    suspend fun countLinks(
        @Query("status") status: String = "active",
        @Query("tag") tag: String? = null,
        @Query("domain") domain: String? = null,
        @Query("owner") owner: String? = null,
        @Query("q") query: String? = null,
    ): LinkCountResponse

    @GET("api/stats/counters")
    suspend fun linkCounters(@Query("id") ids: String): LinkCountersResponse

    @GET("api/stats/counters")
    suspend fun statsCounters(
        @Query("id") id: String? = null,
        @Query("slug") slug: String? = null,
        @Query("domain") domain: String? = null,
        @Query("startAt") startAt: Long? = null,
        @Query("endAt") endAt: Long? = null,
    ): LinkCountersResponse

    @GET("api/stats/views")
    suspend fun statsViews(
        @Query("unit") unit: String,
        @Query("clientTimezone") clientTimezone: String,
        @Query("id") id: String? = null,
        @Query("slug") slug: String? = null,
        @Query("domain") domain: String? = null,
        @Query("startAt") startAt: Long? = null,
        @Query("endAt") endAt: Long? = null,
    ): ViewsResponse

    @GET("api/stats/heatmap")
    suspend fun statsHeatmap(
        @Query("clientTimezone") clientTimezone: String,
        @Query("id") id: String? = null,
        @Query("slug") slug: String? = null,
        @Query("domain") domain: String? = null,
        @Query("startAt") startAt: Long? = null,
        @Query("endAt") endAt: Long? = null,
    ): HeatmapResponse

    @GET("api/stats/metrics")
    suspend fun statsMetrics(
        @Query("type") type: String,
        @Query("limit") limit: Int = 50,
        @Query("id") id: String? = null,
        @Query("slug") slug: String? = null,
        @Query("domain") domain: String? = null,
        @Query("startAt") startAt: Long? = null,
        @Query("endAt") endAt: Long? = null,
    ): MetricsResponse

    @GET("api/logs/events")
    suspend fun realtimeEvents(
        @Query("limit") limit: Int = 100,
        @Query("slug") slug: String? = null,
        @Query("domain") domain: String? = null,
        @Query("startAt") startAt: Long? = null,
        @Query("endAt") endAt: Long? = null,
    ): List<RealtimeLogEvent>

    @GET("api/logs/locations")
    suspend fun realtimeLocations(
        @Query("limit") limit: Int = 50,
        @Query("slug") slug: String? = null,
        @Query("domain") domain: String? = null,
        @Query("startAt") startAt: Long? = null,
        @Query("endAt") endAt: Long? = null,
    ): RealtimeLocationsResponse

    @POST("api/link/check")
    suspend fun checkLinks(@Body payload: LinkCheckRequest): LinkCheckResponse

    @GET("api/link/export")
    suspend fun exportLinks(
        @Query("cursor") cursor: String? = null,
        @Query("status") status: String = "all",
    ): ExportLinksResponse

    @POST("api/link/import")
    suspend fun importLinks(@Body payload: ImportLinksPayload): ImportResult

    @Headers("Accept: text/csv")
    @GET("api/stats/export")
    suspend fun exportAccessStats(
        @Query("startAt") startAt: Long? = null,
        @Query("endAt") endAt: Long? = null,
        @Query("slug") slug: String? = null,
        @Query("domain") domain: String? = null,
    ): ResponseBody

    @POST("api/backup")
    suspend fun backup(): BackupResponse

    @GET("api/link/migration/status")
    suspend fun migrationStatus(): LinkMigrationStatus

    @POST("api/link/migration/run")
    suspend fun runMigration(@Body payload: LinkMigrationRunRequest): LinkMigrationRunResult

    @GET("api/link/query")
    suspend fun queryLink(@Query("slug") slug: String): Link

    @POST("api/link/create")
    suspend fun createLink(@Body payload: CreateLinkPayload): LinkResponse

    @PUT("api/link/edit")
    suspend fun editLink(@Body payload: EditLinkPayload): LinkResponse

    @POST("api/link/delete")
    suspend fun deleteLink(@Body payload: DeleteLinkPayload)

    @Headers("Accept: text/html")
    @GET("dashboard")
    suspend fun dashboardHtml(): ResponseBody

    @GET("api/link/ai")
    suspend fun generateSlug(@Query("url") url: String): AiSlugResponse

    @GET("api/link/og-ai")
    suspend fun generateOg(
        @Query("url") url: String,
        @Query("locale") locale: String? = null,
    ): AiOgResponse

    @Multipart
    @POST("api/upload/image")
    suspend fun uploadImage(
        @Part file: MultipartBody.Part,
        @Part("slug") slug: RequestBody,
        @Part("kind") kind: RequestBody? = null,
    ): UploadImageResponse
}
