package com.bookclub.app.feature.userbook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.reactions.takeCodePoints
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.feature.communitynotes.ShareWithCommunityToggle
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Compose sheet for a new note or review. Draft state lives in the screen; edits go up as callbacks. */
@Composable
internal fun PersonalBookNoteComposerSheet(
    entry: LibraryEntry,
    draftNote: String,
    draftKind: String,
    draftSharesWithCommunity: Boolean,
    isWorking: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onDraftNoteChange: (String) -> Unit,
    onDraftKindChange: (String) -> Unit,
    onDraftSharesChange: (Boolean) -> Unit,
    onSave: (note: String, isReviewDraft: Boolean) -> Unit,
) {
    PersonalBookSheetFrame(
        onDismiss = { if (!isWorking) onDismiss() },
        tag = "note.composer.sheet",
        verticalSpacing = BookclubSpace.stackMd,
        fillMaxHeight = true,
        imePadding = true,
        dismissLocked = isWorking,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            Text(
                copy.text(
                    if (draftKind == AnnotationKind.REVIEW) "bookNewReviewTitle" else "bookNewNoteTitle",
                    language,
                ),
                modifier = Modifier.semantics { heading() },
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            Text(
                entry.book.title,
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        val note = draftNote.trim()
        val isReviewDraft = draftKind == AnnotationKind.REVIEW
        val maxCodePoints = if (isReviewDraft) {
            AnnotationKind.REVIEW_MAX_CODE_POINTS
        } else {
            AnnotationKind.NOTE_MAX_CODE_POINTS
        }
        // One review per book: once it exists it is edited, not composed again.
        if (entry.reviewAnnotation == null) {
            AnnotationKindTabs(
                selected = draftKind,
                onSelect = { kind ->
                    onDraftKindChange(kind)
                    if (kind == AnnotationKind.NOTE) {
                        onDraftNoteChange(draftNote.takeCodePoints(AnnotationKind.NOTE_MAX_CODE_POINTS))
                    }
                },
                noteLabel = copy.text("bookKindNote", language),
                reviewLabel = copy.text("bookKindReview", language),
                modifier = Modifier.testTag("note.composer.kind"),
            )
        }
        BookclubField(
            label = copy.text(if (isReviewDraft) "bookReviewLabel" else "bookKindNote", language),
            placeholder = copy.text(if (isReviewDraft) "bookReviewPlaceholder" else "bookNotePlaceholder", language),
            value = draftNote,
            onValueChange = { onDraftNoteChange(it.takeCodePoints(maxCodePoints)) },
            enabled = !isWorking,
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.testTag("note.composer.text"),
        )
        Text(
            "${draftNote.codePointCount(0, draftNote.length)} / $maxCodePoints",
            modifier = Modifier.fillMaxWidth().testTag("note.composer.counter"),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
            textAlign = TextAlign.End,
        )
        ShareWithCommunityToggle(
            checked = draftSharesWithCommunity,
            onCheckedChange = onDraftSharesChange,
            identifier = "note.share-community.draft",
            copy = copy,
            language = language,
            enabled = !isWorking,
        )
        BookclubButton(
            label = copy.text("bookNoteSave", language),
            onClick = { onSave(note, isReviewDraft) },
            modifier = Modifier.testTag("note.composer.save"),
            enabled = note.isNotEmpty() && !isWorking,
            isLoading = isWorking,
        )
    }
}
