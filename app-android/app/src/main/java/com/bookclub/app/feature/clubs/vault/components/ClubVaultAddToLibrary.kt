package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import com.bookclub.app.feature.search.models.BookSearchItem

@Composable
internal fun ClubVaultAddToLibrary(book: APIClubBook, copy: BookclubCopy, errorMessage: String?, isAdding: Boolean, isSecondaryAction: Boolean, onAdd: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        errorMessage?.let { BookclubNotice(it, true) }
        Text(copy.text("clubVaultPersonalEditBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        BookclubButton(copy.text(if (isAdding) "clubVaultAddingToLibrary" else "clubVaultAddToLibrary"), onAdd,
            variant = if (isSecondaryAction) BookclubButtonVariant.Tonal else BookclubButtonVariant.Solid,
            size = if (isSecondaryAction) BookclubButtonSize.Medium else BookclubButtonSize.Large, isLoading = isAdding,
            enabled = !isAdding && BookSearchItem.Source.isProvider(book.book.source) && !book.book.externalId.isNullOrEmpty())
    }
}
