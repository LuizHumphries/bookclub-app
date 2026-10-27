package com.bookclub.app.feature.search

import androidx.compose.runtime.Composable
import com.bookclub.app.feature.search.store.SearchViewModel
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubDetailScaffold
import com.bookclub.app.ui.components.BookclubNotice

/** Android route adapter for the iOS inline navigation title and system back action. */
@Composable
fun BookSearchDetailRouteView(
    itemID: String,
    model: SearchViewModel,
    onBack: () -> Unit,
) {
    val copy = LocalProductCopy.current
    val language = LocalProductLanguage.current
    BookclubDetailScaffold(
        title = copy.text("searchDetailsTitle", language),
        backLabel = copy.text("backAction", language),
        onBack = onBack,
    ) {
        val item = model.item(itemID)
        if (item == null) {
            BookclubNotice(copy.text("searchFailed", language), isError = true)
        } else {
            BookSearchDetailView(item = item, model = model)
        }
    }
}
