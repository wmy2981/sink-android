package cool.sink.mobile

import cool.sink.mobile.data.ImportResult
import cool.sink.mobile.data.ImportResultItem
import cool.sink.mobile.data.Link
import cool.sink.mobile.util.ImportParseResult
import cool.sink.mobile.util.createExportFilename
import cool.sink.mobile.util.mergeImportResults
import cool.sink.mobile.util.parseAndValidateImportJson
import cool.sink.mobile.util.sanitizeLinksForImport
import cool.sink.mobile.util.serializeFailedImportLinks
import cool.sink.mobile.util.serializeLinksExport
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportExportTest {

    @Test
    fun `createExportFilename formats timestamped name`() {
        val instant = Instant.parse("2026-06-15T08:09:10Z")
        assertEquals(
            "sink-links-20260615-080910.json",
            createExportFilename("sink-links", "json", instant, ZoneOffset.UTC),
        )
    }

    @Test
    fun `parseAndValidateImportJson validates valid, empty, and bad payloads`() {
        assertTrue(parseAndValidateImportJson("{not json") is ImportParseResult.InvalidJson)
        assertTrue(parseAndValidateImportJson("""{"version":"1.0","links":[]}""") is ImportParseResult.MissingLinks)

        val bad = parseAndValidateImportJson("""{"version":"1.0","links":[{"slug":"","url":"ftp://bad"}]}""")
        assertTrue(bad is ImportParseResult.ValidationFailed)

        val good = parseAndValidateImportJson(
            """{"version":"1.0","links":[{"slug":"demo","url":"https://example.com"}]}""",
        )
        assertTrue(good is ImportParseResult.Valid)
        assertEquals(1, (good as ImportParseResult.Valid).data.links.size)
    }

    @Test
    fun `serializeLinksExport and failed items keep link fields and _importError`() {
        val links = listOf(Link(slug = "demo", url = "https://example.com", password = "__SINK_MASKED__abc"))
        val exported = serializeLinksExport(links, Instant.parse("2026-06-15T00:00:00Z"))
        assertTrue(exported.contains("\"version\": \"1.0\""))
        assertTrue(exported.contains("\"slug\": \"demo\""))
        assertTrue(!exported.contains("list_complete"))

        val sanitized = sanitizeLinksForImport(links)
        assertEquals(null, sanitized.single().password)

        val failedJson = serializeFailedImportLinks(
            failedItems = listOf(ImportResultItem(index = 0, slug = "demo", url = "https://example.com", reason = "conflict")),
            sourceLinks = links,
            now = Instant.parse("2026-06-15T00:00:00Z"),
        )
        assertTrue(failedJson.contains("\"_importError\": \"conflict\""))
    }

    @Test
    fun `mergeImportResults offsets batch indices`() {
        val merged = mergeImportResults(
            listOf(
                0 to ImportResult(
                    success = 1,
                    successItems = listOf(ImportResultItem(index = 0, slug = "a", url = "https://a.example")),
                ),
                25 to ImportResult(
                    failed = 1,
                    failedItems = listOf(ImportResultItem(index = 2, slug = "b", url = "https://b.example", reason = "err")),
                ),
            ),
        )
        assertEquals(1, merged.success)
        assertEquals(1, merged.failed)
        assertEquals(0, merged.successItems.single().index)
        assertEquals(27, merged.failedItems.single().index)
    }

    @Test
    fun `parseAndValidateImportJson accepts bare link arrays and optional version`() {
        val bareArray = parseAndValidateImportJson(
            """[{"slug":"demo","url":"https://example.com","domain":"s.example.com"}]""",
        )
        assertTrue(bareArray is ImportParseResult.Valid)
        val validArray = (bareArray as ImportParseResult.Valid).data
        assertEquals(1, validArray.links.size)
        assertEquals("s.example.com", validArray.links.single().domain)

        val noVersion = parseAndValidateImportJson(
            """{"links":[{"slug":"demo","url":"https://example.com"}]}""",
        )
        assertTrue(noVersion is ImportParseResult.Valid)
        assertEquals(1, (noVersion as ImportParseResult.Valid).data.links.size)
    }
}
