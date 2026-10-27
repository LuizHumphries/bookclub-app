package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.ui.LocalDismiss

import com.bookclub.app.feature.clubs.models.ClubBookPolicy
import com.bookclub.app.feature.clubs.books.ClubBookPickerView
import com.bookclub.app.feature.clubs.books.components.PastReadReviewSheet
import com.bookclub.app.feature.clubs.settings.components.ClubReadingSetupSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubBookSheets(clubID: String, service: ClubService, bookSearchService: BookSearchService, store: LibraryStore, copy: BookclubCopy,
    books: List<APIClubBook>, clubBookPolicy: ClubBookPolicy?, capabilities: ClubDetailSurfaceCapabilities, allowsReadingImport: Boolean,
    pendingPastReadReviews: List<APIPastReadReview>, isLoadingPastReadReviews: Boolean, pastReadReviewError: String?, resolvingPastReadReviewID: String?,
    isShowingBookPicker: MutableState<Boolean>, isShowingPastReadReview: MutableState<Boolean>, readingSetupBook: MutableState<APIClubBook?>,
    onCapacityReached: suspend () -> Unit, onBookAdded: (APIClubBook) -> Unit, onRetryPastReadReviews: () -> Unit,
    onResolvePastReadReview: suspend (APIPastReadReview, String) -> Unit, onReadingStarted: (APIClubReading) -> Unit,
    content: @Composable () -> Unit) {
    content()
    if (isShowingBookPicker.value) ModalBottomSheet(onDismissRequest = { isShowingBookPicker.value = false }, modifier = Modifier.semantics { testTagsAsResourceId = true }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { isShowingBookPicker.value = false }) {
            ClubBookPickerView(clubID, service, bookSearchService, books.map { it.book.id }.toSet(), clubBookPolicy,
                capabilities.allowsMutation(capabilities.canAddClubBook), capabilities.allowsMutation(capabilities.canAddPastRead), onCapacityReached, onBookAdded)
        }
    }
    if (isShowingPastReadReview.value) ModalBottomSheet(onDismissRequest = { isShowingPastReadReview.value = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { isShowingPastReadReview.value = false }) {
            PastReadReviewSheet(pendingPastReadReviews, copy, isLoadingPastReadReviews, pastReadReviewError, resolvingPastReadReviewID, onRetryPastReadReviews, onResolvePastReadReview)
        }
    }
    readingSetupBook.value?.let { book -> ModalBottomSheet(onDismissRequest = { readingSetupBook.value = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        CompositionLocalProvider(LocalDismiss provides { if (readingSetupBook.value?.id == book.id) readingSetupBook.value = null }) {
            ClubReadingSetupSheet(clubID, book, service, bookSearchService, store, copy, capabilities.allowsMutation(capabilities.canStartClubReading), allowsReadingImport, onReadingStarted)
        }
    } }
}
