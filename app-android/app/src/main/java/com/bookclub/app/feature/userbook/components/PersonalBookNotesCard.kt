package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.userbook.BookNoteDeletion
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.feature.userbook.models.NOTE_PREVIEW_LIMIT
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The Notes tab body: loading, failed (with retry), empty, or the preview rows with a footer. */
@Composable
internal fun PersonalBookNotesCard(
    entry: LibraryEntry,
    userBookId: String,
    canWrite: Boolean,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onOpenAudience: (annotationId: String?, initialAudience: UserBookAnnotationAudience, initialShared: Boolean) -> Unit,
    onDelete: (BookNoteDeletion) -> Unit,
    onCreate: () -> Unit,
    onViewMore: () -> Unit,
) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        if (!entry.notesLoaded && !entry.notesLoadFailed) {
            Text(
                copy.text("bookNotesLoading", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else if (entry.notesLoadFailed) {
            BookclubNotice(copy.text("bookLoadFailed", language), true)
            BookclubButton(
                label = copy.text("libraryRetry", language),
                onClick = { actions.openDetail(com.bookclub.app.app.AppRoute.PersonalBook(userBookId)) },
                variant = BookclubButtonVariant.Text,
            )
        } else if (entry.notes.isEmpty()) {
            Text(
                copy.text("bookNotesEmpty", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            BookclubButton(
                label = copy.text("bookCreateNote", language),
                onClick = onCreate,
                modifier = Modifier.testTag("note.create"),
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Medium,
                enabled = canWrite,
            )
        } else {
            PersonalBookNoteRows(entry, NOTE_PREVIEW_LIMIT, isWorking, copy, language, onOpenAudience, onDelete)
            PersonalBookAnnotationFooter(
                viewMoreLabel = if (entry.notes.size > NOTE_PREVIEW_LIMIT) {
                    copy.text("bookViewMore", language)
                } else null,
                viewMoreTag = "notes.see-all",
                onViewMore = onViewMore,
                writeLabel = copy.text("bookWriteNote", language),
                writeTag = "note.create",
                enabled = canWrite,
                onWrite = onCreate,
            )
        }
    }
}
