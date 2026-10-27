package com.bookclub.app.core.product.sharedreading

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.product.ProductPaginationException
import com.bookclub.app.core.product.ProductPaging
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.mutationBody
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal class SharedReadingRepository(
    private val client: ApiClient,
    private val paging: ProductPaging,
) : SharedReadingApi {
    override suspend fun listSharedReadingRounds(clubId: String, pageLimit: Int): List<SharedReadingRound> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val rounds = mutableListOf<SharedReadingRound>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: SharedReadingRoundsResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_SHARED_READING_ROUNDS,
                pathParameters = mapOf("clubId" to clubId),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listSharedReadingRounds returned page ${response.page}; expected $page")
            }
            paging.validatePageProgress(
                "listSharedReadingRounds",
                page,
                response.rounds,
                seenItemIdentities,
                SharedReadingRound::id,
            )
            rounds += response.rounds
            if (response.hasNextPage && response.rounds.isEmpty()) {
                throw ProductPaginationException("listSharedReadingRounds returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listSharedReadingRounds exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return rounds
    }

    override suspend fun listSharedReadingPolls(clubId: String, pageLimit: Int): List<SharedReadingPoll> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val polls = mutableListOf<SharedReadingPoll>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: SharedReadingPollsResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_SHARED_READING_POLLS,
                pathParameters = mapOf("clubId" to clubId),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listSharedReadingPolls returned page ${response.page}; expected $page")
            }
            paging.validatePageProgress("listSharedReadingPolls", page, response.polls, seenItemIdentities, SharedReadingPoll::id)
            polls += response.polls
            if (response.hasNextPage && response.polls.isEmpty()) {
                throw ProductPaginationException("listSharedReadingPolls returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listSharedReadingPolls exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return polls
    }

    override suspend fun getSharedReadingPoll(clubId: String, pollId: String): SharedReadingPoll =
        client.executeDecoded(
            OperationId.GET_SHARED_READING_POLL,
            pathParameters = mapOf("clubId" to clubId, "pollId" to pollId),
        )

    override suspend fun createSharedReadingPoll(
        clubId: String,
        clubBookIds: List<String>,
        mutationId: String,
    ): SharedReadingPoll {
        require(clubBookIds.size in 2..4 && clubBookIds.distinct().size == clubBookIds.size)
        return client.executeDecoded(
            OperationId.CREATE_SHARED_READING_POLL,
            pathParameters = mapOf("clubId" to clubId),
            jsonBody = buildJsonObject {
                put("clubBookIds", kotlinx.serialization.json.JsonArray(clubBookIds.map(::JsonPrimitive)))
                put("clientMutationId", mutationId)
            }.toString(),
        )
    }

    override suspend fun castSharedReadingPollVote(
        clubId: String,
        pollId: String,
        clubBookId: String,
        mutationId: String,
    ): SharedReadingPoll = client.executeDecoded(
        OperationId.CAST_SHARED_READING_POLL_VOTE,
        pathParameters = mapOf("clubId" to clubId, "pollId" to pollId),
        jsonBody = buildJsonObject {
            put("clubBookId", clubBookId)
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun cancelSharedReadingPoll(
        clubId: String,
        pollId: String,
        mutationId: String,
    ): Unit = client.executeEmpty(
        OperationId.CANCEL_SHARED_READING_POLL,
        pathParameters = mapOf("clubId" to clubId, "pollId" to pollId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun createSharedReadingRound(
        clubId: String,
        clubBookId: String,
        startsAt: String?,
        durationDays: Int?,
        mutationId: String,
    ): SharedReadingRound = client.executeDecoded(
        OperationId.CREATE_SHARED_READING_ROUND,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = buildJsonObject {
            put("clubBookId", clubBookId)
            startsAt?.let { put("startsAt", it) }
            durationDays?.let { put("durationDays", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun getSharedReadingRound(clubId: String, roundId: String): SharedReadingRound =
        client.executeDecoded(
            OperationId.GET_SHARED_READING_ROUND,
            pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
        )

    override suspend fun patchSharedReadingRound(
        clubId: String,
        roundId: String,
        clubBookId: String?,
        startsAt: String?,
        durationDays: Int?,
        mutationId: String,
    ): SharedReadingRound = client.executeDecoded(
        OperationId.PATCH_SHARED_READING_ROUND,
        pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
        jsonBody = buildJsonObject {
            clubBookId?.let { put("clubBookId", it) }
            startsAt?.let { put("startsAt", it) }
            durationDays?.let { put("durationDays", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    override suspend fun mutateSharedReadingRound(
        clubId: String,
        roundId: String,
        operation: OperationId,
        mutationId: String,
    ): SharedReadingRound = client.executeDecoded(
        operation,
        pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
        jsonBody = mutationBody(mutationId),
    )

    override suspend fun cancelSharedReadingRound(clubId: String, roundId: String, mutationId: String): Unit =
        client.executeEmpty(
            OperationId.CANCEL_SHARED_READING_ROUND,
            pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
            jsonBody = mutationBody(mutationId),
        )

    override suspend fun startSharedReadingRound(clubId: String, roundId: String, mutationId: String): SharedReadingRound =
        mutateSharedReadingRound(clubId, roundId, OperationId.START_SHARED_READING_ROUND, mutationId)

    override suspend fun finalizeSharedReadingRound(clubId: String, roundId: String, mutationId: String): SharedReadingRound =
        mutateSharedReadingRound(clubId, roundId, OperationId.FINALIZE_SHARED_READING_ROUND, mutationId)

    override suspend fun extendSharedReadingRound(clubId: String, roundId: String, days: Int, mutationId: String): SharedReadingRound =
        mutateSharedReadingRoundWithDays(clubId, roundId, OperationId.EXTEND_SHARED_READING_ROUND, days, mutationId)

    private suspend fun mutateSharedReadingRoundWithDays(clubId: String, roundId: String, operation: OperationId, days: Int, mutationId: String) =
        client.executeDecoded<SharedReadingRound>(
            operation,
            pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
            jsonBody = buildJsonObject { put("days", days); put("clientMutationId", mutationId) }.toString(),
        )
}
