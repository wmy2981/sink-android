package cool.sink.mobile.util

import cool.sink.mobile.data.ExportFilePayload
import cool.sink.mobile.data.ExportLinksResponse
import cool.sink.mobile.data.ImportResult
import cool.sink.mobile.data.ImportResultItem
import cool.sink.mobile.data.Link
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

private val exportJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
    coerceInputValues = true
    isLenient = true
    prettyPrint = true
}

private val filenameTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

fun createExportFilename(
    prefix: String,
    extension: String,
    now: Instant = Instant.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val stamp = now.atZone(zone).format(filenameTimeFormatter)
    return "$prefix-$stamp.$extension"
}

sealed interface ImportParseResult {
    data class Valid(val data: ExportLinksResponse) : ImportParseResult
    data object InvalidJson : ImportParseResult
    data object MissingLinks : ImportParseResult
    data class ValidationFailed(val errors: List<String>) : ImportParseResult
}

fun parseAndValidateImportJson(rawJson: String): ImportParseResult {
    val element = runCatching { exportJson.parseToJsonElement(rawJson) }.getOrNull()
        ?: return ImportParseResult.InvalidJson

    val parsed = when (element) {
        is JsonArray -> runCatching {
            val links = exportJson.decodeFromJsonElement(ListSerializer(Link.serializer()), element)
            ExportLinksResponse(version = "1.0", count = links.size, links = links)
        }.getOrNull()
        is JsonObject -> runCatching {
            val decoded = exportJson.decodeFromJsonElement(ExportLinksResponse.serializer(), element)
            decoded.copy(version = decoded.version.ifBlank { "1.0" })
        }.getOrNull()
        else -> null
    } ?: return ImportParseResult.InvalidJson

    if (parsed.links.isEmpty()) {
        return ImportParseResult.MissingLinks
    }

    val errors = mutableListOf<String>()
    parsed.links.forEachIndexed { index, link ->
        if (link.slug.isBlank()) {
            errors += "links[$index].slug: missing slug"
        }
        if (!isValidHttpUrl(link.url)) {
            errors += "links[$index].url: invalid http(s) URL"
        }
        if (errors.size >= 10) return@forEachIndexed
    }

    return if (errors.isNotEmpty()) {
        ImportParseResult.ValidationFailed(errors)
    } else {
        ImportParseResult.Valid(parsed)
    }
}

fun serializeLinksExport(links: List<Link>, now: Instant = Instant.now()): String {
    val payload = ExportFilePayload(
        version = "1.0",
        exportedAt = now.toString(),
        count = links.size,
        links = links,
    )
    return exportJson.encodeToString(payload)
}

fun sanitizeLinksForImport(links: List<Link>): List<Link> = links.map { link ->
    if (isMaskedLinkPassword(link.password)) link.copy(password = null) else link
}

fun serializeFailedImportLinks(
    failedItems: List<ImportResultItem>,
    sourceLinks: List<Link>,
    now: Instant = Instant.now(),
): String {
    val objects = failedItems.mapNotNull { item ->
        val original = sourceLinks.getOrNull(item.index) ?: return@mapNotNull null
        val element = exportJson.encodeToJsonElement(Link.serializer(), original).jsonObject
        buildJsonObject {
            element.forEach { (k, v) -> put(k, v) }
            put("_importError", JsonPrimitive(item.reason.orEmpty()))
        }
    }
    val wrapper = buildJsonObject {
        put("version", JsonPrimitive("1.0"))
        put("exportedAt", JsonPrimitive(now.toString()))
        put("count", JsonPrimitive(objects.size))
        put("links", JsonArray(objects))
    }
    return exportJson.encodeToString(JsonObject.serializer(), wrapper)
}

fun mergeImportResults(batches: List<Pair<Int, ImportResult>>): ImportResult {
    var success = 0
    var skipped = 0
    var failed = 0
    val successItems = mutableListOf<ImportResultItem>()
    val skippedItems = mutableListOf<ImportResultItem>()
    val failedItems = mutableListOf<ImportResultItem>()

    for ((offset, batch) in batches) {
        success += batch.success
        skipped += batch.skipped
        failed += batch.failed
        successItems += batch.successItems.map { it.copy(index = it.index + offset) }
        skippedItems += batch.skippedItems.map { it.copy(index = it.index + offset) }
        failedItems += batch.failedItems.map { it.copy(index = it.index + offset) }
    }

    return ImportResult(
        success = success,
        skipped = skipped,
        failed = failed,
        successItems = successItems,
        skippedItems = skippedItems,
        failedItems = failedItems,
    )
}
