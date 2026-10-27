package com.bookclub.app.core.product

import com.bookclub.app.feature.userbook.models.APIBook
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.core.product.clubs.SharedClubBookAnnotation
import com.bookclub.app.feature.communitynotes.models.CommunityNote
import com.bookclub.app.core.product.communitynotes.CommunityRating
import com.bookclub.app.feature.clubs.services.contract.SafetyReportReason
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget
import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CommunityTest {
    private val json = Json { ignoreUnknownKeys = true }
    private lateinit var server: MockWebServer
    private lateinit var repository: ProductRepository

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        repository = ProductRepository(ApiClient(server.url("/"), OkHttpClient(), InMemoryCredentialStore()))
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun communityRatingDecodesFromOneVoter() {
        val rating = json.decodeFromString<CommunityRating>("""{"average":4.5,"count":1}""")

        assertEquals(4.5, rating.average, 0.0)
        assertEquals(1, rating.count)
    }

    @Test
    fun communityRatingRejectsOutOfRangeValues() {
        assertThrows(IllegalArgumentException::class.java) { CommunityRating(5.5, 2) }
        assertThrows(IllegalArgumentException::class.java) { CommunityRating(-0.5, 2) }
        assertThrows(IllegalArgumentException::class.java) { CommunityRating(4.0, 0) }
    }

    @Test
    fun booksAndSearchResultsReadAnAbsentRatingAsNull() {
        val book = json.decodeFromString<APIBook>("""{"id":"book-1","title":"T"}""")
        val withRating = json.decodeFromString<BookSearchItem>(
            """{"title":"T","communityRating":{"average":3.5,"count":2},"existsLocally":true}""",
        )

        assertNull(book.communityRating)
        assertEquals(CommunityRating(3.5, 2), withRating.communityRating)
        assertEquals(true, withRating.existsLocally)
    }

    @Test
    fun communityNoteDecodesRestrictedAuthorsAsNullText() {
        val note = json.decodeFromString<CommunityNote>(
            """{"noteId":"n-1","text":null,"restricted":true,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}""",
        )

        assertEquals("n-1", note.noteID)
        assertNull(note.text)
        assertTrue(note.restricted)
    }

    @Test
    fun listsCommunityNotesWithPageAndLimit(): Unit = runBlocking {
        server.enqueue(
            MockResponse.Builder().code(200).body(
                """{"items":[{"noteId":"n-1","text":"Lovely","restricted":false,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}],"page":2,"limit":20,"hasNextPage":false,"total":6}""",
            ).build(),
        )

        val page = repository.listBookCommunityNotes("book-1", page = 2)

        assertEquals(listOf("n-1"), page.items.map { it.noteID })
        assertEquals(6L, page.total)
        val url = server.takeRequest().url
        assertEquals("/v1/books/book-1/community-notes", url.encodedPath)
        assertEquals("page=2&limit=20", url.query)
    }

    @Test
    fun communityNoteReportTargetCarriesNoClub(): Unit = runBlocking {
        server.enqueue(
            MockResponse.Builder().code(201).body(
                """{"reportId":"report-1","status":"open","submittedAt":"2026-01-01T00:00:00Z","closedAt":null,"expiresAt":"2026-01-31T00:00:00Z"}""",
            ).build(),
        )

        repository.submitSafetyReport(
            target = SafetyReportTarget.CommunityNote("book-1", "note-1"),
            reason = SafetyReportReason.Spam,
            mutationId = "report-1",
        )

        val body = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        val target = requireNotNull(body["target"]).jsonObject
        assertEquals(setOf("type", "bookId", "noteId"), target.keys)
        assertEquals("community_note", target["type"]?.toString()?.trim('"'))
    }

    @Test
    fun reviewShareFlagIsSentOnlyWhenSetAndUpdatesOmitUnchangedAudience(): Unit = runBlocking {
        val review = """{"annotationId":"a-1","ownerUserBookId":"ub-1","text":"x","kind":"review","visibility":"all_clubs","clubBookIds":[],"sharedWithCommunity":true,"createdAt":"","updatedAt":""}"""
        server.enqueue(MockResponse.Builder().code(201).body(review).build())
        server.enqueue(MockResponse.Builder().code(201).body(review).build())
        server.enqueue(MockResponse.Builder().code(200).body(review).build())

        val created = repository.createAnnotation("ub-1", text = "x", sharedWithCommunity = true)
        repository.createAnnotation("ub-1", text = "x", sharedWithCommunity = false)
        repository.updateAnnotation("ub-1", "a-1", sharedWithCommunity = false)

        assertTrue(created.sharedWithCommunity)
        fun body() = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        val shared = body()
        assertEquals("review", shared["kind"]?.toString()?.trim('"'))
        assertEquals("all_clubs", shared["visibility"]?.toString()?.trim('"'))
        assertEquals("[]", shared["clubBookIds"]?.toString())
        assertEquals("true", shared["sharedWithCommunity"]?.toString())
        val privateToCommunity = body()
        assertFalse("sharedWithCommunity" in privateToCommunity)
        assertEquals("review", privateToCommunity["kind"]?.toString()?.trim('"'))
        val updated = body()
        assertEquals(setOf("sharedWithCommunity", "clientMutationId"), updated.keys)
        assertEquals("false", updated["sharedWithCommunity"]?.toString())
    }

    @Test
    fun shareSwitchIsOfferedOnlyForSharableAudiences() {
        val club = APIUserBookAnnotation("a", "ub", visibility = "club", clubBookIds = listOf("cb"))
        val private = APIUserBookAnnotation("a", "ub", visibility = "private")
        assertTrue(club.canShareWithCommunity)
        assertFalse(private.canShareWithCommunity)
    }

    @Test
    fun annotationKindMapsLegacyAndUnknownWireValuesToReview() {
        val review = json.decodeFromString<APIUserBookAnnotation>(
            """{"annotationId":"a-1","ownerUserBookId":"ub-1","text":"x","kind":"review"}""",
        )
        val missing = json.decodeFromString<APIUserBookAnnotation>(
            """{"annotationId":"a-2","ownerUserBookId":"ub-1","text":"x"}""",
        )
        val legacy = json.decodeFromString<APIUserBookAnnotation>(
            """{"annotationId":"a-3","ownerUserBookId":"ub-1","text":"x","kind":"note"}""",
        )
        val unknown = json.decodeFromString<APIUserBookAnnotation>(
            """{"annotationId":"a-4","ownerUserBookId":"ub-1","text":"x","kind":"future-kind"}""",
        )
        val nullKind = json.decodeFromString<APIUserBookAnnotation>(
            """{"annotationId":"a-5","ownerUserBookId":"ub-1","text":"x","kind":null}""",
        )
        val shared = json.decodeFromString<SharedClubBookAnnotation>(
            """{"annotationId":"a-6","author":{"membershipId":"m-1"},"text":"x","kind":"review"}""",
        )

        assertEquals(UserBookAnnotationKind.REVIEW, review.kind)
        assertEquals(UserBookAnnotationKind.REVIEW, missing.kind)
        assertEquals(UserBookAnnotationKind.REVIEW, legacy.kind)
        assertEquals(UserBookAnnotationKind.REVIEW, unknown.kind)
        assertEquals(UserBookAnnotationKind.REVIEW, nullKind.kind)
        assertEquals("\"review\"", json.encodeToString(UserBookAnnotationKind.REVIEW))
        assertTrue(shared.isReview)
    }

    @Test
    fun reviewKindAndDefaultAudienceAreSentOnEveryCreate(): Unit = runBlocking {
        val response = """{"annotationId":"a-1","ownerUserBookId":"ub-1","text":"x","kind":"review"}"""
        server.enqueue(MockResponse.Builder().code(201).body(response).build())
        server.enqueue(MockResponse.Builder().code(201).body(response).build())

        val created = repository.createAnnotation("ub-1", text = "x", sharedWithCommunity = false)
        repository.createAnnotation("ub-1", text = "x", sharedWithCommunity = true)

        assertEquals(UserBookAnnotationKind.REVIEW, created.kind)
        repeat(2) {
            val sent = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
            assertEquals("review", sent["kind"]?.toString()?.trim('"'))
            assertEquals("all_clubs", sent["visibility"]?.toString()?.trim('"'))
            assertEquals("[]", sent["clubBookIds"]?.toString())
        }
    }

    @Test
    fun reviewTextLimitCountsUnicodeCodePoints(): Unit = runBlocking {
        val body = """{"annotationId":"a-1","ownerUserBookId":"ub-1","text":"x","kind":"review"}"""
        server.enqueue(MockResponse.Builder().code(201).body(body).build())
        val emoji = "\uD83D\uDCD6" // one code point, two UTF-16 units

        repository.createAnnotation("ub-1", text = emoji.repeat(2_000), sharedWithCommunity = false)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.createAnnotation("ub-1", text = emoji.repeat(2_001), sharedWithCommunity = false) }
        }
        assertEquals(1, server.requestCount)
    }

    @Test
    fun reviewRequiresText() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.createAnnotation("ub-1", text = "  ", sharedWithCommunity = false)
            }
        }
    }
}
