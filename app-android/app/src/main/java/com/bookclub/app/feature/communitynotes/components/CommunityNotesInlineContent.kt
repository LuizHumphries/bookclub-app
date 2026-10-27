package com.bookclub.app.feature.communitynotes.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.feature.communitynotes.state.CommunityNotesModel.Phase
import com.bookclub.app.feature.communitynotes.state.CommunityNotesModel
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.communitynotes.models.CommunityNote
import com.bookclub.app.feature.userbook.models.UserBookAnnotationKind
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
 * first review with a "See more" row.
 */
@Composable
internal fun CommunityNotesInlineContent(
    model: CommunityNotesModel,
    inlineCount: Int,
    copy: BookclubCopy,
    onSeeMore: () -> Unit,
    onOpenReview: (CommunityNote) -> Unit,
    onReport: (CommunityNote) -> Unit,
) {
    val scope = com.bookclub.app.ui.LocalBookclubTaskScope.current
    when (model.phase) {
        Phase.Idle, Phase.Loading -> BookclubNotice(
            text = copy.text("communityNotesLoading"),
            tone = BookclubNoticeTone.Info,
            modifier = Modifier.testTag("community-notes.loading"),
            leading = BookclubNoticeLeading.Progress,
        )
        Phase.NotFound -> BookclubNotice(
            text = copy.text("communityNotesNotFound"),
            isError = false,
            modifier = Modifier.testTag("community-notes.not-found"),
        )
        Phase.Failed -> Column(
            modifier = Modifier.testTag("community-notes.error"),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            BookclubNotice(copy.text("communityNotesError"), isError = true)
            BookclubButton(
                label = copy.text("communityNotesRetry"),
                onClick = {
                    scope.launch { model.reload() }
                },
                modifier = Modifier.testTag("community-notes.retry"),
                variant = BookclubButtonVariant.Tonal,
                size = BookclubButtonSize.Medium,
                fullWidth = false,
            )
        }
        Phase.Loaded -> {
            if (model.notes.isEmpty()) {
                EmptyText(copy)
            } else {
                model.notes.take(inlineCount).forEach { note ->
                    CommunityNoteRow(note, copy = copy, onOpenReview = onOpenReview, onReport = onReport)
                }
                if (model.notes.size > inlineCount || model.hasNextPage || (model.total ?: 0) > inlineCount) {
                    CommunityNotesSeeMoreButton(copy, onSeeMore)
                }
            }
        }
    }
}

@Composable
private fun EmptyText(copy: BookclubCopy) {
    Text(
        copy.text("communityNotesEmpty"),
        modifier = Modifier.testTag("community-notes.empty"),
        style = BookclubThemeValues.type.bodyMedium,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
}
