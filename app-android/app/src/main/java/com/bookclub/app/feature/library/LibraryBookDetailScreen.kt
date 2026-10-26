package com.bookclub.app.feature.library

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.search.models.BookSearchItem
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
            BookSearchItem(book),
            state,
            copy,
            actions,
            showsAddAction = true,
            onBack = actions.closeDetail,
        )
    }
}
