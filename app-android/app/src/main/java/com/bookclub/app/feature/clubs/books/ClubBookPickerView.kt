package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.*
import com.bookclub.app.feature.clubs.models.ClubBookPolicy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.books.models.ClubBookSearchRequestGate
import com.bookclub.app.feature.clubs.books.components.*
import com.bookclub.app.feature.clubs.list.components.ClubBookLimitExplanation
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.search.store.SearchViewModel
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Native holder for SwiftUI View @State and its extension concerns; it owns no session. */
internal class ClubBookPickerViewState(val clubID: String, val service: ClubService, val searchService: BookSearchService,
    existingBookIDs: Set<String>, previewTerm: String) {
    val termState = mutableStateOf(previewTerm)
    var term by termState
    var results by mutableStateOf<List<BookSearchItem>>(emptyList())
    var isSearching by mutableStateOf(false)
    var hasSearched by mutableStateOf(false)
    var addingID by mutableStateOf<String?>(null)
    val errorMessageState = mutableStateOf<String?>(null)
    var errorMessage by errorMessageState
    var searchTask: Job? = null
    val searchGate = ClubBookSearchRequestGate()
    var addingPastRead by mutableStateOf(false)
    var addingMutationID: String? = null
    var addingMutationKey: String? = null
    val pastReadSetupItem = mutableStateOf<BookSearchItem?>(null)
    var knownBookIDs by mutableStateOf(existingBookIDs)
    var knownExternalBookIDs by mutableStateOf<Set<String>>(emptySet())
    val detailItem = mutableStateOf<BookSearchItem?>(null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubBookPickerView(clubID: String, service: ClubService, searchService: BookSearchService,
    existingBookIDs: Set<String>, clubBookPolicy: ClubBookPolicy?, canAddClubBook: Boolean, canAddPastRead: Boolean,
    onCapacityReached: suspend () -> Unit, onAdded: (APIClubBook) -> Unit,
    previewResults: List<BookSearchItem> = emptyList(), previewTerm: String = "", previewPastRead: Boolean? = null) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val dismiss = LocalDismiss.current
    val state = remember(clubID, service, searchService) { ClubBookPickerViewState(clubID, service, searchService, existingBookIDs, previewTerm) }
    val detailModel = remember(searchService) { SearchViewModel(searchService) }
    val scope = rememberCoroutineScope()
    val latestAdded by rememberUpdatedState(onAdded)
    val latestCapacity by rememberUpdatedState(onCapacityReached)
    DisposableEffect(state) { onDispose { state.cancelSearch() } }
    LaunchedEffect(Unit) {
        previewPastRead?.let { state.addingPastRead = it }
        if (previewResults.isNotEmpty()) { state.results = previewResults; state.hasSearched = true }
    }
    ClubBookPickerSheets(clubID, service, copy, state.pastReadSetupItem, state.errorMessageState,
        onSubmitPastRead = { item, completion, omitted, date -> state.submitPastRead(item, completion, omitted, date, canAddPastRead, copy, latestCapacity, latestAdded) }) {
        ClubBookPickerDetailDestination(state.detailItem, detailModel) {
            Scaffold(topBar = {
                CenterAlignedTopAppBar(title = { Text(copy.text(if (state.addingPastRead) "clubAddPastReadTitle" else "clubAddBookTitle"), style = BookclubThemeValues.type.labelBold) },
                    actions = { ClubBookPickerToolbar(copy, dismiss) })
            }) { insets -> Box(Modifier.padding(insets)) {
                BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
                    Text(copy.text(if (state.addingPastRead) "clubAddPastReadTitle" else "clubAddBookTitle"), style = BookclubThemeValues.type.headlineMedium)
                    if (state.errorMessage != null && clubBookPolicy?.isAtCapacity != true) BookclubNotice(state.errorMessage!!, true)
                    if (canAddPastRead) ClubBookCollectionTabs(
                        selected = if (state.addingPastRead) ClubBookCollectionTab.PastRead else ClubBookCollectionTab.ToRead,
                        copy = copy, enabled = state.addingID == null,
                        onSelect = { state.addingPastRead = it == ClubBookCollectionTab.PastRead })
                    if (clubBookPolicy?.isAtCapacity == true && !state.addingPastRead) ClubBookLimitExplanation(copy, clubBookPolicy.maxAvailableClubBooks)
                    if (!state.addingPastRead && clubBookPolicy?.isAtCapacity == true) BookclubNotice(state.errorMessage ?: copy.text("clubBookFull"), true)
                    else if (state.addingPastRead || canAddClubBook) {
                        if (clubBookPolicy?.isAtCapacity == true) state.errorMessage?.let { BookclubNotice(it, true) }
                        ClubBookPickerSearchSection(copy, state.addingPastRead, state.termState, state.results, state.isSearching, state.hasSearched,
                            state.knownBookIDs, state.knownExternalBookIDs, state.addingID,
                            { state.search(copy, scope) }, { item -> service.scope.launch { state.add(item, canAddClubBook, canAddPastRead, copy, latestCapacity, latestAdded, dismiss) } },
                            { state.detailItem.value = it })
                    } else if (state.errorMessage == null) BookclubNotice(copy.text("clubClosedNotice"), false)
                }
            } }
        }
    }
}
