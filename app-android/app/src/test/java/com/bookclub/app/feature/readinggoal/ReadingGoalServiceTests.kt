package com.bookclub.app.feature.readinggoal

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.feature.readinggoal.services.ReadingGoalService
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingGoalServiceTests : ProductRepositoryTestBase() {
    private val service by lazy { ReadingGoalService(ApiClient(server.url("/"), OkHttpClient(), credentials)) }

    @Test
    fun readingGoalRequestsUseYearPagingAndTargetBooksContract() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body("""{"year":2026,"targetBooks":24}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("""{"year":2026,"targetBooks":24}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("""{"year":2026,"targetBooks":24}""").build())

        server.enqueue(MockResponse.Builder().code(200).body("""{"year":2026,"targetBooks":24,"goalBooks":[{"userBookId":"u1","bookId":"b1","title":"A","finishedInGoalYear":true}]}""").build())
        assertEquals(24, service.getGoal(2026).targetBooks)
        assertEquals(24, service.getGoal(2026, page = 2).targetBooks)
        assertEquals(24, service.putGoal(2026, targetBooks = 24).targetBooks)
        val selectedBook = service.putGoal(2026, targetBooks = 24, selectedBookIds = listOf("u1")).goalBooks.orEmpty().single()
        assertEquals("u1", selectedBook.userBookId)
        assertEquals(true, selectedBook.finishedInGoalYear)

        val firstPage = server.takeRequest()
        assertEquals("GET", firstPage.method)
        assertEquals("/v1/reading-goals/2026", firstPage.url.encodedPath)
        assertNull(firstPage.url.query)

        val nextPage = server.takeRequest()
        assertEquals("GET", nextPage.method)
        assertEquals("/v1/reading-goals/2026", nextPage.url.encodedPath)
        assertEquals("page=2", nextPage.url.query)

        val put = server.takeRequest()
        assertEquals("PUT", put.method)
        assertEquals("/v1/reading-goals/2026", put.url.encodedPath)
        val body = Json.parseToJsonElement(requireNotNull(put.body).utf8()).jsonObject
        assertEquals(setOf("targetBooks"), body.keys)
        assertEquals(24, body.getValue("targetBooks").jsonPrimitive.content.toInt())
        val selectedBody = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(setOf("selectedBookIds"), selectedBody.keys)
        assertEquals("u1", selectedBody.getValue("selectedBookIds").jsonArray.single().jsonPrimitive.content)
    }

}
