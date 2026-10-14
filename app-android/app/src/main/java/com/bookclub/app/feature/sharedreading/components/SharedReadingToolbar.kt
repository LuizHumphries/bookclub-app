package com.bookclub.app.feature.sharedreading.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.runtime.Composable
import com.bookclub.app.ui.components.BookclubIconButton

/** Trailing action of the back header: opens the personal book behind the current round. */
@Composable
internal fun SharedReadingToolbar(label: String, enabled: Boolean, onOpenLibrary: () -> Unit) {
    BookclubIconButton(
        icon = Icons.AutoMirrored.Outlined.LibraryBooks,
        contentDescription = label,
        onClick = onOpenLibrary,
        enabled = enabled,
    )
}
