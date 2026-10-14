package com.bookclub.app.core.product.reactions

import com.bookclub.app.core.network.ApiBinaryResponse
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.product.catalog.PagedResponse
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubBook
import java.util.Base64
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class PageReactionService(private val client: ApiClient) {
    suspend fun listOwner(userBookId: String, pageLimit: Int = MAX_PAGES): List<APIUserBookPageReaction> =
        listUserBookReactions(userBookId, pageLimit)

    suspend fun listClub(clubId: String, clubBookId: String, pageLimit: Int = MAX_PAGES): List<APIClubBookPageReaction> =
        listClubBookReactions(clubId, clubBookId, pageLimit)

    suspend fun listUserBookReactions(
        userBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<APIUserBookPageReaction> = allPages(
        operation = OperationId.LIST_USER_BOOK_REACTIONS,
        pathParameters = mapOf("userBookId" to userBookId),
        pageLimit = pageLimit,
        itemIdentity = APIUserBookPageReaction::reactionId,
    )

    suspend fun listUserBookPageReactions(
        userBookId: String,
        bookPage: Int,
        pageLimit: Int = MAX_PAGES,
    ): List<APIUserBookPageReaction> {
        requirePage(bookPage)
        return allPages(
            operation = OperationId.LIST_USER_BOOK_PAGE_REACTIONS,
            pathParameters = mapOf("userBookId" to userBookId, "bookPage" to bookPage.toString()),
            pageLimit = pageLimit,
            itemIdentity = APIUserBookPageReaction::reactionId,
        )
    }

    suspend fun listClubBookReactions(
        clubId: String,
        clubBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<APIClubBookPageReaction> = allPages(
        operation = OperationId.LIST_CLUB_BOOK_REACTIONS,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        pageLimit = pageLimit,
        itemIdentity = APIClubBookPageReaction::reactionId,
    )

    suspend fun listClubBookPageReactions(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        pageLimit: Int = MAX_PAGES,
    ): List<APIClubBookPageReaction> {
        requirePage(bookPage)
        return allPages(
            operation = OperationId.LIST_CLUB_BOOK_PAGE_REACTIONS,
            pathParameters = mapOf(
                "clubId" to clubId,
                "clubBookId" to clubBookId,
                "bookPage" to bookPage.toString(),
            ),
            pageLimit = pageLimit,
            itemIdentity = APIClubBookPageReaction::reactionId,
        )
    }

    suspend fun createOwner(
        userBookId: String,
        bookPage: Int,
        bookPageEnd: Int? = null,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        clientMutationId: String,
    ): APIUserBookPageReaction = client.executeDecoded(
        operation = OperationId.CREATE_USER_BOOK_PAGE_REACTION,
        pathParameters = mapOf("userBookId" to userBookId, "bookPage" to requirePage(bookPage).toString()),
        jsonBody = createBody(content, bookPage, bookPageEnd, visibility, clubBookIds, clientMutationId),
    )

    suspend fun createUserBookPageReaction(
        userBookId: String,
        bookPage: Int,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        bookPageEnd: Int? = null,
        clientMutationId: String,
    ): APIUserBookPageReaction = createOwner(
        userBookId, bookPage, bookPageEnd, content, visibility, clubBookIds, clientMutationId,
    )

    suspend fun createClub(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        content: PageReactionContentInput,
        bookPageEnd: Int? = null,
        visibility: PageReactionVisibility = PageReactionVisibility.Club,
        clubBookIds: List<String>? = null,
        clientMutationId: String,
    ): APIClubBookPageReaction {
        val targets = if (visibility == PageReactionVisibility.Club && clubBookIds == null) {
            listOf(clubBookId)
        } else {
            clubBookIds.orEmpty()
        }
        return client.executeDecoded(
            operation = OperationId.CREATE_CLUB_BOOK_PAGE_REACTION,
            pathParameters = mapOf(
                "clubId" to clubId,
                "clubBookId" to clubBookId,
                "bookPage" to requirePage(bookPage).toString(),
            ),
            jsonBody = createBody(
                content = content,
                bookPage = bookPage,
                bookPageEnd = bookPageEnd,
                visibility = visibility,
                clubBookIds = targets,
                clientMutationId = clientMutationId,
            ),
        )
    }

    suspend fun updateOwner(
        userBookId: String,
        bookPage: Int,
        reactionId: String,
        content: PageReactionContentInput? = null,
        visibility: PageReactionVisibility? = null,
        clubBookIds: List<String>? = null,
        clientMutationId: String,
    ): APIUserBookPageReaction = client.executeDecoded(
        operation = OperationId.UPDATE_USER_BOOK_PAGE_REACTION,
        pathParameters = mapOf(
            "userBookId" to userBookId,
            "bookPage" to requirePage(bookPage).toString(),
            "reactionId" to reactionId,
        ),
        jsonBody = updateBody(content, visibility, clubBookIds, clientMutationId),
    )

    suspend fun updateClub(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        reactionId: String,
        content: PageReactionContentInput? = null,
        visibility: PageReactionVisibility? = null,
        clubBookIds: List<String>? = null,
        clientMutationId: String,
    ): APIClubBookPageReaction = client.executeDecoded(
        operation = OperationId.UPDATE_CLUB_BOOK_PAGE_REACTION,
        pathParameters = mapOf(
            "clubId" to clubId,
            "clubBookId" to clubBookId,
            "bookPage" to requirePage(bookPage).toString(),
            "reactionId" to reactionId,
        ),
        jsonBody = updateBody(content, visibility, clubBookIds, clientMutationId),
    )

    suspend fun deleteOwner(userBookId: String, bookPage: Int, reactionId: String, clientMutationId: String) {
        client.executeEmpty(
            operation = OperationId.DELETE_USER_BOOK_PAGE_REACTION,
            pathParameters = mapOf(
                "userBookId" to userBookId,
                "bookPage" to requirePage(bookPage).toString(),
                "reactionId" to reactionId,
            ),
            jsonBody = mutationBody(clientMutationId),
        )
    }

    suspend fun deleteClub(clubId: String, clubBookId: String, bookPage: Int, reactionId: String, clientMutationId: String) {
        client.executeEmpty(
            operation = OperationId.DELETE_CLUB_BOOK_PAGE_REACTION,
            pathParameters = mapOf(
                "clubId" to clubId,
                "clubBookId" to clubBookId,
                "bookPage" to requirePage(bookPage).toString(),
                "reactionId" to reactionId,
            ),
            jsonBody = mutationBody(clientMutationId),
        )
    }

    suspend fun getMedia(userBookId: String, bookPage: Int, reactionId: String): ApiBinaryResponse =
        getMedia(
            operation = OperationId.GET_USER_BOOK_PAGE_REACTION_MEDIA,
            pathParameters = mapOf(
                "userBookId" to userBookId,
                "bookPage" to requirePage(bookPage).toString(),
                "reactionId" to reactionId,
            ),
        )

    suspend fun getMedia(clubId: String, clubBookId: String, bookPage: Int, reactionId: String): ApiBinaryResponse =
        getMedia(
            operation = OperationId.GET_CLUB_BOOK_PAGE_REACTION_MEDIA,
            pathParameters = mapOf(
                "clubId" to clubId,
                "clubBookId" to clubBookId,
                "bookPage" to requirePage(bookPage).toString(),
                "reactionId" to reactionId,
            ),
        )

    private suspend fun getMedia(
        operation: OperationId,
        pathParameters: Map<String, String>,
    ): ApiBinaryResponse {
        val response = client.executeBytes(operation, pathParameters = pathParameters)
        if (response.mimeType !in supportedMediaMimeTypes) {
            throw ApiCallException(ApiFailure.UnexpectedBody(operation.wireName, 200))
        }
        return response
    }

    private suspend inline fun <reified T> allPages(
        operation: OperationId,
        pathParameters: Map<String, String>,
        pageLimit: Int,
        noinline itemIdentity: (T) -> String,
    ): List<T> {
        if (pageLimit <= 0) throw PageReactionValidationException("pageLimit must be positive")
        val maximumPages = minOf(pageLimit, MAX_PAGES)
        val collected = mutableListOf<T>()
        val seenIDs = mutableSetOf<String>()
        var page = 1
        while (page <= maximumPages) {
            val response: PagedResponse<T> = client.executeDecoded(
                operation = operation,
                pathParameters = pathParameters,
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw PageReactionValidationException("${operation.wireName} returned page ${response.page}; expected $page")
            }
            val identities = response.items.map(itemIdentity)
            if (identities.any(String::isBlank)) {
                throw PageReactionValidationException("${operation.wireName} returned a blank reaction ID")
            }
            if (identities.toSet().size != identities.size) {
                throw PageReactionValidationException("${operation.wireName} returned duplicate reaction IDs within a page")
            }
            if (identities.any(seenIDs::contains)) {
                throw PageReactionValidationException("${operation.wireName} returned a reaction ID from a prior page")
            }
            seenIDs.addAll(identities)
            collected += response.items
            if (!response.hasNextPage) return collected
            if (response.items.isEmpty()) {
                throw PageReactionValidationException("${operation.wireName} returned an empty page with hasNextPage=true")
            }
            if (page == maximumPages) {
                throw PageReactionValidationException("${operation.wireName} exceeded the page safety limit")
            }
            page++
        }
        throw PageReactionValidationException("${operation.wireName} exceeded the page safety limit")
    }

    private fun createBody(
        content: PageReactionContentInput,
        bookPage: Int,
        bookPageEnd: Int?,
        visibility: PageReactionVisibility,
        clubBookIds: List<String>,
        clientMutationId: String,
    ): String {
        validateInput(bookPage, bookPageEnd, content, visibility, clubBookIds)
        return buildJsonObject {
            put("content", content.toJsonElement())
            // A single-page reaction deliberately omits bookPageEnd. The server also accepts
            // explicit null, but omission keeps this payload compatible with both revisions.
            bookPageEnd?.let { put("bookPageEnd", it) }
            put("visibility", visibility.wireValue)
            put("clubBookIds", kotlinx.serialization.json.JsonArray(clubBookIds.map(::JsonPrimitive)))
            put("clientMutationId", clientMutationId)
        }.toString()
    }

    private fun updateBody(
        content: PageReactionContentInput?,
        visibility: PageReactionVisibility?,
        clubBookIds: List<String>?,
        clientMutationId: String,
    ): String {
        validatePatch(visibility, clubBookIds)
        return buildJsonObject {
        content?.let {
            validateContent(it)
            put("content", it.toJsonElement())
        }
        visibility?.let { put("visibility", it.wireValue) }
        clubBookIds?.let { put("clubBookIds", kotlinx.serialization.json.JsonArray(it.map(::JsonPrimitive))) }
        put("clientMutationId", clientMutationId)
        }.toString()
    }

    private fun validatePatch(
        visibility: PageReactionVisibility?,
        clubBookIds: List<String>?,
    ) {
        if (visibility == PageReactionVisibility.Club && clubBookIds != null && clubBookIds.isEmpty()) {
            throw PageReactionValidationException("club visibility needs a ClubBook target")
        }
        if (visibility != null && visibility != PageReactionVisibility.Club && !clubBookIds.isNullOrEmpty()) {
            throw PageReactionValidationException("only club visibility accepts ClubBook targets")
        }
    }

    private fun mutationBody(clientMutationId: String) = buildJsonObject {
        put("clientMutationId", clientMutationId)
    }.toString()

    private fun validateInput(
        bookPage: Int,
        bookPageEnd: Int?,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility,
        clubBookIds: List<String>,
    ) {
        requirePage(bookPage)
        if (bookPageEnd != null && (bookPageEnd < bookPage || bookPageEnd <= 0)) {
            throw PageReactionValidationException("bookPageEnd must be at or after bookPage")
        }
        if (visibility == PageReactionVisibility.Club && clubBookIds.isEmpty()) {
            throw PageReactionValidationException("club visibility needs a ClubBook target")
        }
        if (visibility != PageReactionVisibility.Club && clubBookIds.isNotEmpty()) {
            throw PageReactionValidationException("only club visibility accepts ClubBook targets")
        }
        validateContent(content)
    }

    private fun validateContent(content: PageReactionContentInput) {
        when (content) {
            is PageReactionContentInput.Text -> {
                if (content.value.trim().isEmpty() || content.value.codePointCount(0, content.value.length) > 280) {
                    throw PageReactionValidationException("text must contain 1-280 Unicode code points")
                }
            }
            is PageReactionContentInput.Emoji -> {
                val codePoint = content.value.codePointAtOrNull()
                val isEmojiPresentation = codePoint?.let {
                    android.icu.lang.UCharacter.hasBinaryProperty(
                        it,
                        android.icu.lang.UProperty.EMOJI_PRESENTATION,
                    )
                } == true
                if (content.value.codePointCount(0, content.value.length) != 1 || !isEmojiPresentation) {
                    throw PageReactionValidationException("emoji must be one emoji")
                }
            }
            is PageReactionContentInput.Image -> validateMedia("image", content.dataUrl, content.altText, content.caption)
            is PageReactionContentInput.Gif -> validateMedia("gif", content.dataUrl, content.altText, content.caption)
        }
    }

    private fun validateMedia(kind: String, dataUrl: String, altText: String, caption: String?) {
        if (altText.trim().isEmpty() || altText.codePointCount(0, altText.length) > 300) {
            throw PageReactionValidationException("altText must contain 1-300 Unicode code points")
        }
        if (caption != null && (caption.trim().isEmpty() || caption.codePointCount(0, caption.length) > 280)) {
            throw PageReactionValidationException("caption must contain 1-280 Unicode code points")
        }
        val comma = dataUrl.indexOf(',')
        val header = dataUrl.takeIf { it.startsWith("data:") }?.substring(5, comma.coerceAtLeast(5))
            ?: throw PageReactionValidationException("media must be a base64 data URL")
        if (!header.contains(";base64")) throw PageReactionValidationException("media must be base64")
        val mime = header.substringBefore(';')
        if (mime !in supportedMediaMimeTypes || (kind == "gif" && mime != "image/gif")) {
            throw PageReactionValidationException("unsupported PageReaction media type")
        }
        val bytes = runCatching { Base64.getDecoder().decode(dataUrl.substring(comma + 1)) }.getOrNull()
            ?: throw PageReactionValidationException("media base64 is invalid")
        if (bytes.isEmpty() || bytes.size > MAX_MEDIA_BYTES) {
            throw PageReactionValidationException("media must be at most 1 MB decoded")
        }
    }

    private fun requirePage(page: Int): Int {
        if (page <= 0) throw PageReactionValidationException("bookPage must be positive")
        return page
    }

    private fun String.codePointAtOrNull(): Int? =
        if (isEmpty()) null else codePointAt(0)

    private companion object {
        const val MAX_PAGES = 1_000
    }
}
