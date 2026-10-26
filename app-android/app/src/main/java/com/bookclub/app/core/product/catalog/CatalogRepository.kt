package com.bookclub.app.core.product.catalog

import com.bookclub.app.feature.badges.models.*

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.communitynotes.models.CommunityNotesPage
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.search.models.BookSearchItem

internal class CatalogRepository(
    private val client: ApiClient,
) : CatalogApi {
    override suspend fun searchBooks(query: String, page: Int, limit: Int): PagedResponse<BookSearchItem> =
        client.executeDecoded(
            OperationId.SEARCH_BOOKS,
            queryParameters = listOf(
                "query" to query,
                "page" to page.toString(),
                "limit" to limit.toString(),
            ),
        )

    override suspend fun listBookCommunityNotes(
        bookId: String,
        page: Int,
        limit: Int,
        kind: String?,
    ): CommunityNotesPage =
        client.executeDecoded(
            OperationId.LIST_BOOK_COMMUNITY_NOTES,
            pathParameters = mapOf("id" to bookId),
            queryParameters = listOf("page" to page.toString(), "limit" to limit.toString()) +
                listOfNotNull(kind?.let { "kind" to it }),
        )
}
