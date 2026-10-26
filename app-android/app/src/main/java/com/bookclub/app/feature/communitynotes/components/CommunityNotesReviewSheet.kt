package com.bookclub.app.feature.communitynotes.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.communitynotes.models.CommunityNote
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommunityNotesReviewSheet(note: CommunityNote, copy: BookclubCopy, onDone: () -> Unit, onReport: (CommunityNote) -> Unit) {
    Column {
        CenterAlignedTopAppBar(title = { Text(copy.text("bookTabReviews")) },
            actions = { TextButton(onClick = onDone) { Text(copy.text("bookReviewDone")) } })
        BookclubPage(BookclubPageFlow.Page, PageBackdrop.None, topPadding = BookclubSpace.stackSm) {
            CommunityNoteRow(note, copy = copy, onOpenReview = {}, onReport = onReport, isFull = true)
        }
    }
}
