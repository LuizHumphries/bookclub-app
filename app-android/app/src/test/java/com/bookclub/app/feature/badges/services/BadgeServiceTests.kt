package com.bookclub.app.feature.badges.services

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepositoryTestBase
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test

class BadgeServiceTests : ProductRepositoryTestBase() {
    @Test
    fun theProductionDecoderRejectsAnOmittedSeenAtInsteadOfInventingAnUnseenAward() {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"id":"first_book_added","family":"first_events","title":"First book","description":"Added a book","threshold":null,"earnedAt":"2026-10-25T12:00:00Z"}],"families":[]}"""
        ).build())
        val service = BadgeService(ApiClient(server.url("/"), OkHttpClient(), credentials))

        val error = assertThrows(ApiCallException::class.java) { runBlocking { service.getBadges() } }

        assertTrue(error.failure is ApiFailure.UnexpectedBody)
        assertEquals("/v1/badges", server.takeRequest().url.encodedPath)
    }

    @Test
    fun acceptsAnExplicitNullAndSendsTheSeenAcknowledgementsOriginalMutationIdentity() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"id":"first_book_added","family":"first_events","title":"First book","description":"Added a book","threshold":null,"earnedAt":"2026-10-25T12:00:00Z","seenAt":null}],"families":[]}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"id":"first_book_added","seenAt":"2026-10-26T15:00:00Z"}"""
        ).build())
        val service = BadgeService(ApiClient(server.url("/"), OkHttpClient(), credentials))
        val projection = service.getBadges()
        assertNull(projection.items.single().seenAt)
        val receipt = service.markBadgeSeen("first_book_added", "10000000-0000-4000-8000-000000000002")
        assertEquals("2026-10-26T15:00:00Z", receipt.seenAt)
        server.takeRequest()
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/badges/first_book_added/seen", request.url.encodedPath)
        assertEquals(
            """{"clientMutationId":"10000000-0000-4000-8000-000000000002"}""".let { Json.parseToJsonElement(it).jsonObject },
            Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject,
        )
    }
}
