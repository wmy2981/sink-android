package cool.sink.mobile

import cool.sink.mobile.data.MetricItem
import cool.sink.mobile.util.DateRangePreset
import cool.sink.mobile.util.RealtimeWindow
import cool.sink.mobile.util.chooseViewUnit
import cool.sink.mobile.util.computeDateRange
import cool.sink.mobile.util.computeMetricPercentages
import cool.sink.mobile.util.computeRealtimeRange
import cool.sink.mobile.util.formatBucketLabel
import cool.sink.mobile.util.formatCompactNumber
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsUtilsTest {

    @Test
    fun `chooseViewUnit matches upstream thresholds`() {
        assertEquals("minute", chooseViewUnit(1000L, 4600L))
        assertEquals("hour", chooseViewUnit(1000L, 1000L + 3601L))
        assertEquals("hour", chooseViewUnit(1000L, 1000L + 86_400L))
        assertEquals("day", chooseViewUnit(1000L, 1000L + 86_401L))
    }

    @Test
    fun `computeDateRange produces expected spans`() {
        val now = Instant.parse("2026-06-15T12:30:00Z")
        val (start24, end24) = computeDateRange(DateRangePreset.LAST_24H, ZoneOffset.UTC, Locale.US, now)
        assertEquals(86_400L, end24 - start24)

        val (startToday, endToday) = computeDateRange(DateRangePreset.TODAY, ZoneOffset.UTC, Locale.US, now)
        assertEquals(12 * 3600L + 30 * 60L, endToday - startToday)

        val (start7d, end7d) = computeDateRange(DateRangePreset.LAST_7D, ZoneOffset.UTC, Locale.US, now)
        assertEquals(7 * 86_400L, end7d - start7d)
    }

    @Test
    fun `computeRealtimeRange produces expected window`() {
        val now = Instant.parse("2026-06-15T12:30:00Z")
        val (s5m, e5m) = computeRealtimeRange(RealtimeWindow.LAST_5M, ZoneOffset.UTC, now)
        assertEquals(300L, e5m - s5m)
    }

    @Test
    fun `metric percentages and compact numbers format cleanly`() {
        val items = listOf(
            MetricItem("US", 75),
            MetricItem("CN", 25),
        )
        val percentages = computeMetricPercentages(items)
        assertEquals(75, percentages[0].percent)
        assertEquals(25, percentages[1].percent)
        assertTrue(computeMetricPercentages(emptyList()).isEmpty())

        assertEquals("999", formatCompactNumber(999))
        assertEquals("1K", formatCompactNumber(1_000))
        assertEquals("1.5K", formatCompactNumber(1_500))
        assertEquals("2M", formatCompactNumber(2_000_000))
    }

    @Test
    fun `bucket labels format minute hour and day`() {
        assertEquals("14:05", formatBucketLabel("2026-06-15 14:05", "minute"))
        assertEquals("06-15 09:00", formatBucketLabel("2026-06-15 9", "hour"))
        assertEquals("06-15", formatBucketLabel("2026-06-15", "day"))
    }
}
