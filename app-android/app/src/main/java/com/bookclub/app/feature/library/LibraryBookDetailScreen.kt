package com.bookclub.app.feature.library

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.catalog.SearchBook
import com.bookclub.app.feature.search.BookSearchDetailScreen
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop

/** The library's "View more details": the same details page, opened from a book the reader owns. */
@Composable
fun LibraryBookDetailScreen(
    userBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val entry = state.product.library.entries.firstOrNull { it.id == userBookId }
    if (entry == null) {
        BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
            BookclubBackHeader(copy.text("backAction", state.language), actions.closeDetail)
            BookclubNotice(copy.text("searchFailed", state.language), true)
        }
        return
    }
    val book = entry.book
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        BookSearchDetailScreen(
            SearchBook(
                bookId = book.id,
                source = book.source,
                externalId = book.externalId,
                title = book.title,
                subtitle = book.subtitle,
                authors = book.authors,
                pageCount = book.pageCount.takeIf { it > 0 },
                publisher = book.publisher,
                coverImageUrl = book.coverImageUrl,
                averageRating = book.averageRating,
                ratingsCount = book.ratingsCount,
                description = book.description,
                publishedDate = book.publishedDate,
                mainCategory = book.mainCategory,
                categories = book.categories,
                language = book.language,
                isbn10 = book.isbn10,
                isbn13 = book.isbn13,
                communityRating = book.communityRating,
                existsLocally = true,
            ),
            state,
            copy,
            actions,
            showsAddAction = true,
            onBack = actions.closeDetail,
        )
    }
}
