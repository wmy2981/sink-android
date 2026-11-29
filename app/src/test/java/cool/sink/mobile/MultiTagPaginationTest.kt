package cool.sink.mobile

import cool.sink.mobile.data.Link
import cool.sink.mobile.data.SUPPORTED_PAGE_SIZES
import cool.sink.mobile.data.SUPPORTED_REALTIME_INTERVALS
import cool.sink.mobile.data.Settings
import cool.sink.mobile.data.TagStreamState
import cool.sink.mobile.data.matchesAllNormalizedTags
import cool.sink.mobile.data.mergeAnyTagStreams
import cool.sink.mobile.ui.theme.ThemePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiTagPaginationTest {

    @Test
    fun `mergeAnyTagStreams deduplicates and preserves newest order across pages`() {
        val streams = mapOf(
            "a" to TagStreamState(
                complete = true,
                buffer = listOf(
                    Link(slug = "s5", url = "https://5.example", createdAt = 500, tags = listOf("a")),
                    Link(slug = "s3", url = "https://3.example", createdAt = 300, tags = listOf("a", "b")),
                    Link(slug = "s1", url = "https://1.example", createdAt = 100, tags = listOf("a")),
                ),
            ),
            "b" to TagStreamState(
                complete = true,
                buffer = listOf(
                    Link(slug = "s4", url = "https://4.example", createdAt = 400, tags = listOf("b")),
                    Link(slug = "s3", url = "https://3.example", createdAt = 300, tags = listOf("a", "b")),
                    Link(slug = "s2", url = "https://2.example", createdAt = 200, tags = listOf("b")),
                ),
            ),
        )

        val (page1, remaining1, seen1) = mergeAnyTagStreams(streams, emptySet(), "newest", pageSize = 3)
        assertEquals(listOf("s5", "s4", "s3"), page1.map { it.slug })
        assertEquals(setOf("s5", "s4", "s3"), seen1)

        val (page2, remaining2, _) = mergeAnyTagStreams(remaining1, seen1, "newest", pageSize = 3)
        assertEquals(listOf("s2", "s1"), page2.map { it.slug })
        assertTrue(remaining2.values.all { it.buffer.isEmpty() })
    }

    @Test
    fun `mergeAnyTagStreams pauses when an unfinished stream runs dry to keep sort order`() {
        val streams = mapOf(
            "a" to TagStreamState(
                cursor = "next-a",
                complete = false,
                buffer = listOf(
                    Link(slug = "s10", url = "https://10.example", createdAt = 1000),
                ),
            ),
            "b" to TagStreamState(
                complete = true,
                buffer = listOf(
                    Link(slug = "s9", url = "https://9.example", createdAt = 900),
                    Link(slug = "s8", url = "https://8.example", createdAt = 800),
                ),
            ),
        )

        val (page1, remaining1, _) = mergeAnyTagStreams(streams, emptySet(), "newest", pageSize = 5)
        // After emitting s10, stream "a" is empty and incomplete, so merging pauses before s9.
        assertEquals(listOf("s10"), page1.map { it.slug })
        assertEquals(listOf("s9", "s8"), remaining1.getValue("b").buffer.map { it.slug })
    }

    @Test
    fun `mergeAnyTagStreams respects az and oldest sorting`() {
        val streams = mapOf(
            "t1" to TagStreamState(
                complete = true,
                buffer = listOf(
                    Link(slug = "alpha", url = "https://a.example", createdAt = 300),
                    Link(slug = "charlie", url = "https://c.example", createdAt = 100),
                ),
            ),
            "t2" to TagStreamState(
                complete = true,
                buffer = listOf(
                    Link(slug = "bravo", url = "https://b.example", createdAt = 200),
                ),
            ),
        )

        val (az, _, _) = mergeAnyTagStreams(streams, emptySet(), "az", pageSize = 10)
        assertEquals(listOf("alpha", "bravo", "charlie"), az.map { it.slug })
    }

    @Test
    fun `matchesAllNormalizedTags is case-insensitive and trimmed`() {
        val link = Link(slug = "demo", url = "https://example.com", tags = listOf("Work", " Docs "))
        assertTrue(link.matchesAllNormalizedTags(setOf("work", "docs")))
        assertFalse(link.matchesAllNormalizedTags(setOf("work", "missing")))
    }

    @Test
    fun `settings defaults enable dynamic color, in-app browser, and bounded pagination`() {
        val defaults = Settings()
        assertTrue(defaults.dynamicColor)
        assertTrue(defaults.openLinksInAppBrowser)
        assertTrue(defaults.showFavicons)
        assertTrue(defaults.linksPageSize in SUPPORTED_PAGE_SIZES)
        assertEquals(20, defaults.linksPageSize)
        assertTrue(defaults.realtimeRefreshSeconds in SUPPORTED_REALTIME_INTERVALS)
        assertEquals(10, defaults.realtimeRefreshSeconds)
    }

    @Test
    fun `all material palettes provide light and dark color schemes`() {
        assertTrue(ThemePalette.entries.size >= 6)
        ThemePalette.entries.forEach { palette ->
            val light = palette.colorScheme(darkTheme = false)
            val dark = palette.colorScheme(darkTheme = true)
            assertEquals(palette.seedLight, light.primary)
            assertEquals(palette.seedDark, dark.primary)
        }
    }
}
