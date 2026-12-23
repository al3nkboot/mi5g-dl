package com.mvrk.vrka

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeeklyStatsPolicyTest {

    private val zone: ZoneId = ZoneId.of("UTC")
    private val today: LocalDate = LocalDate.of(2026, 12, 22)
    private val now: Long = today.atStartOfDay(zone).toInstant().toEpochMilli()
    private val day: Long = 24L * 60L * 60L * 1000L

    @Test
    fun entriesAreGroupedIntoTheLastSevenLocalDays() {
        val stats = WeeklyStatsPolicy.summarize(
            entries = listOf(
                DownloadDayEntry(now, 100L),
                DownloadDayEntry(now + 1_000L, 50L),
                DownloadDayEntry(now - day, null),
                DownloadDayEntry(now - 10 * day, 999L),
            ),
            nowMillis = now,
            zone = zone,
        )

        assertEquals(7, stats.days.size)
        assertEquals(today.minusDays(6), stats.days.first().date)
        assertEquals(today, stats.days.last().date)
        assertEquals(2, stats.days.last().downloadCount)
        assertEquals(150L, stats.days.last().totalBytes)
        assertEquals(1, stats.days[5].downloadCount)
        assertNull(stats.days[5].totalBytes)
        assertEquals(3, stats.totalDownloads)
        assertNull(stats.totalBytes)
    }

    @Test
    fun emptyWindowHasNoFabricatedByteTotal() {
        val stats = WeeklyStatsPolicy.summarize(emptyList(), now, zone)

        assertEquals(7, stats.days.size)
        assertEquals(0, stats.totalDownloads)
        assertNull(stats.totalBytes)
        stats.days.forEach { day ->
            assertEquals(0, day.downloadCount)
            assertNull(day.totalBytes)
        }
    }

    @Test
    fun windowStartsAtTheBeginningOfTheOldestDay() {
        assertEquals(
            today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli(),
            WeeklyStatsPolicy.windowStartMillis(now, zone),
        )
    }
}
