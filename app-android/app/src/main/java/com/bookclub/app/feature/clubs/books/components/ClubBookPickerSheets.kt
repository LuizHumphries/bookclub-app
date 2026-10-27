package com.bookclub.app.feature.clubs.books.components

import androidx.activity.compose.BackHandler
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.search.store.SearchViewModel
import com.bookclub.app.feature.search.BookSearchDetailView
import com.bookclub.app.ui.LocalDismiss

@Composable
internal fun ClubBookPickerDetailDestination(detailItem: MutableState<BookSearchItem?>, model: SearchViewModel, content: @Composable () -> Unit) {
    val item = detailItem.value
    if (item == null) content() else {
        BackHandler { detailItem.value = null }
        CompositionLocalProvider(LocalDismiss provides { detailItem.value = null }) { BookSearchDetailView(item, model, showsAddAction = false) }
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubBookPickerSheets(clubID: String, service: ClubService, copy: BookclubCopy,
    pastReadSetupItem: MutableState<BookSearchItem?>, errorMessage: MutableState<String?>,
    onSubmitPastRead: suspend (BookSearchItem, String, List<String>, PartialDate?) -> Boolean,
    content: @Composable () -> Unit) {
    content()
    pastReadSetupItem.value?.let { item ->
        ModalBottomSheet(onDismissRequest = { pastReadSetupItem.value = null }, modifier = Modifier.semantics { testTagsAsResourceId = true }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalDismiss provides { if (pastReadSetupItem.value?.id == item.id) pastReadSetupItem.value = null }) {
                PastReadSetupSheet(clubID, item, service, copy, errorMessage) { completion, selected, date -> onSubmitPastRead(item, completion, selected, date) }
            }
        }
    }
}
