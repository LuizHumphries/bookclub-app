package com.bookclub.app.feature.clubs.books.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubBookPickerSearchSection(copy: BookclubCopy, isPastRead: Boolean, term: MutableState<String>,
    results: List<BookSearchItem>, isSearching: Boolean, hasSearched: Boolean, knownBookIDs: Set<String>,
    knownExternalBookIDs: Set<String>, addingID: String?, onSearch: () -> Unit,
    onAdd: (BookSearchItem) -> Unit, onDetails: (BookSearchItem) -> Unit) {
    BookclubSearchField(copy.text(if (isPastRead) "clubAddPastReadTitle" else "clubBookSearchPlaceholder"), term.value,
        { term.value = it }, copy.text("searchClear"), onSearch)
    when {
        isSearching && results.isEmpty() -> ClubBookSearchLoading(copy.text("clubLoading"))
        results.isNotEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            results.forEach { item -> ClubBookSearchRow(item, copy,
                item.bookID.orEmpty() in knownBookIDs || item.externalId?.let { it in knownExternalBookIDs } == true,
                addingID == item.id, addingID != null, copy.text(if (isPastRead) "clubAddToClubAction" else "clubAddBookAction"),
                { onAdd(item) }, { onDetails(item) }) }
        }
        hasSearched -> Text(copy.text("clubBookSearchNoResults"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        else -> BookclubEmptyState(copy.text("clubBooksTitle"), copy.text("clubBookSearchEmpty"), Icons.Outlined.AutoStories, accent = BookclubThemeValues.accents.amber)
    }
}
