package com.bookclub.app.feature.userbook.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.DatePrecision
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProductPaginationException
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.ProductRepositoryTestBase
import com.bookclub.app.core.settings.ProgressHistorySort
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.feature.userbook.models.APIReadingRecord
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import mockwebserver3.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class UserBookServiceTests : ProductRepositoryTestBase() {
    @Test
    fun userBookAnnotationsFollowEveryPageAndAcceptAnEmptyPage() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"First","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}],"page":1,"limit":100,"hasNextPage":true}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-2","ownerUserBookId":"book-1","readingRecordId":null,"text":"Second","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-02T00:00:00Z","updatedAt":"2026-09-02T00:00:00Z"}],"page":2,"limit":100,"hasNextPage":false}"""
        ).build())

        val annotations = service().listAnnotations("book-1")

        assertEquals(listOf("annotation-1", "annotation-2"), annotations.map { it.annotationId })
        val firstPage = server.takeRequest().url
        assertEquals("/v1/user-books/book-1/annotations", firstPage.encodedPath)
        assertEquals("page=1&limit=100", firstPage.query)
        val secondPage = server.takeRequest().url
        assertEquals("/v1/user-books/book-1/annotations", secondPage.encodedPath)
        assertEquals("page=2&limit=100", secondPage.query)
    }

    @Test
    fun reviewCreateUsesTheDefaultLibraryAudienceAndDeleteUsesTheExactId() = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(
            """{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"A review","kind":"review","reaction":null,"visibility":"all_clubs","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(204).build())

        val service = service()
        val created = service.createAnnotation(
            userBookId = "book-1",
            text = "A review",
            mutationID = "mutation-create",
        )
        service.deleteAnnotation("book-1", created.annotationId, "mutation-delete")

        val create = server.takeRequest()
        val createBody = Json.parseToJsonElement(create.body!!.utf8()).jsonObject
        assertEquals("POST", create.method)
        assertEquals("/v1/user-books/book-1/annotations", create.url.encodedPath)
        assertEquals("A review", createBody["text"]?.toString()?.trim('"'))
        assertEquals("review", createBody["kind"]?.toString()?.trim('"'))
        assertEquals("all_clubs", createBody["visibility"]?.toString()?.trim('"'))
        assertEquals("[]", createBody["clubBookIds"]?.toString())
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/v1/user-books/book-1/annotations/annotation-1", delete.url.encodedPath)
        val deleteBody = Json.parseToJsonElement(delete.body!!.utf8()).jsonObject
        assertEquals("mutation-delete", deleteBody["clientMutationId"]?.toString()?.trim('"'))
    }

    @Test
    fun recordProgressSendsReadAtWithPrecisionOnlyWhenSet() = runBlocking {
        val largePage = 3_000_000_000L
        val largeRecord = readingRecordJson("record-1").replace(
            "\"status\":\"completed\"",
            "\"status\":\"completed\",\"currentPage\":$largePage,\"totalPagesSnapshot\":${largePage + 1}",
        )
        server.enqueue(MockResponse.Builder().code(200).body(largeRecord).build())
        server.enqueue(MockResponse.Builder().code(200).body(readingRecordJson("record-1")).build())

        val service = service()
        val updated = service.setPage("record-1", largePage, mutationID = "progress-1")
        service.setPage("record-1", 50, PartialDate.of(2026, 3, 19, DatePrecision.Month), "progress-2")

        val plain = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(setOf("page", "clientMutationId"), plain.keys)
        assertEquals(largePage.toString(), plain["page"]?.toString())
        assertEquals(largePage, updated.currentPage)
        assertEquals(largePage + 1, updated.pageCount)
        val dated = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("2026-03-01", dated["readAt"]?.toString()?.trim('"'))
        assertEquals("month", dated["readAtPrecision"]?.toString()?.trim('"'))
    }

    @Test
    fun progressHistoryAsksTheApiForTheSortAndPage() = runBlocking {
        server.enqueue(
            MockResponse.Builder().code(200).body(
                """{"id":"record-1","progressEntries":[{"id":"p1","page":10,"recordedAt":"2026-03-02T10:00:00Z","readAt":"2026-03-01","readAtPrecision":"month"},{"id":"p2","page":5,"recordedAt":"2026-03-01T10:00:00Z","readAt":null,"readAtPrecision":"day"}],"hasMoreProgress":true}""",
            ).build(),
        )

        val history = service().progressHistory("record-1", ProgressHistorySort.Read, page = 2)

        val request = server.takeRequest()
        assertEquals("/v1/reading-records/record-1", request.url.encodedPath)
        assertEquals("read", request.url.queryParameter("order"))
        assertEquals("2", request.url.queryParameter("page"))
        assertEquals("20", request.url.queryParameter("limit"))
        assertTrue(history.hasMoreProgress)
        assertEquals(DatePrecision.Month, history.progressEntries[0].readDate?.precision)
        assertEquals(null, history.progressEntries[1].readDate)
    }

    @Test
    fun declaredCompletionDateDecodesAsTheOriginalDateString() {
        val json = Json { ignoreUnknownKeys = true }
        val record = readingRecordJson("r").replace("\"status\"", "\"declaredCompletionDate\":\"2026-08-15\",\"status\"")
        assertEquals("2026-08-15", json.decodeFromString<APIReadingRecord>(record).declaredCompletionDate)
    }

    @Test
    fun rejectsAnEmptyReadingRecordPageThatClaimsAnotherPage(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":100,"hasNextPage":true,"items":[]}"""
        ).build())

        val error = assertThrows(ProductPaginationException::class.java) {
            runBlocking { service().listReadingRecords() }
        }

        assertTrue(error.message.orEmpty().contains("empty page"))
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
    }

    @Test
    fun rejectsARepeatedReadingRecordPageIdentity(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(readingPage(1, true, "record-1")).build())
        server.enqueue(MockResponse.Builder().code(200).body(readingPage(2, true, "record-1")).build())

        val error = assertThrows(ProductPaginationException::class.java) {
            runBlocking { service().listReadingRecords() }
        }

        assertTrue(error.message.orEmpty().contains("earlier page"))
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
        assertEquals("page=2&limit=100", server.takeRequest().url.query)
    }

    @Test
    fun retainsTheMaxPagesGuardForAReadingRecordChainBeyondOneThousandPages(): Unit = runBlocking {
        repeat(ProductRepository.MAX_PAGES) { page ->
            server.enqueue(
                MockResponse.Builder()
                    .code(200)
                    .body(readingPage(page + 1, hasNext = true, id = "record-${page + 1}"))
                    .build()
            )
        }

        val error = assertThrows(ProductPaginationException::class.java) {
            runBlocking {
                service().listReadingRecords(pageLimit = ProductRepository.MAX_PAGES + 1)
            }
        }

        assertTrue(error.message.orEmpty().contains(ProductRepository.MAX_PAGES.toString()))
        assertEquals(ProductRepository.MAX_PAGES, server.requestCount)
        var lastQuery: String? = null
        repeat(ProductRepository.MAX_PAGES) { lastQuery = server.takeRequest().url.query }
        assertEquals("page=1000&limit=100", lastQuery)
    }

    private fun service(): UserBookService {
        credentials.write(CredentialKey.SessionToken, "test-session")
        return UserBookService(ApiClient(server.url("/"), OkHttpClient(), credentials))
    }
}
