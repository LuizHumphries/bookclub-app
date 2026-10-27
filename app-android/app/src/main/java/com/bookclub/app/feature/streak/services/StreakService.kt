package com.bookclub.app.feature.streak.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.feature.streak.models.*

interface StreakFetching {
    suspend fun getStats(): ReadingStreakStats
    suspend fun getCalendar(from: CalendarDay, to: CalendarDay): ReadingCalendarResponse
}

class StreakService(private val client: ApiClient) : StreakFetching {
    override suspend fun getStats(): ReadingStreakStats = client.executeDecoded(OperationId.GET_READING_STATS)
    override suspend fun getCalendar(from: CalendarDay, to: CalendarDay): ReadingCalendarResponse =
        client.executeDecoded(OperationId.GET_READING_CALENDAR, queryParameters = listOf("from" to from.iso, "to" to to.iso))
}
