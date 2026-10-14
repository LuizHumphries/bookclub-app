package com.bookclub.app.feature.search

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun BookSearchDetailRouteScreen(
    searchBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val search = state.product.search
    val item = search.results.firstOrNull { it.id == searchBookId }
        ?: search.authorBooks.results.firstOrNull { it.id == searchBookId }
    val language = state.language
    if (item == null) {
        BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            BookclubNotice(copy.text("searchFailed", language), true)
        }
        return
    }
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        BookSearchDetailScreen(item, state, copy, actions, showsAddAction = true, onBack = actions.closeDetail)
    }
}
