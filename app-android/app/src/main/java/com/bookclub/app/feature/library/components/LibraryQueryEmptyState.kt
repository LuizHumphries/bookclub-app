package com.bookclub.app.feature.library.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage

@Composable
internal fun LibraryQueryEmptyState(
    copy: ProductCopy,
    language: ProductLanguage,
    onClearFilters: () -> Unit,
) {
    LibraryEmptyStateCard(
        icon = Icons.Outlined.FilterList,
        title = copy.text("libraryQueryEmptyTitle", language),
        message = copy.text("libraryQueryEmptyBody", language),
        actionTitle = copy.text("libraryQueryClearFilters", language),
        actionIcon = Icons.Outlined.FilterList,
        onAction = onClearFilters,
    )
}
