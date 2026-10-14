package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.userbook.AnnotationKindTabs
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubVaultNotesSection(
    shared: List<SharedClubBookEntry>?,
    sharedError: String?,
    vaultTab: String,
    local: LibraryEntry?,
    noteEditorRequested: Boolean,
    allEntriesOpen: Boolean,
    clubId: String,
    clubBookId: String,
    viewerMembershipId: String?,
    viewerTrackedPages: Int?,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onTabChange: (String) -> Unit,
    onRequestEditor: (() -> Unit)?,
    onNoteEditorRequestedChange: (Boolean) -> Unit,
    onAllEntriesOpenChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        val hasOwnReview = local?.reviewAnnotation != null
        BookclubSectionTitle(
            title = copy.text("bookNotesTitle", language),
            leadingIcon = Icons.Outlined.FormatQuote,
            leadingIconSize = BookclubIconSize.large,
            leadingIconTint = BookclubThemeValues.grades.goldDeep,
            actionLabel = local?.let {
                copy.text(
                    when {
                        vaultTab == AnnotationKind.NOTE -> "clubVaultAddNote"
                        hasOwnReview -> "bookEditReviewShort"
                        else -> "clubVaultAddReview"
                    },
                    language,
                )
            },
            onAction = onRequestEditor,
        )
        AnnotationKindTabs(
            selected = vaultTab,
            onSelect = onTabChange,
            noteLabel = copy.text("bookTabNotes", language),
            reviewLabel = copy.text("bookTabReviews", language),
            modifier = Modifier.testTag("club.annotations.tab"),
        )
        local?.let { entry ->
            if (noteEditorRequested && entry.userBook.annotations == null) {
                if (entry.notesLoadFailed) {
                    BookclubNotice(copy.text("bookLoadFailed", language), true)
                    BookclubButton(
                        copy.text("libraryRetry", language),
                        onClick = {
                            onNoteEditorRequestedChange(true)
                            actions.loadUserBookAnnotations(entry.id, true)
                        },
                        variant = BookclubButtonVariant.Text,
                        size = BookclubButtonSize.Medium,
                    )
                } else {
                    Text(
                        copy.text("bookNotesLoading", language),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        ClubVaultSharedEntries(
            shared = shared,
            sharedError = sharedError,
            vaultTab = vaultTab,
            local = local,
            hasOwnReview = hasOwnReview,
            clubId = clubId,
            clubBookId = clubBookId,
            viewerMembershipId = viewerMembershipId,
            viewerTrackedPages = viewerTrackedPages,
            allEntriesOpen = allEntriesOpen,
            copy = copy,
            language = language,
            actions = actions,
            onRequestEditor = onRequestEditor,
            onAllEntriesOpenChange = onAllEntriesOpenChange,
        )
    }
}
