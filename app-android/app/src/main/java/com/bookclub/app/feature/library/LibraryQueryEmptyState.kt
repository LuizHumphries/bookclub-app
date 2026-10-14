package com.bookclub.app.feature.library

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubEmptyState

@Composable
internal fun LibraryQueryEmptyState(
    copy: ProductCopy,
    language: ProductLanguage,
    onClearFilters: () -> Unit,
) {
    BookclubEmptyState(
        title = copy.text("libraryQueryEmptyTitle", language),
        body = copy.text("libraryQueryEmptyBody", language),
        icon = Icons.Outlined.Clear,
        action = copy.text("libraryQueryClearFilters", language),
        onAction = onClearFilters,
    )
}
