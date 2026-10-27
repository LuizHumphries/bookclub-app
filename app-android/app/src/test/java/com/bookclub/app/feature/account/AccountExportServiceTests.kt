package com.bookclub.app.feature.account

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AccountExportServiceTests : com.bookclub.app.core.product.ProductRepositoryTestBase() {
    @Test
    fun statusReadRestoresTheServerOwnedRequestAndCooldown(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"request":{"id":"10000000-0000-4000-8000-000000000001","format":"csv","status":"sent","requestedAt":"2026-10-21T10:00:00Z","nextAllowedAt":"2026-10-22T10:00:00Z","completedAt":"2026-10-21T10:00:02Z","failureCode":null}}"""
        ).build())

        val response = AccountExportService(com.bookclub.app.core.network.ApiClient(server.url("/"), okhttp3.OkHttpClient(), credentials)).getStatus()

        assertEquals("sent", response?.status)
        assertEquals("2026-10-22T10:00:00Z", response?.nextAllowedAt)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1/account/data-export", request.url.encodedPath)
    }

    @Test
    fun exportRequestSendsOnlyFormatAndMutationId(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body("""{"request":null}""").build())

        AccountExportService(com.bookclub.app.core.network.ApiClient(server.url("/"), okhttp3.OkHttpClient(), credentials)).request(
            format = "json",
            mutationID = "10000000-0000-4000-8000-000000000002",
        )

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/account/data-export", request.url.encodedPath)
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals(setOf("format", "clientMutationId"), body.keys)
        assertEquals("json", body.getValue("format").toString().trim('"'))
        assertEquals(
            "10000000-0000-4000-8000-000000000002",
            body.getValue("clientMutationId").toString().trim('"'),
        )
    }

    @Test
    fun requestRejectsInvalidFormatBeforeTransport(): Unit = runBlocking {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { AccountExportService(com.bookclub.app.core.network.ApiClient(server.url("/"), okhttp3.OkHttpClient(), credentials)).request("xml", "not-a-uuid") }
        }

        assertEquals(0, server.requestCount)
    }
}
