package cool.sink.mobile

import cool.sink.mobile.data.LinkCheckResult
import cool.sink.mobile.ui.vm.LinkCheckTab
import cool.sink.mobile.ui.vm.abnormalStatusCounts
import cool.sink.mobile.ui.vm.filterCheckResults
import org.junit.Assert.assertEquals
import org.junit.Test

class LinkCheckUtilsTest {

    private val sample = listOf(
        LinkCheckResult(slug = "a", url = "https://a.example", status = 200, ok = true),
        LinkCheckResult(slug = "b", url = "https://b.example", status = 404, ok = false),
        LinkCheckResult(slug = "c", url = "https://c.example", status = 0, ok = false, error = "timeout"),
        LinkCheckResult(slug = "d", url = "https://d.example", status = 404, ok = false),
    )

    @Test
    fun `abnormal status groups are sorted by status code`() {
        val groups = abnormalStatusCounts(sample)
        assertEquals(2, groups.size)
        assertEquals(0, groups[0].code)
        assertEquals(1, groups[0].count)
        assertEquals(404, groups[1].code)
        assertEquals(2, groups[1].count)
    }

    @Test
    fun `filterCheckResults filters abnormal, specific status, and all`() {
        assertEquals(listOf("b", "c", "d"), filterCheckResults(sample, LinkCheckTab.Abnormal).map { it.slug })
        assertEquals(listOf("b", "d"), filterCheckResults(sample, LinkCheckTab.Status(404)).map { it.slug })
        assertEquals(listOf("a", "b", "c", "d"), filterCheckResults(sample, LinkCheckTab.All).map { it.slug })
    }
}
