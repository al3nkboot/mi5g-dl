package com.mvrk.vrka

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class DownloadDayEntry(
    val timestampMillis: Long,
    val bytes: Long?,
)

internal data class WeeklyDayStat(
    val date: LocalDate,
    val downloadCount: Int,
    val totalBytes: Long?,
)

internal data class WeeklyStats(
    val days: List<WeeklyDayStat>,
    val totalDownloads: Int,
    val totalBytes: Long?,
)

internal object WeeklyStatsPolicy {
    const val DAY_COUNT = 7

    fun windowStartMillis(nowMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val today = dateOf(nowMillis, zone)
        return today.minusDays((DAY_COUNT - 1).toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun summarize(
        entries: List<DownloadDayEntry>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): WeeklyStats {
        val today = dateOf(nowMillis, zone)
        val dates = (DAY_COUNT - 1 downTo 0).map { today.minusDays(it.toLong()) }
        val window = dates.toSet()
        val inWindow = entries.filter { dateOf(it.timestampMillis, zone) in window }
        val byDate = inWindow.groupBy { dateOf(it.timestampMillis, zone) }
        val days = dates.map { date ->
            val dayEntries = byDate[date].orEmpty()
            WeeklyDayStat(
                date = date,
                downloadCount = dayEntries.size,
                totalBytes = sumKnownBytes(dayEntries),
            )
        }
        return WeeklyStats(
            days = days,
            totalDownloads = inWindow.size,
            totalBytes = sumKnownBytes(inWindow),
        )
    }

    private fun dateOf(millis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    private fun sumKnownBytes(entries: List<DownloadDayEntry>): Long? {
        if (entries.isEmpty()) return null
        if (entries.any { it.bytes == null }) return null
        return entries.sumOf { it.bytes ?: 0L }
    }
}
