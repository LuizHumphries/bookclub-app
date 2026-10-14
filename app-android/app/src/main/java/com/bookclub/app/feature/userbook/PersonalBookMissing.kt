package com.bookclub.app.feature.userbook

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
internal fun PersonalBookMissing(
    state: BookclubUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.None) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        if (state.product.library.isInitialLoad) {
            PersonalBookLoadingState(copy.text("libraryLoading", language))
        } else {
            BookclubNotice(copy.text("bookLoadFailed", language), true)
        }
    }
}
