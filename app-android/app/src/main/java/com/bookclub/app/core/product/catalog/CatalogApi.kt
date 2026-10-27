package com.bookclub.app.core.product.catalog

import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.communitynotes.models.CommunityNotesPage
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.search.models.BookSearchItem

interface CatalogApi {
    suspend fun searchBooks(query: String, page: Int, limit: Int = 20): PagedResponse<BookSearchItem>

    suspend fun listBookCommunityNotes(
        bookId: String,
        page: Int,
        limit: Int = 20,
        kind: String? = null,
    ): CommunityNotesPage
}
