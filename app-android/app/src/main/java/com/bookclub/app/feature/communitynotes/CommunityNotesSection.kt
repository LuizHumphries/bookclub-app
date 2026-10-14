package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.CommunityNotesPhase
import com.bookclub.app.app.CommunityNotesUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.communitynotes.CommunityNote
import com.bookclub.app.core.product.safety.SafetyReportTarget
import com.bookclub.app.core.product.userbook.AnnotationKind
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * Anonymous, paginated "Notes from readers" for one book. Draws no author, avatar or
 * club: the API sends none and a note must stay anonymous. Reloads from page one each
 * time it enters composition.
 */
@Composable
fun CommunityNotesSection(
    bookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    allowsReport: Boolean = true,
) {
    val language = state.language
    var tab by remember(bookId) { mutableStateOf(AnnotationKind.NOTE) }
    val noteModel = state.product.communityNotes["$bookId#${AnnotationKind.NOTE}"] ?: CommunityNotesUiState()
    val reviewModel = state.product.communityNotes["$bookId#${AnnotationKind.REVIEW}"] ?: CommunityNotesUiState()
    val model = if (tab == AnnotationKind.REVIEW) reviewModel else noteModel
    val inlineCount = if (tab == AnnotationKind.REVIEW) COMMUNITY_REVIEWS_PREVIEW else COMMUNITY_NOTES_PREVIEW
    var isShowingAll by remember(bookId) { mutableStateOf(false) }
    var openedReview by remember(bookId) { mutableStateOf<CommunityNote?>(null) }
    LaunchedEffect(bookId) {
        actions.loadCommunityNotes(bookId, AnnotationKind.NOTE)
        actions.loadCommunityNotes(bookId, AnnotationKind.REVIEW)
    }
    val report: (CommunityNote) -> Unit = { note ->
        actions.reportSafetyConcern(SafetyReportTarget.CommunityNote(bookId, note.noteId))
    }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("community-notes"),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        BookclubSectionTitle(copy.text("communityNotesTitle", language))
        Text(
            copy.text("communityNotesIntro", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        CommunityNotesInlineContent(
            bookId = bookId,
            noteModel = noteModel,
            reviewModel = reviewModel,
            tab = tab,
            onTabChange = { tab = it },
            inlineCount = inlineCount,
            copy = copy,
            language = language,
            actions = actions,
            allowsReport = allowsReport,
            onSeeMore = {
                actions.resetCommunityNotesSheet(bookId, tab)
                actions.loadCommunityNotesPage(bookId, 1, tab)
                isShowingAll = true
            },
            onOpenReview = { openedReview = it },
            onReport = report,
        )
        // The sheets live only while the inline content shows notes, as before.
        if (model.phase == CommunityNotesPhase.Loaded && !(noteModel.notes.isEmpty() && reviewModel.notes.isEmpty())) {
            openedReview?.let { review ->
                CommunityNotesReviewSheet(review, copy, language, onDone = { openedReview = null }, onReport = report)
            }
            if (isShowingAll) {
                CommunityNotesAllSheet(
                    bookId = bookId,
                    model = model,
                    tab = tab,
                    onTabChange = { tab = it },
                    copy = copy,
                    language = language,
                    actions = actions,
                    allowsReport = allowsReport,
                    onDone = { isShowingAll = false },
                    onOpenReview = { openedReview = it },
                    onReport = report,
                )
            }
        }
    }
}
