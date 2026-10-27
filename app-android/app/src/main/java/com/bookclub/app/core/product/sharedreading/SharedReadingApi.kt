package com.bookclub.app.core.product.sharedreading

import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.ProductRepository.Companion.mutationId
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.userbook.*

interface SharedReadingApi {
    suspend fun listSharedReadingRounds(clubId: String, pageLimit: Int = MAX_PAGES): List<SharedReadingRound>

    suspend fun listSharedReadingPolls(clubId: String, pageLimit: Int = MAX_PAGES): List<SharedReadingPoll>

    suspend fun getSharedReadingPoll(clubId: String, pollId: String): SharedReadingPoll

    suspend fun createSharedReadingPoll(
        clubId: String,
        clubBookIds: List<String>,
        mutationId: String = mutationId(),
    ): SharedReadingPoll

    suspend fun castSharedReadingPollVote(
        clubId: String,
        pollId: String,
        clubBookId: String,
        mutationId: String = mutationId(),
    ): SharedReadingPoll

    suspend fun cancelSharedReadingPoll(
        clubId: String,
        pollId: String,
        mutationId: String = mutationId(),
    ): Unit

    suspend fun createSharedReadingRound(
        clubId: String,
        clubBookId: String,
        startsAt: String? = null,
        durationDays: Int? = null,
        mutationId: String = mutationId(),
    ): SharedReadingRound

    suspend fun getSharedReadingRound(clubId: String, roundId: String): SharedReadingRound

    suspend fun patchSharedReadingRound(
        clubId: String,
        roundId: String,
        clubBookId: String? = null,
        startsAt: String? = null,
        durationDays: Int? = null,
        mutationId: String = mutationId(),
    ): SharedReadingRound

    suspend fun mutateSharedReadingRound(
        clubId: String,
        roundId: String,
        operation: OperationId,
        mutationId: String = mutationId(),
    ): SharedReadingRound

    suspend fun cancelSharedReadingRound(clubId: String, roundId: String, mutationId: String = mutationId()): Unit

    suspend fun startSharedReadingRound(clubId: String, roundId: String, mutationId: String = mutationId()): SharedReadingRound

    suspend fun finalizeSharedReadingRound(clubId: String, roundId: String, mutationId: String = mutationId()): SharedReadingRound

    suspend fun extendSharedReadingRound(clubId: String, roundId: String, days: Int, mutationId: String = mutationId()): SharedReadingRound
}
