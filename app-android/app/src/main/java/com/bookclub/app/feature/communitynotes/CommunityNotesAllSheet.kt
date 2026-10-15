package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.CommunityNotesUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.communitynotes.CommunityNote
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * Every note or review for the book, five per page. The review sheet that can open from
 * here is attached by the owner.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommunityNotesAllSheet(
    bookId: String,
    model: CommunityNotesUiState,
    tab: String,
    onTabChange: (String) -> Unit,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    allowsReport: Boolean,
    onDone: () -> Unit,
    onOpenReview: (CommunityNote) -> Unit,
    onReport: (CommunityNote) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDone,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.semantics { testTagsAsResourceId = true }.testTag("community-notes.sheet"),
    ) {
        val sheetScroll = rememberScrollState()
        // A new page starts at its first note, not where the Next button was.
        LaunchedEffect(model.sheetPage) { sheetScroll.scrollTo(0) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(sheetScroll)
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Text(
                copy.text("communityNotesTitle", language),
                modifier = Modifier.semantics { heading() },
                style = BookclubThemeValues.type.headlineSmall,
            )
            CommunityNotesKindPicker(tab, copy, language) {
                onTabChange(it)
                actions.resetCommunityNotesSheet(bookId, it)
                actions.loadCommunityNotesPage(bookId, 1, it)
            }
            model.sheetNotes.forEach { note ->
                CommunityNoteRow(note, copy, language, onOpenReview = onOpenReview, onReport = onReport, allowsReport = allowsReport)
            }
            if (model.sheetFailed) {
                BookclubNotice(copy.text("communityNotesError", language), isError = true)
            }
            if (model.sheetPageCount > 1) {
                CommunityNotesPager(
                    page = model.sheetPage,
                    pageCount = model.sheetPageCount,
                    isLoading = model.isLoadingSheet,
                    copy = copy,
                    language = language,
                    onPrevious = { actions.loadCommunityNotesPage(bookId, model.sheetPage - 1, tab) },
                    onNext = { actions.loadCommunityNotesPage(bookId, model.sheetPage + 1, tab) },
                )
            }
        }
    }
}
