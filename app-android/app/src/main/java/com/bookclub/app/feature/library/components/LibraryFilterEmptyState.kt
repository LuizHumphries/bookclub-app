package com.bookclub.app.feature.library.components

import com.bookclub.app.feature.library.models.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryFilter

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
    LibraryEmptyStateCard(
        icon = Icons.AutoMirrored.Outlined.LibraryBooks,
        title = copy.text(titleKey, language),
        message = copy.text("libraryFilterEmptyBody", language),
        actionTitle = copy.text("libraryFilterSearchAction", language),
        actionIcon = Icons.Outlined.Search,
        onAction = onSearch,
    )
}
