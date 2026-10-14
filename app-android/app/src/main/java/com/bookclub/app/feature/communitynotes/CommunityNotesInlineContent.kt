package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.CommunityNotesPhase
import com.bookclub.app.app.CommunityNotesUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.communitynotes.CommunityNote
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeLeading
import com.bookclub.app.ui.components.BookclubNoticeTone
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * The inline part of the section: loading, not found, error with retry, empty, or the
 * first few notes (or the single review) with a "See more" row.
 */
@Composable
internal fun CommunityNotesInlineContent(
    bookId: String,
    noteModel: CommunityNotesUiState,
    reviewModel: CommunityNotesUiState,
    tab: String,
    onTabChange: (String) -> Unit,
    inlineCount: Int,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    allowsReport: Boolean,
    onSeeMore: () -> Unit,
    onOpenReview: (CommunityNote) -> Unit,
    onReport: (CommunityNote) -> Unit,
) {
    val model = if (tab == AnnotationKind.REVIEW) reviewModel else noteModel
    when (model.phase) {
        CommunityNotesPhase.Idle, CommunityNotesPhase.Loading -> BookclubNotice(
            text = copy.text("communityNotesLoading", language),
            tone = BookclubNoticeTone.Info,
            modifier = Modifier.testTag("community-notes.loading"),
            leading = BookclubNoticeLeading.Progress,
        )
        CommunityNotesPhase.NotFound -> BookclubNotice(
            text = copy.text("communityNotesNotFound", language),
            isError = false,
            modifier = Modifier.testTag("community-notes.not-found"),
        )
        CommunityNotesPhase.Failed -> Column(
            modifier = Modifier.testTag("community-notes.error"),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            BookclubNotice(copy.text("communityNotesError", language), isError = true)
            BookclubButton(
                label = copy.text("communityNotesRetry", language),
                onClick = {
                    actions.loadCommunityNotes(bookId, AnnotationKind.NOTE)
                    actions.loadCommunityNotes(bookId, AnnotationKind.REVIEW)
                },
                modifier = Modifier.testTag("community-notes.retry"),
                variant = BookclubButtonVariant.Tonal,
                size = BookclubButtonSize.Medium,
                fullWidth = false,
            )
        }
        CommunityNotesPhase.Loaded -> {
            if (noteModel.notes.isEmpty() && reviewModel.notes.isEmpty()) {
                EmptyText(copy, language)
            } else {
                CommunityNotesKindPicker(tab, copy, language, onTabChange)
                if (model.notes.isEmpty()) {
                    EmptyText(copy, language)
                }
                model.notes.take(inlineCount).forEach { note ->
                    CommunityNoteRow(note, copy, language, onOpenReview = onOpenReview, onReport = onReport, allowsReport = allowsReport)
                }
                if (model.notes.size > inlineCount || model.hasNextPage || (model.total ?: 0L) > inlineCount) {
                    CommunityNotesSeeMoreButton(copy, language, onSeeMore)
                }
            }
        }
    }
}

@Composable
private fun EmptyText(copy: ProductCopy, language: ProductLanguage) {
    Text(
        copy.text("communityNotesEmpty", language),
        modifier = Modifier.testTag("community-notes.empty"),
        style = BookclubThemeValues.type.bodyMedium,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
}
