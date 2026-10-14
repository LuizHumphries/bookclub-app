package com.bookclub.app.feature.library

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.ui.components.BookclubEmptyState

@Composable
internal fun LibraryFilterEmptyState(
    filter: LibraryFilter,
    copy: ProductCopy,
    language: ProductLanguage,
    onSearch: () -> Unit,
) {
    val titleKey = when (filter) {
        LibraryFilter.Reading -> "libraryReadingEmptyTitle"
        LibraryFilter.Paused -> "libraryPausedEmptyTitle"
        LibraryFilter.OnTheGo -> "libraryOnTheGoEmptyTitle"
        LibraryFilter.WantToRead -> "libraryWantToReadEmptyTitle"
        LibraryFilter.Finished -> "libraryFinishedEmptyTitle"
        LibraryFilter.All -> "libraryEmptyTitle"
    }
    BookclubEmptyState(
        title = copy.text(titleKey, language),
        body = copy.text("libraryFilterEmptyBody", language),
        icon = Icons.AutoMirrored.Outlined.LibraryBooks,
        action = copy.text("libraryFilterSearchAction", language),
        onAction = onSearch,
    )
}
