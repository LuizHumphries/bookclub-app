package com.bookclub.app.core.product

import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.settings.ProgressHistorySort
import java.time.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import mockwebserver3.*
import org.junit.Assert.*
import org.junit.Test

class UserBookRepositoryTest : ProductRepositoryTestBase() {
    @Test
    fun userBookAnnotationsFollowEveryPageAndAcceptAnEmptyPage() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"First","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}],"page":1,"limit":100,"hasNextPage":true}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-2","ownerUserBookId":"book-1","readingRecordId":null,"text":"Second","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-02T00:00:00Z","updatedAt":"2026-09-02T00:00:00Z"}],"page":2,"limit":100,"hasNextPage":false}"""
        ).build())

        val annotations = repository.listUserBookAnnotations("book-1")

        assertEquals(listOf("annotation-1", "annotation-2"), annotations.map { it.annotationId })
        val firstPage = server.takeRequest().url
        assertEquals("/v1/user-books/book-1/annotations", firstPage.encodedPath)
        assertEquals("page=1&limit=100", firstPage.query)
        val secondPage = server.takeRequest().url
        assertEquals("/v1/user-books/book-1/annotations", secondPage.encodedPath)
        assertEquals("page=2&limit=100", secondPage.query)
    }

    @Test
    fun userBookAnnotationCreateIsPrivateAndDeleteUsesTheExactId() = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(
            """{"annotationId":"annotation-1","ownerUserBookId":"book-1","readingRecordId":null,"text":"A note","reaction":null,"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(204).build())

        val created = repository.createPrivateUserBookAnnotation("book-1", "A note", "mutation-create")
        repository.deleteUserBookAnnotation("book-1", created.annotationId, "mutation-delete")

        val create = server.takeRequest()
        val createBody = Json.parseToJsonElement(create.body!!.utf8()).jsonObject
        assertEquals("POST", create.method)
        assertEquals("/v1/user-books/book-1/annotations", create.url.encodedPath)
        assertEquals("A note", createBody["text"]?.toString()?.trim('"'))
        assertEquals("private", createBody["visibility"]?.toString()?.trim('"'))
        val delete = server.takeRequest()
        assertEquals("DELETE", delete.method)
        assertEquals("/v1/user-books/book-1/annotations/annotation-1", delete.url.encodedPath)
        val deleteBody = Json.parseToJsonElement(delete.body!!.utf8()).jsonObject
        assertEquals("mutation-delete", deleteBody["clientMutationId"]?.toString()?.trim('"'))
    }

    @Test
    fun recordProgressSendsReadAtWithPrecisionOnlyWhenSet() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(readingRecordJson("record-1")).build())
        server.enqueue(MockResponse.Builder().code(200).body(readingRecordJson("record-1")).build())

        repository.recordProgress("record-1", 40, "progress-1")
        repository.recordProgress("record-1", 50, "progress-2", PartialDate.of(2026, 3, 19, DatePrecision.Month))

        val plain = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(setOf("page", "clientMutationId"), plain.keys)
        val dated = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("2026-03-01", dated["readAt"]?.toString()?.trim('"'))
        assertEquals("month", dated["readAtPrecision"]?.toString()?.trim('"'))
    }

    @Test
    fun progressHistoryAsksTheApiForTheSortAndPage() = runBlocking {
        server.enqueue(
            MockResponse.Builder().code(200).body(
                """{"id":"record-1","progressEntries":[{"id":"p1","page":10,"recordedAt":"2026-03-02T10:00:00Z","readAt":"2026-03-01","readAtPrecision":"month"},{"id":"p2","page":5,"recordedAt":"2026-03-01T10:00:00Z"}],"hasMoreProgress":true}""",
            ).build(),
        )

        val history = repository.progressHistory("record-1", ProgressHistorySort.Read, page = 2)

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
    fun existingStringDatesDecodeWithDayPrecision() {
        val json = Json { ignoreUnknownKeys = true }
        val club = json.decodeFromString<ClubBook>(pastReadClubBookJson().replace("\"state\"", "\"readOn\":\"2026-08-15\",\"state\""))
        assertEquals("day", club.readOnPrecision)
        assertEquals("2026-08-15", club.readOn)
        assertEquals("day", json.decodeFromString<ReadingRecord>(readingRecordJson("r")).declaredCompletionDatePrecision)
    }

    @Test
    fun rejectsAnEmptyReadingRecordPageThatClaimsAnotherPage(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"page":1,"limit":100,"hasNextPage":true,"items":[]}"""
        ).build())

        val error = assertThrows(ProductPaginationException::class.java) {
            runBlocking { repository.listReadingRecords() }
        }

        assertTrue(error.message.orEmpty().contains("empty page"))
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
    }

    @Test
    fun rejectsARepeatedReadingRecordPageIdentity(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(readingPage(1, true, "record-1")).build())
        server.enqueue(MockResponse.Builder().code(200).body(readingPage(2, true, "record-1")).build())

        val error = assertThrows(ProductPaginationException::class.java) {
            runBlocking { repository.listReadingRecords() }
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
                repository.listReadingRecords(pageLimit = ProductRepository.MAX_PAGES + 1)
            }
        }

        assertTrue(error.message.orEmpty().contains(ProductRepository.MAX_PAGES.toString()))
        assertEquals(ProductRepository.MAX_PAGES, server.requestCount)
        var lastQuery: String? = null
        repeat(ProductRepository.MAX_PAGES) { lastQuery = server.takeRequest().url.query }
        assertEquals("page=1000&limit=100", lastQuery)
    }
}
