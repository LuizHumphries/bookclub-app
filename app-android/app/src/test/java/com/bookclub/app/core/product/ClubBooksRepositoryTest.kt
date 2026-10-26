package com.bookclub.app.core.product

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

class ClubBooksRepositoryTest : ProductRepositoryTestBase() {
    @Test
    fun clubAnnotationsFollowEveryPage() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-1","author":{"membershipId":"membership-1","profile":{"userId":"user-1","displayName":"Reader","image":null}},"text":"First","reaction":null,"page":1,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}],"page":1,"limit":100,"hasNextPage":true}"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-2","author":{"membershipId":"membership-1","profile":{"userId":"user-1","displayName":"Reader","image":null}},"text":"Second","reaction":null,"page":2,"totalPagesSnapshot":100,"createdAt":"2026-09-02T00:00:00Z","updatedAt":"2026-09-02T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}],"page":2,"limit":100,"hasNextPage":false}"""
        ).build())

        val annotations = repository.listClubBookAnnotations("club-1", "book-1")

        assertEquals(listOf("annotation-1", "annotation-2"), annotations.map { it.annotationId })
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
        assertEquals("page=2&limit=100", server.takeRequest().url.query)
    }

    @Test
    fun sharedClubBookMergesAnnotationOrderRestrictionsAndMetadataOnlyAuthors() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(
            """[{"membershipId":"membership-1","user":{"id":"user-1","name":"Reader","image":null},"rating":4.0,"trackedPages":12},{"membershipId":"membership-metadata","user":{"id":"user-metadata","name":"Metadata only","image":null},"rating":null,"trackedPages":0}]"""
        ).build())
        server.enqueue(MockResponse.Builder().code(200).body(
            """{"items":[{"annotationId":"annotation-visible","author":{"membershipId":"membership-1","profile":{"userId":"user-1","displayName":"Reader","image":null}},"text":"Visible","reaction":null,"page":1,"totalPagesSnapshot":100,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false},{"annotationId":"annotation-hidden","author":{"membershipId":"membership-1","profile":{"userId":"user-1","displayName":"Reader","image":null}},"text":null,"reaction":null,"page":2,"totalPagesSnapshot":100,"createdAt":"2026-09-02T00:00:00Z","updatedAt":"2026-09-02T00:00:00Z","visibility":"club","notesRestricted":true,"profileRestricted":false},{"annotationId":"annotation-extra","author":{"membershipId":"membership-extra","profile":{"userId":"user-extra","displayName":"Extra reader","image":null}},"text":"Extra note","reaction":null,"page":3,"totalPagesSnapshot":100,"createdAt":"2026-09-03T00:00:00Z","updatedAt":"2026-09-03T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false},{"annotationId":"annotation-viewer","author":{"membershipId":"membership-viewer","profile":{"userId":"user-viewer","displayName":"Viewer","image":null}},"text":"Shared by viewer","reaction":null,"page":4,"totalPagesSnapshot":100,"createdAt":"2026-09-04T00:00:00Z","updatedAt":"2026-09-04T00:00:00Z","visibility":"club","notesRestricted":false,"profileRestricted":false}],"page":1,"limit":100,"hasNextPage":false}"""
        ).build())

        val entries = repository.sharedClubBook("club-1", "book-1")

        assertEquals(
            listOf("membership-1", "membership-metadata", "membership-extra", "membership-viewer"),
            entries.map { it.membershipId },
        )
        val first = entries[0]
        assertEquals(listOf("annotation-visible", "annotation-hidden"), first.annotations.map { it.annotationId })
        assertEquals(listOf("Visible"), first.visibleNotes)
        assertTrue(first.notesRestricted)
        assertEquals(12, first.trackedPages)
        val metadataOnly = entries[1]
        assertEquals(emptyList<SharedClubBookAnnotation>(), metadataOnly.annotations)
        assertNull(metadataOnly.rating)
        assertEquals(0, metadataOnly.trackedPages)
        val extra = entries[2]
        assertEquals(listOf("Extra note"), extra.visibleNotes)
        assertNull(extra.rating)
        assertNull(extra.trackedPages)
        val viewer = entries[3]
        assertEquals(listOf("Shared by viewer"), viewer.visibleNotes)
        assertEquals(listOf("annotation-viewer"), viewer.annotations.map { it.annotationId })
        assertNull(viewer.rating)
        assertNull(viewer.trackedPages)
        assertEquals("/v1/clubs/club-1/club-books/book-1/shared", server.takeRequest().url.encodedPath)
        assertEquals("/v1/clubs/club-1/club-books/book-1/annotations", server.takeRequest().url.encodedPath)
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
    fun pastReadCreateUsesItsDedicatedPathAndReusesTheMutationPayload() = runBlocking {
        val response = pastReadClubBookJson()
        server.enqueue(MockResponse.Builder().code(201).body(response).build())
        server.enqueue(MockResponse.Builder().code(200).body(response).build())

        val first = repository.createPastReadClubBook("club-1", "google_books", "external-1", "past-read-1")
        val second = repository.createPastReadClubBook("club-1", "google_books", "external-1", "past-read-1")

        assertEquals("past_read", first.state)
        assertEquals(first.id, second.id)
        repeat(2) {
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/v1/clubs/club-1/past-reads", request.url.encodedPath)
            val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
            assertEquals("google_books", body["source"]?.toString()?.trim('"'))
            assertEquals("external-1", body["externalId"]?.toString()?.trim('"'))
            assertEquals("past-read-1", body["clientMutationId"]?.toString()?.trim('"'))
        }
    }

    @Test
    fun clubBookWritesSendBackTheRowSourceInsteadOfALiteral() = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(pastReadClubBookJson()).build())
        server.enqueue(MockResponse.Builder().code(201).body(pastReadClubBookJson()).build())

        repository.createClubBook("club-1", "open_library", "external-1", "club-book-1")
        repository.createPastReadClubBook("club-1", "open_library", "external-1", "past-read-2")

        repeat(2) {
            val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
            assertEquals("open_library", body["source"]?.toString()?.trim('"'))
        }
    }

    @Test
    fun pastReadCreateIncludesCompletionDateAndRereadSelections() = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(pastReadClubBookJson()).build())

        repository.createPastReadClubBook(
            clubId = "club-1",
            source = "google_books",
            externalId = "external-1",
            mutationId = "past-read-selection",
            memberCompletionSelection = "some_not_read",
            notReadMembershipIds = listOf("member-2"),
            readOn = PartialDate.of(2026, 8, 1, precision = DatePrecision.Month),
            rereadMembershipIds = listOf("member-1"),
        )

        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("some_not_read", body["memberCompletion"]?.jsonObject?.get("selection")?.toString()?.trim('"'))
        assertEquals(
            "member-2",
            body["memberCompletion"]?.jsonObject?.get("notReadMembershipIds")?.toString()
                ?.trim('[', ']', '"'),
        )
        assertEquals("2026-08-01", body["readOn"]?.toString()?.trim('"'))
        assertEquals("month", body["readOnPrecision"]?.toString()?.trim('"'))
        assertEquals("[\"member-1\"]", body["rereadMembershipIds"]?.toString())
    }

    @Test
    fun pastReadCreateRejectsFutureAndPreEpochReadDates() = runBlocking {
        val tomorrow = PartialDate.of(LocalDate.now().plusDays(1), DatePrecision.Day)
        val nextYear = PartialDate.of(LocalDate.now().year + 1, precision = DatePrecision.Year)!!
        val tooEarly = PartialDate.of(1899, 12, 31)!!
        listOf(tomorrow, nextYear, tooEarly).forEach { readOn ->
            assertThrows(Exception::class.java) {
                runBlocking {
                    repository.createPastReadClubBook(clubId = "club-1", source = "google_books", externalId = "external-1", readOn = readOn)
                }
            }
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun pastReadCreateSendsYearAsFirstOfJanuary() = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(pastReadClubBookJson()).build())

        repository.createPastReadClubBook(
            clubId = "club-1",
            source = "google_books",
            externalId = "external-1",
            readOn = PartialDate.of(2019, 7, 23, DatePrecision.Year),
        )

        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("2019-01-01", body["readOn"]?.toString()?.trim('"'))
        assertEquals("year", body["readOnPrecision"]?.toString()?.trim('"'))
    }

    @Test
    fun pastReadReviewsFollowPaginationAndConfirmImportUsesTheRecordId() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(pastReadReviewPage(1, true, "club-book-1", true)).build())
        server.enqueue(MockResponse.Builder().code(200).body(pastReadReviewPage(2, false, "club-book-2", false)).build())
        server.enqueue(MockResponse.Builder().code(200).body(readingRecordJson("record-1")).build())

        val reviews = repository.listPastReadReviews("club-1")
        val confirmed = repository.confirmImportedReadingRecord("record-1", "confirm-1")

        assertEquals(listOf("club-book-1", "club-book-2"), reviews.map(PastReadReview::clubBookId))
        assertTrue(reviews.first().pendingReview)
        assertEquals("record-1", confirmed.id)
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
        assertEquals("page=2&limit=100", server.takeRequest().url.query)
        val confirmRequest = server.takeRequest()
        assertEquals("/v1/reading-records/record-1/confirm-import", confirmRequest.url.encodedPath)
        assertEquals(
            "confirm-1",
            Json.parseToJsonElement(requireNotNull(confirmRequest.body).utf8()).jsonObject["clientMutationId"]
                ?.toString()?.trim('"'),
        )
    }

    @Test
    fun pastReadReviewResolutionSupportsRejectionAndReusesTheSameMutationId() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(pastReadReviewJson(false)).build())
        server.enqueue(MockResponse.Builder().code(200).body(pastReadReviewJson(false)).build())

        repository.resolvePastReadReview("club-1", "club-book-1", "not_read", "review-retry-1")
        repository.resolvePastReadReview("club-1", "club-book-1", "not_read", "review-retry-1")

        repeat(2) {
            val request = server.takeRequest()
            assertEquals("/v1/clubs/club-1/past-read-reviews/club-book-1", request.url.encodedPath)
            val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
            assertEquals("not_read", body["outcome"]?.toString()?.trim('"'))
            assertEquals("review-retry-1", body["clientMutationId"]?.toString()?.trim('"'))
        }
    }

    @Test
    fun finishAndGraceUseTerminalClubBookOperationsAndMutationIds() = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(pastReadClubBookJson()).build())
        server.enqueue(MockResponse.Builder().code(200).body(graceClubBookJson()).build())

        val finished = repository.finishClubBook("club-1", "book-1", "finish-1")
        val extended = repository.extendClubBookGrace("club-1", "book-1", "grace-1")

        assertEquals("past_read", finished.state)
        assertEquals("available", extended.state)
        val finish = server.takeRequest()
        assertEquals("/v1/clubs/club-1/club-books/book-1/finish", finish.url.encodedPath)
        assertEquals(
            "finish-1",
            Json.parseToJsonElement(requireNotNull(finish.body).utf8()).jsonObject["clientMutationId"]?.toString()?.trim('"'),
        )
        val grace = server.takeRequest()
        assertEquals("/v1/clubs/club-1/club-books/book-1/grace", grace.url.encodedPath)
        assertEquals(
            "grace-1",
            Json.parseToJsonElement(requireNotNull(grace.body).utf8()).jsonObject["clientMutationId"]?.toString()?.trim('"'),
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

        assertThrows(ProductPaginationException::class.java) {
            runBlocking { repository.listClubBooks("club-1") }
        }
    }
}
