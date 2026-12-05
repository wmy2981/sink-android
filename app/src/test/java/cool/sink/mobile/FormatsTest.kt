package cool.sink.mobile

import cool.sink.mobile.data.Link
import cool.sink.mobile.data.TagMatchMode
import cool.sink.mobile.data.filterAndSortLinksByTags
import cool.sink.mobile.data.matchesQuery
import cool.sink.mobile.util.UtmValues
import cool.sink.mobile.util.applyUtmValues
import cool.sink.mobile.util.datePickerMillis
import cool.sink.mobile.util.decodeUrlForDisplay
import cool.sink.mobile.util.endOfDayEpochSeconds
import cool.sink.mobile.util.faviconUrlForHost
import cool.sink.mobile.util.formatMaskedLinkPasswordPlaceholder
import cool.sink.mobile.util.hostOfLink
import cool.sink.mobile.util.isMaskedLinkPassword
import cool.sink.mobile.util.isValidFaviconUrl
import cool.sink.mobile.util.isValidHttpUrl
import cool.sink.mobile.util.normalizeDomain
import cool.sink.mobile.util.normalizeTag
import cool.sink.mobile.util.parseConfiguredDomains
import cool.sink.mobile.util.parseSlugDefaultLength
import cool.sink.mobile.util.parseUtmValues
import cool.sink.mobile.util.randomSlug
import cool.sink.mobile.util.resolveAssetUrl
import cool.sink.mobile.util.shortLinkDisplay
import cool.sink.mobile.util.shortLinkUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatsTest {

    @Test
    fun `tags are trimmed and lowercased`() {
        assertEquals("news", normalizeTag("  News "))
        assertEquals("中文标签", normalizeTag("中文标签"))
    }

    @Test
    fun `percent encoded urls are decoded for display`() {
        assertEquals(
            "https://wshare.cc.cd/「350234」是什么——禁漫",
            decodeUrlForDisplay("https://wshare.cc.cd/%E3%80%8C350234%E3%80%8D%E6%98%AF%E4%BB%80%E4%B9%88%E2%80%94%E2%80%94%E7%A6%81%E6%BC%AB"),
        )
        assertEquals("https://example.com/a+b c", decodeUrlForDisplay("https://example.com/a+b%20c"))
        assertEquals("https://example.com/100%", decodeUrlForDisplay("https://example.com/100%"))
        assertEquals("https://example.com/plain", decodeUrlForDisplay("https://example.com/plain"))
    }

    @Test
    fun `local search matches chinese inside encoded urls and other fields`() {
        val link = Link(
            slug = "c350234",
            url = "https://wshare.cc.cd/%E3%80%8C350234%E3%80%8D%E6%98%AF%E4%BB%80%E4%B9%88",
            comment = "漫画入口",
            tags = listOf("娱乐", "comic"),
        )
        assertTrue(link.matchesQuery("350234"))
        assertTrue(link.matchesQuery("是什么"))
        assertTrue(link.matchesQuery("漫画"))
        assertTrue(link.matchesQuery("娱乐"))
        assertTrue(link.matchesQuery("COMIC"))
        assertFalse(link.matchesQuery("不存在的关键词"))
    }

    @Test
    fun `http urls are validated`() {
        assertTrue(isValidHttpUrl("https://example.com/path?q=1"))
        assertTrue(isValidHttpUrl("http://192.168.1.10:8080/a"))
        assertTrue(isValidHttpUrl("https://example.com/中文"))
        assertTrue(isValidHttpUrl("HTTPS://Example.com/uppercase"))
        assertFalse(isValidHttpUrl("example.com"))
        assertFalse(isValidHttpUrl("ftp://example.com"))
        assertFalse(isValidHttpUrl("https://"))
        assertFalse(isValidHttpUrl(""))
    }

    @Test
    fun `expiration date keeps the picked day west of utc`() {
        val original = java.util.TimeZone.getDefault()
        try {
            java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/New_York"))
            // DatePicker reports the picked day as 2026-01-10T00:00:00Z.
            val picked = 1768003200000L
            assertEquals(1768107599L, endOfDayEpochSeconds(picked))
            assertEquals(picked, datePickerMillis(1768107599L))
        } finally {
            java.util.TimeZone.setDefault(original)
        }
    }

    @Test
    fun `utm values are parsed and replaced`() {
        val url = "https://example.com/path?utm_source=old&keep=1#top"
        val parsed = parseUtmValues(url)
        assertEquals("old", parsed.source)
        assertEquals(
            "https://example.com/path?keep=1&utm_source=news%20letter&utm_medium=email#top",
            applyUtmValues(url, parsed.copy(source = "news letter", medium = "email")),
        )
    }

    @Test
    fun `empty utm values remove the parameter`() {
        assertEquals(
            "https://example.com/?a=1",
            applyUtmValues("https://example.com/?utm_source=x&a=1", UtmValues()),
        )
        assertEquals("https://example.com/", applyUtmValues("https://example.com/", UtmValues()))
    }

    @Test
    fun `stored asset paths become absolute`() {
        assertEquals(
            "https://sink.example.com/_assets/images/demo/a.png",
            resolveAssetUrl("https://sink.example.com/", "/_assets/images/demo/a.png"),
        )
        assertEquals(
            "https://cdn.example.com/a.png",
            resolveAssetUrl("https://sink.example.com/", "https://cdn.example.com/a.png"),
        )
    }

    @Test
    fun `random slugs use sink's default alphabet and length`() {
        val slug = randomSlug()
        assertEquals(6, slug.length)
        assertTrue(slug.all { it in "23456789abcdefghjkmnpqrstuvwxyz" })
        assertEquals(9, randomSlug(9).length)
    }

    @Test
    fun `link host is extracted for favicons`() {
        assertEquals("github.com", hostOfLink("https://github.com/nuxt"))
        assertEquals("blog.csdn.net", hostOfLink("https://blog.csdn.net/cxrsdn/article/details/1"))
        assertNull(hostOfLink("not a url"))
        assertEquals(
            "https://favicon.domain.pizza/github.com?large=true",
            faviconUrlForHost("github.com"),
        )
    }

    @Test
    fun `instance slug length is read from the nuxt payload`() {
        val html = """<script>window.__NUXT__={};window.__NUXT__.config={public:{previewMode:true,slugDefaultLength:"8",kvBatchLimit:"50"}}</script>"""
        assertEquals(8, parseSlugDefaultLength(html))
        assertNull(parseSlugDefaultLength("<html></html>"))
    }

    @Test
    fun `masked passwords are detected`() {
        assertTrue(isMaskedLinkPassword("__SINK_MASKED__•••abc"))
        assertFalse(isMaskedLinkPassword("plain-password"))
        assertFalse(isMaskedLinkPassword(null))
    }

    @Test
    fun `multi-tag filter supports ALL and ANY modes with sorting`() {
        val links = listOf(
            Link(slug = "b", url = "https://b.example", tags = listOf("work", "docs"), createdAt = 200),
            Link(slug = "a", url = "https://a.example", tags = listOf("work"), createdAt = 300),
            Link(slug = "c", url = "https://c.example", tags = listOf("docs", "work"), createdAt = 100),
        )
        val allMode = filterAndSortLinksByTags(links, setOf("work", "docs"), TagMatchMode.ALL, "az")
        assertEquals(listOf("b", "c"), allMode.map { it.slug })

        val anyMode = filterAndSortLinksByTags(links, setOf("work", "docs"), TagMatchMode.ANY, "newest")
        assertEquals(listOf("a", "b", "c"), anyMode.map { it.slug })
    }

    @Test
    fun `domains are normalized and short links respect custom domains`() {
        assertEquals("s.example.com", normalizeDomain(" https://S.Example.COM/ "))
        assertEquals("short.io", normalizeDomain("short.io"))
        assertNull(normalizeDomain("https://s.example.com/path"))
        assertNull(normalizeDomain(""))
        assertNull(normalizeDomain("not a domain!"))

        assertEquals(
            "https://s.example.com/demo",
            shortLinkUrl("https://sink.example.com/", "demo", "s.example.com"),
        )
        assertEquals(
            "https://sink.example.com/demo",
            shortLinkUrl("https://sink.example.com/", "demo", null),
        )
        assertEquals("s.example.com/demo", shortLinkDisplay("sink.example.com", "demo", "s.example.com"))
        assertEquals("sink.example.com/demo", shortLinkDisplay("sink.example.com", "demo", null))
    }

    @Test
    fun `configured domains are parsed from nuxt payload`() {
        val html = """<script>window.__NUXT__={};window.__NUXT__.config={public:{domains:"s.example.com, https://Short.IO/ ",slugDefaultLength:"6"}}</script>"""
        assertEquals(listOf("s.example.com", "short.io"), parseConfiguredDomains(html))
        assertEquals(emptyList<String>(), parseConfiguredDomains("<html></html>"))
    }

    @Test
    fun `favicon url accepts http urls and relative asset paths`() {
        assertTrue(isValidFaviconUrl("https://cdn.example.com/icon.png"))
        assertTrue(isValidFaviconUrl("/_assets/images/favicon/abc.png"))
        assertFalse(isValidFaviconUrl("ftp://cdn.example.com/icon.png"))
        assertFalse(isValidFaviconUrl("not-a-url"))
    }

    @Test
    fun `masked password placeholder strips prefix and falls back`() {
        assertEquals("•••abc", formatMaskedLinkPasswordPlaceholder("__SINK_MASKED__•••abc"))
        assertEquals("••••••••", formatMaskedLinkPasswordPlaceholder("__SINK_MASKED__"))
        assertEquals("••••••••", formatMaskedLinkPasswordPlaceholder("plain"))
        assertEquals("", formatMaskedLinkPasswordPlaceholder(null))
    }
}
