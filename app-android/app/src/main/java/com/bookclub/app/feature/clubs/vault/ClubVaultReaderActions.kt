package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

// Everything the reader can do with this book is one group, so it stacks on
// the component rhythm rather than the page-section rhythm that separates the
// header, the verdict, and the vault. Hierarchy stays in the variants: at most
// one solid action leads and its alternative sits directly beneath it.
@Composable
internal fun ClubVaultReaderActions(
    clubId: String,
    book: ClubBook,
    local: LibraryEntry?,
    state: BookclubUiState,
    needsSharedReadingSelection: Boolean,
    needsLibraryHydration: Boolean,
    libraryProjectionUnavailable: Boolean,
    isAddingToLibrary: Boolean,
    libraryAddKey: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        if (needsSharedReadingSelection) {
            BookclubButton(
                copy.text("sharedReadingLinkProgress", language),
                onClick = { actions.openDetail(AppRoute.SharedReading(clubId)) },
                variant = BookclubButtonVariant.Solid,
                size = BookclubButtonSize.Large,
            )
        }

        if (libraryProjectionUnavailable) {
            if (state.product.library.isInitialLoad || state.product.library.isLoading) {
                Text(
                    copy.text("libraryLoading", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            } else {
                ClubVaultLibraryRetry(
                    isLoading = state.product.library.isLoading,
                    copy = copy,
                    language = language,
                    onRetry = { actions.loadProduct(true) },
                )
            }
        } else if (needsLibraryHydration) {
            // A confirmed Club reading already has a server-owned personal
            // record. If the library refresh missed that row, never offer Add
            // or a page action that could create a second unlinked record.
            ClubVaultLibraryRetry(
                isLoading = state.product.library.isLoading,
                copy = copy,
                language = language,
                onRetry = { actions.loadProduct(true) },
            )
        } else if (local == null) {
            Text(
                copy.text("clubVaultPersonalEditBody", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            state.product.library.externalBookAddError?.let { BookclubNotice(it, true) }
            BookclubButton(
                copy.text(
                    if (isAddingToLibrary) "clubVaultAddingToLibrary" else "clubVaultAddToLibrary",
                    language,
                ),
                onClick = {
                    libraryAddKey?.let { externalId ->
                        actions.addClubBookToLibrary(book.book.source, externalId)
                    }
                },
                variant = if (needsSharedReadingSelection) {
                    BookclubButtonVariant.Tonal
                } else {
                    BookclubButtonVariant.Solid
                },
                size = if (needsSharedReadingSelection) {
                    BookclubButtonSize.Medium
                } else {
                    BookclubButtonSize.Large
                },
                isLoading = isAddingToLibrary,
                enabled = !isAddingToLibrary && !libraryAddKey.isNullOrBlank(),
            )
        }

        if (!needsSharedReadingSelection && !needsLibraryHydration) {
            local?.let { entry ->
                ClubVaultProgressCard(entry, copy, language, actions)
            }
        }

        // The page sheet opens from the progress card above, so its failure belongs
        // inside the same group instead of a page-section away from what failed.
        state.product.library.operationErrors[local?.id]?.let { BookclubNotice(it, true) }
    }
}
