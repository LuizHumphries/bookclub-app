package com.bookclub.app.feature.userbook.components

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
internal fun PersonalBookMissing(
    isInitialLoad: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onBack: () -> Unit,
) {
    BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.None) {
        BookclubBackHeader(copy.text("backAction", language), onBack)
        if (isInitialLoad) {
            PersonalBookLoadingState(copy.text("libraryLoading", language))
        } else {
            BookclubNotice(copy.text("bookLoadFailed", language), true)
        }
    }
}
