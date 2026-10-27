package com.bookclub.app.feature.clubs.books

import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.localizedAPIErrorMessage
import com.bookclub.app.feature.clubs.books.models.ClubBookSearchRequestGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal fun ClubBookPickerViewState.search(copy: BookclubCopy, scope: CoroutineScope) {
    val query = term.trim()
    if (query.length < 2) return
    when (val decision = searchGate.begin(query)) {
        ClubBookSearchRequestGate.Decision.InFlight -> return
        is ClubBookSearchRequestGate.Decision.Cached -> { searchTask?.cancel(); searchTask = null; results = decision.results; isSearching = false; hasSearched = true; errorMessage = null }
        is ClubBookSearchRequestGate.Decision.Start -> {
            searchTask?.cancel(); isSearching = true; hasSearched = true; errorMessage = null
            searchTask = scope.launch {
                try {
                    val items = searchService.search(query, 1).items
                    if (!searchGate.complete(query, decision.generation, items)) return@launch
                    results = items; isSearching = false; errorMessage = null; searchTask = null
                } catch (error: CancellationException) { throw error
                } catch (error: Throwable) {
                    if (!searchGate.fail(query, decision.generation)) return@launch
                    results = emptyList(); isSearching = false; errorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubBookSearchFailed")); searchTask = null
                }
            }
        }
    }
}
internal fun ClubBookPickerViewState.cancelSearch() { searchGate.cancel(); searchTask?.cancel(); searchTask = null; isSearching = false }
