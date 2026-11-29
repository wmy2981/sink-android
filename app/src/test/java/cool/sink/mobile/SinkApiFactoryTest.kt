package cool.sink.mobile

import cool.sink.mobile.data.CreateLinkPayload
import cool.sink.mobile.data.SinkApiFactory
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SinkApiFactoryTest {

    private lateinit var server: MockWebServer
    private val factory = SinkApiFactory()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `list links sends bearer token and parses pagination`() {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                """
                {
                  "links": [{
                    "id": "abc",
                    "slug": "demo",
                    "url": "https://example.com/page",
                    "comment": "示例",
                    "tags": ["work", "docs"],
                    "createdAt": 1700000000,
                    "updatedAt": 1700000100,
                    "expiration": 1800000000,
                    "cloaking": true
                  }],
                  "list_complete": false,
                  "cursor": "next-page"
                }
                """.trimIndent(),
            ),
        )

        val api = factory.create(server.url("/").toString(), "site-token")
        val page = kotlinx.coroutines.runBlocking { api.listLinks(limit = 2) }

        val request = server.takeRequest()
        assertEquals("/api/link/list?limit=2&sort=newest&status=active", request.path)
        assertEquals("Bearer site-token", request.getHeader("Authorization"))

        assertEquals(1, page.links.size)
        val link = page.links.single()
        assertEquals("demo", link.slug)
        assertEquals(listOf("work", "docs"), link.tags)
        assertTrue(link.cloaking == true)
        assertFalse(page.listComplete)
        assertEquals("next-page", page.cursor)
    }

    @Test
    fun `instance sub path is preserved`() {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"name":"Sink","authMethod":"site-token","userEmail":"root@example.com"}"""),
        )

        val api = factory.create(server.url("/sink/").toString(), "token")
        val verify = kotlinx.coroutines.runBlocking { api.verify() }

        assertEquals("/sink/api/verify", server.takeRequest().path)
        assertEquals("root@example.com", verify.userEmail)
    }

    @Test
    fun `create payload omits empty optional fields`() {
        server.enqueue(
            MockResponse().setResponseCode(201).setHeader("Content-Type", "application/json")
                .setBody("""{"link":{"slug":"abc","url":"https://example.com"},"shortLink":"https://s.example/abc"}"""),
        )

        val api = factory.create(server.url("/").toString(), "token")
        kotlinx.coroutines.runBlocking {
            api.createLink(CreateLinkPayload(url = "https://example.com"))
        }

        val body = Json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
        assertEquals("https://example.com", body["url"].toString().trim('"'))
        assertFalse(body.containsKey("slug"))
        assertFalse(body.containsKey("comment"))
        assertFalse(body.containsKey("expiration"))
        assertFalse(body.containsKey("tags"))
    }

    @Test
    fun `link counters request sends all ids`() {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(
                """{"data":[{"id":"a","visits":3,"visitors":2,"referers":1}]}""",
            ),
        )

        val api = factory.create(server.url("/").toString(), "token")
        val counters = kotlinx.coroutines.runBlocking { api.linkCounters("a,b").data.orEmpty() }

        val request = server.takeRequest()
        assertEquals("/api/stats/counters", request.requestUrl?.encodedPath)
        assertEquals("a,b", request.requestUrl?.queryParameter("id"))
        assertEquals(3L, counters.single().visits)
        assertEquals(2L, counters.single().visitors)
        assertEquals(1L, counters.single().referers)
    }

    @Test
    fun `dashboard html request keeps an explicit accept header`() {
        val html = """<script>window.__NUXT__={};window.__NUXT__.config={public:{slugDefaultLength:"8"}}</script>"""
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "text/html").setBody(html),
        )

        val api = factory.create(server.url("/").toString(), "token")
        val body = kotlinx.coroutines.runBlocking { api.dashboardHtml().use { it.string() } }

        assertEquals(html, body)
        val request = server.takeRequest()
        assertEquals("/dashboard", request.path)
        assertEquals("text/html", request.getHeader("Accept"))
        assertEquals("Bearer token", request.getHeader("Authorization"))
    }

    @Test
    fun `normalizeBaseUrl adds scheme and trailing slash`() {
        assertEquals("https://sink.example.com/", SinkApiFactory.normalizeBaseUrl("sink.example.com"))
        assertEquals("https://sink.example.com/", SinkApiFactory.normalizeBaseUrl(" https://sink.example.com "))
        assertEquals("https://example.com/sink/", SinkApiFactory.normalizeBaseUrl("https://example.com/sink"))
        assertEquals("http://192.168.1.10:8787/", SinkApiFactory.normalizeBaseUrl("http://192.168.1.10:8787"))
        assertNull(SinkApiFactory.normalizeBaseUrl("   "))
        assertNull(SinkApiFactory.normalizeBaseUrl("ftp://example.com"))
    }

    @Test
    fun `normalizeBaseUrl drops query and fragment`() {
        assertEquals(
            "https://sink.example.com/",
            SinkApiFactory.normalizeBaseUrl("https://sink.example.com/?foo=bar#top"),
        )
    }

    @Test
    fun `hostOf returns hostname only`() {
        assertEquals("sink.example.com", SinkApiFactory.hostOf("https://sink.example.com/"))
        assertEquals("192.168.1.10", SinkApiFactory.hostOf("http://192.168.1.10:8787/"))
    }

    @Test
    fun `countLinks passes filters and parses integer and string counts`() {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"count":"42"}"""),
        )

        val api = factory.create(server.url("/").toString(), "token")
        val response = kotlinx.coroutines.runBlocking {
            api.countLinks(status = "expired", tag = "docs")
        }

        val request = server.takeRequest()
        assertEquals("/api/link/count", request.requestUrl?.encodedPath)
        assertEquals("expired", request.requestUrl?.queryParameter("status"))
        assertEquals("docs", request.requestUrl?.queryParameter("tag"))
        assertEquals(42, response.count)
    }

    @Test
    fun `stats endpoints parse numeric and string WAE rows`() {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"visits":"120","visitors":"45","referers":"8"}]}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"time":"2026-06-15","visits":"60","visitors":20}]}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"weekday":"1","hour":"14","visits":"10","visitors":"5"}]}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"name":"US","count":"33"}]}"""),
        )

        val api = factory.create(server.url("/").toString(), "token")
        kotlinx.coroutines.runBlocking {
            val c = api.statsCounters(startAt = 100L, endAt = 200L).data.orEmpty().single()
            assertEquals(120L, c.visits)
            assertEquals(45L, c.visitors)
            assertEquals(8L, c.referers)

            val v = api.statsViews(unit = "day", clientTimezone = "UTC", startAt = 100L, endAt = 200L).data.orEmpty().single()
            assertEquals("2026-06-15", v.time)
            assertEquals(60L, v.visits)
            assertEquals(20L, v.visitors)

            val h = api.statsHeatmap(clientTimezone = "UTC", startAt = 100L, endAt = 200L).data.orEmpty().single()
            assertEquals(1, h.weekday)
            assertEquals(14, h.hour)
            assertEquals(10L, h.visits)

            val m = api.statsMetrics(type = "country", limit = 50).data.orEmpty().single()
            assertEquals("US", m.name)
            assertEquals(33L, m.count)
        }
    }

    @Test
    fun `realtime events and locations parse COLO and coordinates`() {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody(
                    """[{"id":"ev1","slug":"demo","os":"Android","browser":"Chrome","country":"CN","city":"Shanghai","COLO":"HKG","latitude":"31.23","longitude":"121.47","timestamp":"1700000000"}]""",
                ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"city":"Shanghai","latitude":31.23,"longitude":121.47,"count":"9"}]}"""),
        )

        val api = factory.create(server.url("/").toString(), "token")
        kotlinx.coroutines.runBlocking {
            val ev = api.realtimeEvents(limit = 50, slug = "demo").single()
            assertEquals("ev1", ev.id)
            assertEquals("HKG", ev.colo)
            assertEquals(1700000000L, ev.timestamp)

            val loc = api.realtimeLocations().data.orEmpty().single()
            assertEquals("Shanghai", loc.city)
            assertEquals(9L, loc.count)
        }
    }

    @Test
    fun `checkLinks sends request body and parses results`() {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody(
                    """{"results":[{"slug":"ok1","url":"https://example.com","status":200,"ok":true,"duration":120,"checkedAt":"2026-06-15T00:00:00Z"},{"slug":"bad1","url":"https://bad.invalid","status":404,"ok":false,"error":"Not Found","duration":85,"checkedAt":"2026-06-15T00:00:01Z"}],"cursor":"c2","list_complete":false}""",
                ),
        )

        val api = factory.create(server.url("/").toString(), "token")
        val response = kotlinx.coroutines.runBlocking {
            api.checkLinks(cool.sink.mobile.data.LinkCheckRequest(cursor = "c1", limit = 6, timeout = 8))
        }

        val req = server.takeRequest()
        assertEquals("/api/link/check", req.requestUrl?.encodedPath)
        val reqBody = Json.parseToJsonElement(req.body.readUtf8()).jsonObject
        assertEquals("c1", reqBody["cursor"]?.toString()?.trim('"'))
        assertEquals("6", reqBody["limit"]?.toString())
        assertEquals("8", reqBody["timeout"]?.toString())
        assertEquals(2, response.results.size)
        assertFalse(response.listComplete)
        assertEquals("c2", response.cursor)
    }

    @Test
    fun `migrate endpoints parse export, import, backup, and migration status`() {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"version":"1.0","count":1,"links":[{"slug":"a","url":"https://a.example"}],"list_complete":true}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"success":1,"skipped":0,"failed":0,"successItems":[{"index":0,"slug":"a","url":"https://a.example"}]}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "text/csv")
                .setBody("slug,url,viewer,views,referer\na,https://a.example,1,2,1\n"),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"success":true,"message":"Backup completed successfully"}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"completed":true,"marker":{"version":1,"completedAt":"2026-06-15T00:00:00Z","scanned":10,"inserted":9,"skipped":1,"expired":0}}"""),
        )

        val api = factory.create(server.url("/").toString(), "token")
        kotlinx.coroutines.runBlocking {
            val exported = api.exportLinks(status = "all")
            assertEquals(1, exported.links.size)
            server.takeRequest()

            val imported = api.importLinks(cool.sink.mobile.data.ImportLinksPayload(version = "1.0", links = exported.links))
            assertEquals(1, imported.success)
            val importBody = Json.parseToJsonElement(server.takeRequest().body.readUtf8()).jsonObject
            assertEquals("1.0", importBody["version"]?.jsonPrimitive?.content)

            val csv = api.exportAccessStats(startAt = 100L, endAt = 200L).use { it.string() }
            assertTrue(csv.startsWith("slug,url"))
            server.takeRequest()

            val backup = api.backup()
            assertTrue(backup.success)
            server.takeRequest()

            val migration = api.migrationStatus()
            assertTrue(migration.completed)
            assertEquals(10, migration.marker?.scanned)
        }
    }

    @Test
    fun `WAE endpoints tolerate null, NaN, empty string, and decimal values`() {
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"visits":null,"visitors":"NaN","referers":"12.6"}]}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"time":"2026-06-15","visits":"","visitors":4.2}]}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"weekday":"3","hour":"9","visits":null,"visitors":"NaN"}]}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"name":"","count":15.0}]}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""[{"id":"ev1","slug":"demo","latitude":null,"longitude":"NaN","timestamp":"1700000000"}]"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json")
                .setBody("""{"data":[{"city":"Tokyo","latitude":"35.68","longitude":"NaN","count":7.0}]}"""),
        )

        val api = factory.create(server.url("/").toString(), "token")
        kotlinx.coroutines.runBlocking {
            val c = api.statsCounters().data.orEmpty().single()
            assertEquals(0L, c.visits)
            assertEquals(0L, c.visitors)
            assertEquals(13L, c.referers)

            val v = api.statsViews(unit = "day", clientTimezone = "UTC").data.orEmpty().single()
            assertEquals(0L, v.visits)
            assertEquals(4L, v.visitors)

            val h = api.statsHeatmap(clientTimezone = "UTC").data.orEmpty().single()
            assertEquals(3, h.weekday)
            assertEquals(9, h.hour)
            assertEquals(0L, h.visits)
            assertEquals(0L, h.visitors)

            val m = api.statsMetrics(type = "referer").data.orEmpty().single()
            assertEquals(15L, m.count)

            val ev = api.realtimeEvents().single()
            assertNull(ev.latitude)
            assertNull(ev.longitude)
            assertEquals(1700000000L, ev.timestamp)

            val loc = api.realtimeLocations().data.orEmpty().single()
            assertEquals(35.68, loc.latitude, 0.001)
            assertEquals(0.0, loc.longitude, 0.001)
            assertEquals(7L, loc.count)
        }
    }
}
