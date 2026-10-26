package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.SerializationException
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit
import com.bookclub.app.feature.reactions.models.APIPageReaction
import com.bookclub.app.core.product.reactions.PageReactionContent
import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.core.product.reactions.PageReactionService
import com.bookclub.app.core.product.reactions.PageReactionValidationException
import com.bookclub.app.core.product.reactions.PageReactionVisibility

class PageReactionServiceTest {
    private lateinit var server: MockWebServer
    private lateinit var credentials: InMemoryCredentialStore
    private lateinit var client: ApiClient
    private lateinit var service: PageReactionService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        credentials = InMemoryCredentialStore()
        credentials.write(CredentialKey.SessionToken, "session-1")
        client = ApiClient(server.url("/"), OkHttpClient(), credentials)
        service = PageReactionService(client)
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun createOmitsSinglePageEndAndEncodesTextEmojiAndAudience(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(ownerReactionJson()).build())

        service.createOwner(
            userBookId = "book-1",
            bookPage = 4,
            content = PageReactionContentInput.Text("A caption"),
            visibility = PageReactionVisibility.AllClubs,
            clientMutationId = "mutation-1",
        )

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/user-books/book-1/pages/4/reactions", request.url.encodedPath)
        assertEquals("Bearer session-1", request.headers["Authorization"])
        val body = Json.parseToJsonElement(request.body!!.utf8()).jsonObject
        assertFalse("bookPageEnd" in body)
        assertEquals("all_clubs", body["visibility"]?.toString()?.trim('"'))
        val content = body.getValue("content").jsonObject
        assertEquals("text", content["kind"]?.toString()?.trim('"'))
        assertEquals("A caption", content["text"]?.toString()?.trim('"'))
        assertFalse("emoji" in content)
    }

    @Test
    fun textPlusEmojiOverTheCharacterLimitIsRejectedBeforeSending() {
        assertThrows(PageReactionValidationException::class.java) {
            runBlocking {
                service.createOwner(
                    userBookId = "book-1",
                    bookPage = 4,
                    content = PageReactionContentInput.Text("a".repeat(200), emoji = "\uD83D\uDE00"),
                    visibility = PageReactionVisibility.Private,
                    clientMutationId = "mutation-1",
                )
            }
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun textClientLimitUsesGraphemesAndPreservesServerCodePointRejection() {
        val text = "e\u0301".repeat(101)
        server.enqueue(
            MockResponse.Builder()
                .code(400)
                .body("""{"code":"PAGE_REACTION_TOO_LONG","message":"too long"}""")
                .build(),
        )

        val error = assertThrows(ApiCallException::class.java) {
            runBlocking {
                service.createOwner(
                    userBookId = "book-1",
                    bookPage = 4,
                    content = PageReactionContentInput.Text(text),
                    visibility = PageReactionVisibility.Private,
                    clientMutationId = "mutation-1",
                )
            }
        }

        val failure = error.failure as ApiFailure.UnexpectedStatus
        assertEquals(400, failure.status)
        assertEquals("PAGE_REACTION_TOO_LONG", failure.code?.rawValue)
        assertEquals(1, server.requestCount)
        val request = server.takeRequest()
        val content = Json.parseToJsonElement(request.body!!.utf8()).jsonObject
            .getValue("content").jsonObject
        assertEquals(text, content.getValue("text").toString().trim('"'))
    }

    @Test
    fun responseDecodesTextWithEmojiAndRestrictionMetadata() {
        val response = client.json.decodeFromString<APIPageReaction>(
            ownerReactionJson(
                content = "{\"kind\":\"text\",\"text\":\"Caption\",\"emoji\":\"\uD83D\uDD25\"}",
                restricted = true,
            ),
        )
        assertTrue(response.contentRestricted)
        assertTrue(response.profileRestricted)
        val content = response.content as PageReactionContent.Text
        assertEquals("Caption", content.value)
        assertEquals("\uD83D\uDD25", content.emoji)
    }

    @Test
    fun responseDecodesLoneEmojiContent() {
        val response = client.json.decodeFromString<APIPageReaction>(
            """{
                "reactionId":"reaction-1",
                "author":{"membershipId":"membership-1","profile":null},
                "bookPage":4,
                "content":{"kind":"emoji","emoji":"\uD83D\uDC4F"},
                "createdAt":"2026-09-01T00:00:00Z",
                "updatedAt":"2026-09-01T00:00:00Z",
                "visibility":"club"
            }""".trimIndent(),
        )

        assertEquals(PageReactionContent.Emoji("\uD83D\uDC4F"), response.content)
        assertFalse(response.contentRestricted)
        assertFalse(response.profileRestricted)
    }

    @Test
    fun sharedResponseModelKeepsSwiftNullableDefaultsAndRequiredIntegralPage() {
        val response = client.json.decodeFromString<APIPageReaction>(
            """{
                "reactionId":"reaction-1",
                "bookPage":4,
                "createdAt":"2026-09-01T00:00:00Z",
                "updatedAt":"2026-09-01T00:00:00Z",
                "visibility":"club",
                "futureField":"ignored"
            }""".trimIndent(),
        )

        assertNull(response.author)
        assertNull(response.ownerUserBookId)
        assertEquals(emptyList<String>(), response.clubBookIds)
        assertFalse(response.contentRestricted)
        assertFalse(response.profileRestricted)

        val largePage = client.json.decodeFromString<APIPageReaction>(
            """{
                "reactionId":"reaction-large-page",
                "bookPage":9007199254740991,
                "createdAt":"2026-09-01T00:00:00Z",
                "updatedAt":"2026-09-01T00:00:00Z",
                "visibility":"club"
            }""".trimIndent(),
        )
        assertEquals(9_007_199_254_740_991L, largePage.bookPage)
        assertThrows(SerializationException::class.java) {
            client.json.decodeFromString<APIPageReaction>(
                """{
                    "reactionId":"reaction-1",
                    "bookPage":4.5,
                    "createdAt":"2026-09-01T00:00:00Z",
                    "updatedAt":"2026-09-01T00:00:00Z",
                    "visibility":"club"
                }""".trimIndent(),
            )
        }
    }

    @Test
    fun pageFeedFollowsCompleteChainAndRejectsDuplicateIdentity(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(ownerPageJson(1, listOf("reaction-1"), true)).build())
        server.enqueue(MockResponse.Builder().code(200).body(ownerPageJson(2, listOf("reaction-2"), false)).build())

        val reactions = service.listUserBookPageReactions("book-1", 4, pageLimit = 2)
        assertEquals(listOf("reaction-1", "reaction-2"), reactions.map { it.reactionId })
        assertEquals("page=1&limit=100", server.takeRequest().url.query)
        assertEquals("page=2&limit=100", server.takeRequest().url.query)

        server.enqueue(MockResponse.Builder().code(200).body(ownerPageJson(1, listOf("reaction-1"), true)).build())
        server.enqueue(MockResponse.Builder().code(200).body(ownerPageJson(2, listOf("reaction-1"), false)).build())
        assertThrows(PageReactionValidationException::class.java) {
            runBlocking { service.listUserBookPageReactions("book-1", 4, pageLimit = 2) }
        }
    }

    @Test
    fun paginationAcceptsEmptyFirstPageWhenTerminal(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(ownerPageJson(1, emptyList(), false)).build())

        assertEquals(emptyList<APIPageReaction>(), service.listOwner("book-1", pageLimit = 1))
        assertEquals(1, server.requestCount)
    }

    @Test
    fun paginationAcceptsEmptyTerminalPageOnClubFeed(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(clubPageJson(1, listOf("reaction-1"), true)).build())
        server.enqueue(MockResponse.Builder().code(200).body(clubPageJson(2, emptyList(), false)).build())

        val reactions = service.listClub("club-1", "club-book-1", pageLimit = 2)

        assertEquals(listOf("reaction-1"), reactions.map { it.reactionId })
        val firstRequest = server.takeRequest()
        val secondRequest = server.takeRequest()
        assertEquals("/v1/clubs/club-1/club-books/club-book-1/reactions", firstRequest.url.encodedPath)
        assertEquals("page=1&limit=100", firstRequest.url.query)
        assertEquals("page=2&limit=100", secondRequest.url.query)
    }

    @Test
    fun paginationRejectsEmptyPageWithNextPage(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(ownerPageJson(1, emptyList(), true)).build())

        assertThrows(PageReactionValidationException::class.java) {
            runBlocking { service.listOwner("book-1", pageLimit = 2) }
        }
    }

    @Test
    fun paginationRejectsBlankReactionId(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(ownerPageJson(1, listOf("  "), false)).build())

        assertThrows(PageReactionValidationException::class.java) {
            runBlocking { service.listOwner("book-1", pageLimit = 1) }
        }
    }

    @Test
    fun paginationRejectsSamePageDuplicateAlongsideDistinctId(): Unit = runBlocking {
        server.enqueue(
            MockResponse.Builder().code(200)
                .body(ownerPageJson(1, listOf("reaction-1", "reaction-1", "reaction-2"), false))
                .build(),
        )

        assertThrows(PageReactionValidationException::class.java) {
            runBlocking { service.listOwner("book-1", pageLimit = 1) }
        }
    }

    @Test
    fun paginationRejectsMixedNewAndCrossPageDuplicate(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(200).body(ownerPageJson(1, listOf("reaction-1"), true)).build())
        server.enqueue(
            MockResponse.Builder().code(200)
                .body(ownerPageJson(2, listOf("reaction-2", "reaction-1"), false))
                .build(),
        )

        assertThrows(PageReactionValidationException::class.java) {
            runBlocking { service.listOwner("book-1", pageLimit = 2) }
        }
    }

    private fun ownerPageJson(page: Int, reactionIds: List<String>, hasNext: Boolean): String =
        """{"items":[${reactionIds.joinToString { ownerReactionJson(reactionId = it) }}],"page":$page,"limit":100,"hasNextPage":$hasNext}"""

    private fun clubPageJson(page: Int, reactionIds: List<String>, hasNext: Boolean): String =
        """{"items":[${reactionIds.joinToString { clubReactionJson(reactionId = it) }}],"page":$page,"limit":100,"hasNextPage":$hasNext}"""

    private fun ownerReactionJson(
        reactionId: String = "reaction-1",
        content: String = "null",
        restricted: Boolean = false,
    ): String =
        """{"reactionId":"$reactionId","ownerUserBookId":"book-1","bookPage":4,"bookPageEnd":null,"content":$content,"visibility":"private","clubBookIds":[],"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","contentRestricted":$restricted,"profileRestricted":$restricted}"""

    private fun clubReactionJson(reactionId: String = "reaction-1"): String =
        """{"reactionId":"$reactionId","author":{"membershipId":"membership-1","profile":null},"bookPage":4,"bookPageEnd":null,"content":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z","visibility":"club","contentRestricted":false,"profileRestricted":false}"""
}
