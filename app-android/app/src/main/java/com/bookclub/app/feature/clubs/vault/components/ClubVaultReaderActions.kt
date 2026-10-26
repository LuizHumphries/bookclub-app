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

import com.bookclub.app.app.AppRoute
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.ui.LocalNavigation
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable

@Composable
internal fun ClubVaultReaderActions(clubID: String, book: APIClubBook, localBook: LibraryBook?, copy: BookclubCopy,
    needsSharedReadingSelection: Boolean, libraryProjectionUnavailable: Boolean, isLibraryLoading: Boolean,
    isLibraryReloading: Boolean, needsLibraryHydration: Boolean, isAddingToLibrary: Boolean,
    addToLibraryError: String?, pageError: String?, focus: MutableState<ClubVaultAccessibilityFocus?>,
    onRetryLibrary: () -> Unit, onEditPage: () -> Unit, onAddToLibrary: () -> Unit) {
    val navigate = LocalNavigation.current
    val requester = remember { FocusRequester() }
    LaunchedEffect(focus.value) { if (focus.value == ClubVaultAccessibilityFocus.PersonalProgress) requester.requestFocus() }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        if (needsSharedReadingSelection) BookclubButton(copy.text("sharedReadingLinkProgress"), { navigate(AppRoute.SharedReading(clubID)) })
        when {
            libraryProjectionUnavailable -> if (isLibraryLoading) Text(copy.text("libraryLoading"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
                else ClubVaultLibraryRetry(copy, false, onRetryLibrary)
            localBook != null -> when {
                needsLibraryHydration -> ClubVaultLibraryRetry(copy, isLibraryReloading, onRetryLibrary)
                !needsSharedReadingSelection -> if (localBook.status in setOf(ReadingStatus.completed, ReadingStatus.abandoned)) {
                    BookclubButton(copy.text("bookStartAgain"), { navigate(AppRoute.PersonalBook(localBook.id)) }, variant = BookclubButtonVariant.Tonal, size = BookclubButtonSize.Medium)
                } else Box(Modifier.focusRequester(requester).focusable()) { ClubVaultProgress(localBook, copy, onEditPage) }
            }
            needsLibraryHydration -> ClubVaultLibraryRetry(copy, isLibraryReloading, onRetryLibrary)
            else -> ClubVaultAddToLibrary(book, copy, addToLibraryError, isAddingToLibrary, needsSharedReadingSelection, onAddToLibrary)
        }
        pageError?.let { BookclubNotice(it, true) }
    }
}
