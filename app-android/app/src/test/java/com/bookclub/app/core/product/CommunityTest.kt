package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.catalog.CatalogBook
import com.bookclub.app.core.product.catalog.SearchBook
import com.bookclub.app.core.product.clubs.SharedClubBookAnnotation
import com.bookclub.app.core.product.communitynotes.CommunityNote
import com.bookclub.app.core.product.communitynotes.CommunityRating
import com.bookclub.app.core.product.safety.SafetyReportReason
import com.bookclub.app.core.product.safety.SafetyReportTarget
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookNotePrivacyMode
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.coroutines.runBlocking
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
        val book = json.decodeFromString<CatalogBook>("""{"id":"book-1","title":"T"}""")
        val withRating = json.decodeFromString<SearchBook>(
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

        assertEquals("n-1", note.noteId)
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

        assertEquals(listOf("n-1"), page.items.map { it.noteId })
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
    fun shareFlagIsSentOnlyWhenSetAndNeverForPrivateNotes(): Unit = runBlocking {
        val note = """{"annotationId":"a-1","ownerUserBookId":"ub-1","text":"x","visibility":"all_clubs","clubBookIds":[],"sharedWithCommunity":true,"createdAt":"","updatedAt":""}"""
        server.enqueue(MockResponse.Builder().code(201).body(note).build())
        server.enqueue(MockResponse.Builder().code(201).body(note).build())
        server.enqueue(MockResponse.Builder().code(200).body(note).build())

        val created = repository.createUserBookAnnotation("ub-1", text = "x", sharedWithCommunity = true)
        repository.createUserBookAnnotation("ub-1", text = "x")
        repository.updateUserBookAnnotation("ub-1", "a-1", sharedWithCommunity = false)

        assertTrue(created.sharedWithCommunity)
        fun bodyKeys() = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("true", bodyKeys()["sharedWithCommunity"]?.toString())
        assertFalse("sharedWithCommunity" in bodyKeys())
        assertEquals("false", bodyKeys()["sharedWithCommunity"]?.toString())

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.createUserBookAnnotation(
                    "ub-1",
                    text = "x",
                    audience = UserBookAnnotationAudience.Private,
                    sharedWithCommunity = true,
                )
            }
        }
    }

    @Test
    fun shareSwitchIsOfferedOnlyForSharableAudiences() {
        assertTrue(UserBookNotePrivacyMode.AllClubs.offersCommunityShare)
        assertFalse(UserBookNotePrivacyMode.PerClub.offersCommunityShare)
        assertFalse(UserBookNotePrivacyMode.AllPrivate.offersCommunityShare)
        val club = UserBookAnnotation("a", "ub", visibility = "club", clubBookIds = listOf("cb"))
        val private = UserBookAnnotation("a", "ub", visibility = "private")
        assertTrue(club.canShareWithCommunity)
        assertFalse(private.canShareWithCommunity)
    }

    @Test
    fun annotationKindDecodesAndDefaultsToNoteWhenMissing() {
        val review = json.decodeFromString<UserBookAnnotation>(
            """{"annotationId":"a-1","ownerUserBookId":"ub-1","text":"x","kind":"review"}""",
        )
        val legacy = json.decodeFromString<UserBookAnnotation>(
            """{"annotationId":"a-2","ownerUserBookId":"ub-1","text":"x"}""",
        )
        val shared = json.decodeFromString<SharedClubBookAnnotation>(
            """{"annotationId":"a-3","author":{"membershipId":"m-1"},"text":"x","kind":"review"}""",
        )

        assertTrue(review.isReview)
        assertFalse(legacy.isReview)
        assertEquals(AnnotationKind.NOTE, legacy.kind)
        assertTrue(shared.isReview)
    }

    @Test
    fun reviewKindIsSentOnCreateAndNoteOmitsIt(): Unit = runBlocking {
        val body = """{"annotationId":"a-1","ownerUserBookId":"ub-1","text":"x","kind":"review"}"""
        server.enqueue(MockResponse.Builder().code(201).body(body).build())
        server.enqueue(MockResponse.Builder().code(201).body(body).build())

        val created = repository.createUserBookAnnotation("ub-1", text = "x", kind = AnnotationKind.REVIEW)
        repository.createUserBookAnnotation("ub-1", text = "x")

        assertTrue(created.isReview)
        fun sent() = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals("\"review\"", sent()["kind"]?.toString())
        assertFalse("kind" in sent())
    }

    @Test
    fun noteTextLimitIsTwoHundredCodePointsAndReviewAllowsTwoThousand(): Unit = runBlocking {
        val body = """{"annotationId":"a-1","ownerUserBookId":"ub-1","text":"x"}"""
        server.enqueue(MockResponse.Builder().code(201).body(body).build())
        server.enqueue(MockResponse.Builder().code(201).body(body).build())
        val emoji = "\uD83D\uDCD6" // one code point, two UTF-16 units

        repository.createUserBookAnnotation("ub-1", text = emoji.repeat(200))
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.createUserBookAnnotation("ub-1", text = emoji.repeat(201)) }
        }
        repository.createUserBookAnnotation("ub-1", text = emoji.repeat(2_000), kind = AnnotationKind.REVIEW)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.createUserBookAnnotation("ub-1", text = emoji.repeat(2_001), kind = AnnotationKind.REVIEW)
            }
        }
    }

    @Test
    fun reviewRequiresTextAndCannotBeReactionOnly() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                repository.createUserBookAnnotation("ub-1", reaction = "moved", kind = AnnotationKind.REVIEW)
            }
        }
    }
}
