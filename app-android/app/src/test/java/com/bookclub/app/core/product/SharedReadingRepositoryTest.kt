package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.library.models.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import java.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import mockwebserver3.*
import org.junit.Assert.*
import org.junit.Test

class SharedReadingRepositoryTest : ProductRepositoryTestBase() {
    @Test
    fun aggregatesTwoPagesOfPollsAndRounds() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(pollPage(1, true, "poll-1")).build())
        server.enqueue(MockResponse.Builder().code(200).body(pollPage(2, false, "poll-2")).build())
        assertEquals(
            listOf("poll-1", "poll-2"),
            repository.listSharedReadingPolls("club-1").map(SharedReadingPoll::id),
        )

        server.enqueue(MockResponse.Builder().code(200).body(roundPage(1, true, "round-1")).build())
        server.enqueue(MockResponse.Builder().code(200).body(roundPage(2, false, "round-2")).build())
        assertEquals(
            listOf("round-1", "round-2"),
            repository.listSharedReadingRounds("club-1").map(SharedReadingRound::id),
        )
    }

    @Test
    fun startsExistingScheduledRoundWithOnlyItsMutationIdAndPreservesServerRejection() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(409)
                .body("{\"code\":\"SHARED_READING_ROUND_SCHEDULED\",\"message\":\"The Shared Reading Round is scheduled to start later.\"}")
                .build()
        )

        val error = assertThrows(ApiCallException::class.java) {
            runBlocking {
                repository.startSharedReadingRound(
                    clubId = "club-1",
                    roundId = "round-1",
                    mutationId = "shared-round-start-1",
                )
            }
        }

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals(
            "/v1/clubs/club-1/shared-reading-rounds/round-1/start",
            request.url.encodedPath,
        )
        assertEquals("{\"clientMutationId\":\"shared-round-start-1\"}", request.body?.utf8())
        val failure = error.failure as ApiFailure.UnexpectedStatus
        assertEquals("SHARED_READING_ROUND_SCHEDULED", failure.code?.rawValue)
        assertEquals("The Shared Reading Round is scheduled to start later.", failure.serverMessage)
    }
}
