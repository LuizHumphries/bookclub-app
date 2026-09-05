package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class ProductRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: ProductRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = ProductRepository(
            ApiClient(server.url("/"), OkHttpClient(), InMemoryCredentialStore()),
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun aggregatesTwoPagesOfInvitations() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":1,"hasNextPage":true,"invitations":[{"id":"inv-1","clubId":"club-1","createdAt":"2026-01-01T00:00:00Z","expiresAt":"2026-02-01T00:00:00Z"}]}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":2,"limit":1,"hasNextPage":false,"invitations":[{"id":"inv-2","clubId":"club-1","createdAt":"2026-01-02T00:00:00Z","expiresAt":"2026-02-02T00:00:00Z"}]}"""
        ).build())

        val result = repository.listInvitations("club-1")

        assertEquals(listOf("inv-1", "inv-2"), result.map(ClubInvitation::id))
        val firstRequest = server.takeRequest()
        val secondRequest = server.takeRequest()
        assertEquals("/v1/clubs/club-1/invitations", firstRequest.url.encodedPath)
        assertEquals("page=1&limit=100", firstRequest.url.query)
        assertEquals("page=2&limit=100", secondRequest.url.query)
    }

    @Test
    fun aggregatesBooksAndKeepsFinalPolicy() = runBlocking {
        val book = { id: String ->
            "{\"id\":\"$id\",\"clubId\":\"club-1\",\"state\":\"active\",\"book\":{\"id\":\"$id-book\"}}"
        }
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":1,"hasNextPage":true,"clubBooks":[${book("book-1")}],"policy":{"maxAvailableClubBooks":5,"availableClubBooks":4}}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":2,"limit":1,"hasNextPage":false,"clubBooks":[${book("book-2")}],"policy":{"maxAvailableClubBooks":5,"availableClubBooks":3}}"""
        ).build())

        val result = repository.listClubBooks("club-1")

        assertEquals(listOf("book-1", "book-2"), result.clubBooks.map(ClubBook::id))
        assertEquals(3, result.policy?.availableClubBooks)
    }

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
    fun pageTwoFailureDoesNotReturnPartialBooks(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":1,"hasNextPage":true,"clubBooks":[],"policy":null}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(500).body(
            """{"code":"INTERNAL_SERVER_ERROR","message":"failed"}"""
        ).build())

        assertThrows(ApiCallException::class.java) {
            runBlocking { repository.listClubBooks("club-1") }
        }
    }

    private fun pollPage(page: Int, hasNext: Boolean, id: String) =
        """{"page":$page,"limit":1,"hasNextPage":$hasNext,"polls":[{"id":"$id","clubId":"club-1","state":"closed","options":[{"clubBookId":"book-1","voteCount":1}],"totalVotes":1,"createdAt":"2026-01-01T00:00:00Z"}]}"""

    private fun roundPage(page: Int, hasNext: Boolean, id: String) =
        """{"page":$page,"limit":1,"hasNextPage":$hasNext,"rounds":[{"id":"$id","clubId":"club-1","clubBookId":"book-1","state":"finalized","startsAt":"2026-01-01T00:00:00Z","deadlineAt":"2026-02-01T00:00:00Z","durationDays":31}]}"""
}
