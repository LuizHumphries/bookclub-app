package com.bookclub.app.feature.communitynotes.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.communitynotes.models.CommunityNote
import com.bookclub.app.feature.communitynotes.state.CommunityNotesModel
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommunityNotesAllSheet(model: CommunityNotesModel, copy: BookclubCopy, onDone: () -> Unit,
    onOpenReview: (CommunityNote) -> Unit, onReport: (CommunityNote) -> Unit) {
    val scope = com.bookclub.app.ui.LocalBookclubTaskScope.current
    Column {
        CenterAlignedTopAppBar(title = { Text(copy.text("communityNotesTitle")) },
            actions = { TextButton(onClick = onDone) { Text(copy.text("bookReviewDone")) } })
        // SwiftUI's ScrollViewReader resets to the top when the committed page changes.
        key(model.sheetPage) {
            BookclubPage(BookclubPageFlow.Page, PageBackdrop.None, topPadding = BookclubSpace.stackSm) {
                model.sheetNotes.forEach { CommunityNoteRow(it, copy = copy, onOpenReview = onOpenReview, onReport = onReport) }
                if (model.sheetFailed) BookclubNotice(copy.text("communityNotesError"), isError = true)
                if (model.sheetPageCount > 1) CommunityNotesPager(model.sheetPage, model.sheetPageCount,
                    model.isLoadingSheet, copy,
                    onPrevious = { scope.launch { model.showSheetPage(model.sheetPage - 1) } },
                    onNext = { scope.launch { model.showSheetPage(model.sheetPage + 1) } })
            }
        }
    }
}
