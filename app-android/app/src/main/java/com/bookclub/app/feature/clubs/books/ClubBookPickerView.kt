package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.clubs.sheets.CancelSheet
import com.bookclub.app.feature.clubs.list.components.ClubBookLimitExplanation
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookPickerView(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val canAdd = snapshot?.let(::clubCapabilities)?.canAddBook == true
    val canAddPastRead = snapshot?.let(::clubCapabilities)?.canAddPastRead == true
    val isFull = snapshot?.bookPolicy?.isAtCapacity == true
    // Every Add Book entry point starts in Para ler; capacity does not apply to Lidos.
    var addingPastRead by remember(clubId) { mutableStateOf(false) }
    // Past reads pick the book first; the member/date setup opens only after a selection.
    var setupItem by remember(clubId) { mutableStateOf<BookSearchItem?>(null) }
    val clubs = state.product.clubs
    // Hoisted above the details early return so closing details lands on the same result.
    val pickerScroll = rememberScrollState()
    var detailItem by remember(clubId) { mutableStateOf<BookSearchItem?>(null) }
    detailItem?.let { picked ->
        ClubBookDetailsPane(picked, state, copy, actions) { detailItem = null }
        return
    }
    setupItem?.let { picked ->
        ClubPastReadSetupPane(clubId, picked, snapshot, state, copy, actions) { setupItem = null }
        return
    }
    ClubSheetColumn(scrollState = pickerScroll) {
        Text(
            copy.text(if (addingPastRead) "clubAddPastReadTitle" else "clubAddBookTitle", language),
            style = BookclubThemeValues.type.headlineMedium,
        )
        if (canAddPastRead) {
            ClubBookCollectionTabs(
                selected = if (addingPastRead) {
                    ClubBookCollectionTab.PastRead
                } else {
                    ClubBookCollectionTab.ToRead
                },
                copy = copy,
                language = language,
                enabled = clubs.bookPickerAddingId == null,
                onSelect = { addingPastRead = it == ClubBookCollectionTab.PastRead },
            )
        }
        // Capacity applies only to future books. Lidos stays available without the promo.
        if (isFull && !addingPastRead) {
            ClubBookLimitExplanation(copy.bookclubCopy(language), snapshot?.bookPolicy?.maxAvailableClubBooks)
        }
        if (!addingPastRead && isFull) {
            BookclubNotice(
                clubs.bookPickerError ?: copy.text("clubBookFull", language),
                true,
            )
        } else if (addingPastRead || canAdd) {
            ClubBookPickerSearchSection(
                clubId, snapshot, addingPastRead, state, copy, actions,
                onDetails = { detailItem = it },
                onSelectPastRead = { setupItem = it },
            )
        } else {
            BookclubNotice(copy.text("clubClosedNotice", language), false)
        }
        CancelSheet(language, copy, actions)
    }
}
