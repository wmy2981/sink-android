package cool.sink.mobile.util

import cool.sink.mobile.data.MetricItem
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt

enum class DateRangePreset {
    TODAY,
    LAST_24H,
    THIS_WEEK,
    LAST_7D,
    THIS_MONTH,
    LAST_30D,
    LAST_90D,
}

enum class RealtimeWindow {
    LAST_5M,
    LAST_10M,
    LAST_30M,
    LAST_1H,
    LAST_6H,
    LAST_12H,
    LAST_24H,
    TODAY,
}

private const val ONE_HOUR_SECONDS = 3600L
private const val ONE_DAY_SECONDS = 86_400L

fun computeDateRange(
    preset: DateRangePreset,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
    now: Instant = Instant.now(),
): Pair<Long, Long> {
    val zonedNow = now.atZone(zone)
    val endAt = zonedNow.toEpochSecond()
    val startAt = when (preset) {
        DateRangePreset.TODAY -> zonedNow.toLocalDate().atStartOfDay(zone).toEpochSecond()
        DateRangePreset.LAST_24H -> zonedNow.minusHours(24).toEpochSecond()
        DateRangePreset.THIS_WEEK -> {
            val firstDayOfWeek = WeekFields.of(locale).firstDayOfWeek
            zonedNow.toLocalDate().with(firstDayOfWeek).atStartOfDay(zone).toEpochSecond()
        }
        DateRangePreset.LAST_7D -> zonedNow.minusDays(7).toEpochSecond()
        DateRangePreset.THIS_MONTH -> zonedNow.toLocalDate().withDayOfMonth(1).atStartOfDay(zone).toEpochSecond()
        DateRangePreset.LAST_30D -> zonedNow.minusDays(30).toEpochSecond()
        DateRangePreset.LAST_90D -> zonedNow.minusDays(90).toEpochSecond()
    }
    return startAt to endAt
}

fun computeRealtimeRange(
    window: RealtimeWindow,
    zone: ZoneId = ZoneId.systemDefault(),
    now: Instant = Instant.now(),
): Pair<Long, Long> {
    val zonedNow = now.atZone(zone)
    val endAt = zonedNow.toEpochSecond()
    val startAt = when (window) {
        RealtimeWindow.LAST_5M -> zonedNow.minusMinutes(5).toEpochSecond()
        RealtimeWindow.LAST_10M -> zonedNow.minusMinutes(10).toEpochSecond()
        RealtimeWindow.LAST_30M -> zonedNow.minusMinutes(30).toEpochSecond()
        RealtimeWindow.LAST_1H -> zonedNow.minusHours(1).toEpochSecond()
        RealtimeWindow.LAST_6H -> zonedNow.minusHours(6).toEpochSecond()
        RealtimeWindow.LAST_12H -> zonedNow.minusHours(12).toEpochSecond()
        RealtimeWindow.LAST_24H -> zonedNow.minusHours(24).toEpochSecond()
        RealtimeWindow.TODAY -> zonedNow.toLocalDate().atStartOfDay(zone).toEpochSecond()
    }
    return startAt to endAt
}

fun chooseViewUnit(startAt: Long, endAt: Long): String {
    val span = endAt - startAt
    return when {
        startAt > 0 && endAt > 0 && span <= ONE_HOUR_SECONDS -> "minute"
        startAt > 0 && endAt > 0 && span <= ONE_DAY_SECONDS -> "hour"
        else -> "day"
    }
}

fun endOfLocalDayEpochSeconds(utcMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(utcMillis)
        .atZone(ZoneId.of("UTC"))
        .toLocalDate()
        .plusDays(1)
        .atStartOfDay(zone)
        .toEpochSecond() - 1

fun startOfLocalDayEpochSeconds(utcMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
    Instant.ofEpochMilli(utcMillis)
        .atZone(ZoneId.of("UTC"))
        .toLocalDate()
        .atStartOfDay(zone)
        .toEpochSecond()

data class MetricWithPercent(
    val name: String,
    val count: Long,
    val percent: Int,
)

fun computeMetricPercentages(items: List<MetricItem>): List<MetricWithPercent> {
    val total = items.sumOf { it.count }.coerceAtLeast(0L)
    if (total == 0L) {
        return items.map { MetricWithPercent(it.name, it.count, 0) }
    }
    return items.map { item ->
        val percent = ((item.count.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        MetricWithPercent(name = item.name, count = item.count, percent = percent)
    }
}

fun formatCompactNumber(value: Long): String = when {
    value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000.0).let {
        if (it.endsWith(".0M")) it.removeSuffix(".0M") + "M" else it
    }
    value >= 1_000 -> String.format(Locale.US, "%.1fK", value / 1_000.0).let {
        if (it.endsWith(".0K")) it.removeSuffix(".0K") + "K" else it
    }
    else -> value.toString()
}

private val minuteFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val hourFormatter = DateTimeFormatter.ofPattern("MM-dd HH:00")
private val dayFormatter = DateTimeFormatter.ofPattern("MM-dd")

fun formatBucketLabel(rawTime: String, unit: String): String {
    if (rawTime.isBlank()) return ""
    return runCatching {
        when (unit) {
            "minute" -> {
                val normalized = if (rawTime.contains(' ')) rawTime.replace(' ', 'T') else rawTime
                val dt = LocalDateTime.parse(normalized, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"))
                dt.format(minuteFormatter)
            }
            "hour" -> {
                val parts = rawTime.split(' ')
                if (parts.size == 2) {
                    val date = LocalDate.parse(parts[0])
                    val hour = parts[1].padStart(2, '0')
                    "${date.format(dayFormatter)} $hour:00"
                } else {
                    rawTime
                }
            }
            else -> LocalDate.parse(rawTime).format(dayFormatter)
        }
    }.getOrDefault(rawTime)
}
