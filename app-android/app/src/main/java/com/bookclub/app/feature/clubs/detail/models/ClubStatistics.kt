package com.bookclub.app.feature.clubs.detail.models

import com.bookclub.app.feature.clubs.models.APIClubReading
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object ClubStatistics {
    fun pages(readings: List<APIClubReading>): Long = readings.filter { it.outcome != "withdrawn" }.sumOf { it.trackedPages ?: 0L }
    fun days(createdAt: String?): Int {
        val created = createdAt?.let { runCatching { Instant.parse(it).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull() } ?: return 1
        return maxOf(1, ChronoUnit.DAYS.between(created, LocalDate.now()).toInt() + 1)
    }
}
