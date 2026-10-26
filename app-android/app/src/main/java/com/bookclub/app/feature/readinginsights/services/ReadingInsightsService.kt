package com.bookclub.app.feature.readinginsights.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.feature.readinginsights.models.AdvancedStatsSnapshot
import com.bookclub.app.feature.readinginsights.models.ReadingInsightsRange
import com.bookclub.app.feature.readinginsights.models.RetrospectivaSnapshot
import com.bookclub.app.feature.readinginsights.models.UnlockedRetrospectivaYears

interface ReadingInsightsFetching {
    suspend fun getAdvancedStats(range: ReadingInsightsRange?): AdvancedStatsSnapshot
    suspend fun getRetrospectiva(year: Int): RetrospectivaSnapshot
    suspend fun getUnlockedYears(): UnlockedRetrospectivaYears
}

/** The typed owner of Stats, one explicitly opened Retrospectiva year, and unlocked years. */
class ReadingInsightsService(private val client: ApiClient) : ReadingInsightsFetching {
    override suspend fun getAdvancedStats(range: ReadingInsightsRange?): AdvancedStatsSnapshot =
        client.executeDecoded(
            operation = OperationId.GET_ADVANCED_STATS,
            queryParameters = range?.let { listOf("from" to it.from, "to" to it.to) } ?: emptyList(),
        )

    override suspend fun getRetrospectiva(year: Int): RetrospectivaSnapshot = client.executeDecoded(
        operation = OperationId.GET_RETROSPECTIVA,
        queryParameters = listOf("year" to year.toString()),
    )

    override suspend fun getUnlockedYears(): UnlockedRetrospectivaYears = client.executeDecoded(
        operation = OperationId.LIST_UNLOCKED_RETROSPECTIVA_YEARS,
    )
}

