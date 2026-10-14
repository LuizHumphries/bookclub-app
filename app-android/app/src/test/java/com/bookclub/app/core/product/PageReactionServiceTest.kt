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
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit
import com.bookclub.app.core.product.reactions.APIClubBookPageReaction
import com.bookclub.app.core.product.reactions.APIUserBookPageReaction
import com.bookclub.app.core.product.reactions.PageReactionContent
import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.core.product.reactions.PageReactionService
import com.bookclub.app.core.product.reactions.PageReactionValidationException
import com.bookclub.app.core.product.reactions.PageReactionVisibility

class PageReactionServiceTest {
    private lateinit var server: MockWebServer
    private lateinit var credentials: InMemoryCredentialStore
    private lateinit var service: PageReactionService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        credentials = InMemoryCredentialStore()
        credentials.write(CredentialKey.SessionToken, "session-1")
        service = PageReactionService(
            ApiClient(server.url("/"), OkHttpClient(), credentials),
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun createOmitsSinglePageEndAndEncodesCaptionAndAudience(): Unit = runBlocking {
        server.enqueue(MockResponse.Builder().code(201).body(ownerReactionJson()).build())

        service.createOwner(
            userBookId = "book-1",
            bookPage = 4,
            content = PageReactionContentInput.Image(
                dataUrl = "data:image/png;base64,aGk=",
                altText = "A blue mark",
                caption = "A caption",
            ),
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
        assertEquals("image", content["kind"]?.toString()?.trim('"'))
        assertEquals("data:image/png;base64,aGk=", content["dataUrl"]?.toString()?.trim('"'))
        assertEquals("A caption", content["text"]?.toString()?.trim('"'))
    }

    @Test
    fun responseDecodesMediaProjectionAndRestrictionMetadata() {
        val response = Json.decodeFromString<APIUserBookPageReaction>(
            ownerReactionJson(
                content = "{\"kind\":\"image\",\"mediaUrl\":\"v1/user-books/book-1/pages/4/reactions/reaction-1/media\",\"mimeType\":\"image/png\",\"byteSize\":2,\"altText\":\"Cover\",\"text\":\"Caption\"}",
                restricted = true,
            ),
        )
        assertTrue(response.contentRestricted)
        assertTrue(response.profileRestricted)
        val content = response.content as PageReactionContent.Media
        assertEquals(PageReactionContent.Media.Kind.Image, content.kind)
        assertEquals("v1/user-books/book-1/pages/4/reactions/reaction-1/media", content.mediaUrl)
        assertEquals("image/png", content.mimeType)
        assertEquals("Caption", content.text)
    }

    @Test
    fun responseDecodesMediaProjectionFromOlderCompatibleShape() {
        val response = Json.decodeFromString<APIClubBookPageReaction>(
            """{
                "reactionId":"reaction-1",
                "author":{"membershipId":"membership-1","profile":null},
                "bookPage":4,
                "content":{"kind":"image","dataUrl":"legacy-media","altText":"Cover"},
                "createdAt":"2026-09-01T00:00:00Z",
                "updatedAt":"2026-09-01T00:00:00Z",
                "visibility":"club"
            }""".trimIndent(),
        )

        val content = response.content as PageReactionContent.Media
        assertEquals("legacy-media", content.mediaUrl)
        assertEquals("", content.mimeType)
        assertEquals(0L, content.byteSize)
        assertEquals("Cover", content.altText)
        assertFalse(response.contentRestricted)
        assertFalse(response.profileRestricted)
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

        assertEquals(emptyList<APIUserBookPageReaction>(), service.listOwner("book-1", pageLimit = 1))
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

    @Test
    fun ordinarySingleCharacterCannotBeSubmittedAsEmoji(): Unit = runBlocking {
        assertThrows(PageReactionValidationException::class.java) {
            runBlocking {
                service.createOwner(
                    userBookId = "book-1",
                    bookPage = 4,
                    content = PageReactionContentInput.Emoji("1"),
                    visibility = PageReactionVisibility.Private,
                    clientMutationId = "mutation-emoji",
                )
            }
        }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun mediaBodyIsFencedWhenCredentialsChangeWhileBodyStreams(): Unit = runBlocking {
        val mediaBytes = ByteArray(2_048) { 7 }
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "image/png")
                .body(Buffer().write(mediaBytes))
                .throttleBody(1, 1, TimeUnit.MILLISECONDS)
                .build(),
        )

        val pending = async(Dispatchers.IO) {
            service.getMedia("book-1", 4, "reaction-1")
        }
        server.takeRequest()
        delay(50)
        credentials.write(CredentialKey.SessionToken, "session-2")

        assertThrows(kotlinx.coroutines.CancellationException::class.java) { runBlocking { pending.await() } }
    }

    @Test
    fun binaryHelperRejectsNonMediaOperation(): Unit = runBlocking {
        val client = ApiClient(server.url("/"), OkHttpClient(), credentials)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { client.executeBytes(OperationId.GET_SESSION) }
        }
        assertEquals(0, server.requestCount)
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
