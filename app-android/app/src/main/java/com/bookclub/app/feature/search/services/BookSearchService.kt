package com.bookclub.app.feature.search.services

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.feature.communitynotes.models.CommunityNotesPage
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
import com.bookclub.app.feature.search.models.BookSearchPage
import com.bookclub.app.feature.userbook.models.APIUserBook
import kotlinx.serialization.Serializable

@Serializable
data class AddUserBookRequest(val source: String, val externalId: String, val clientMutationId: String)

/** Provider credentials remain on the API; the selected item's payload supplies detail. */
class BookSearchService(private val client: ApiClient) {
    suspend fun search(query: String, page: Int, limit: Int = 20): BookSearchPage = client.executeDecoded(
        OperationId.SEARCH_BOOKS, queryParameters = listOf("query" to query, "page" to page.toString(), "limit" to limit.toString()))

    suspend fun addToLibrary(source: String, externalId: String, mutationID: String): APIUserBook =
        ProductRepository(client).addUserBook(source, externalId, mutationID)

    suspend fun communityNotes(bookID: String, page: Int, limit: Int = 20, kind: UserBookAnnotationKind? = null): CommunityNotesPage =
        client.executeDecoded(OperationId.LIST_BOOK_COMMUNITY_NOTES,
            pathParameters = mapOf("id" to bookID),
            queryParameters = listOf("page" to page.toString(), "limit" to limit.toString()) +
                listOfNotNull(kind?.let { "kind" to it.rawValue }))
}
