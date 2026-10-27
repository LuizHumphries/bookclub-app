package com.bookclub.app.feature.readinggoal.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.feature.readinggoal.models.PutReadingGoalRequest
import com.bookclub.app.feature.readinggoal.models.ReadingGoalSnapshot
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

public interface ReadingGoalFetching {
    suspend fun getGoal(year: Int, page: Int = 1): ReadingGoalSnapshot
    suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>? = null): ReadingGoalSnapshot
}

/** GET/PUT /v1/reading-goals/{year}; page is omitted for the first request like iOS. */
internal class ReadingGoalService(private val client: ApiClient) : ReadingGoalFetching {
    override suspend fun getGoal(year: Int, page: Int): ReadingGoalSnapshot = client.executeDecoded(
        operation = OperationId.GET_READING_GOAL,
        pathParameters = mapOf("year" to year.toString()),
        queryParameters = if (page > 1) listOf("page" to page.toString()) else emptyList(),
    )

    override suspend fun putGoal(year: Int, targetBooks: Int, selectedBookIds: List<String>?): ReadingGoalSnapshot = client.executeDecoded(
        operation = OperationId.PUT_READING_GOAL,
        pathParameters = mapOf("year" to year.toString()),
        jsonBody = Json.encodeToString(PutReadingGoalRequest(if (selectedBookIds == null) targetBooks else null, selectedBookIds)),
    )
}
