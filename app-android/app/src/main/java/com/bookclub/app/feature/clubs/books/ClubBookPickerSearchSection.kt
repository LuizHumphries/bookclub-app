package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.item
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubSearchField
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookPickerSearchSection(
    clubId: String,
    snapshot: ClubSnapshot?,
    addingPastRead: Boolean,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    onDetails: (BookSearchItem) -> Unit,
    onSelectPastRead: (BookSearchItem) -> Unit,
) {
    val language = state.language
    val clubs = state.product.clubs
    BookclubSearchField(
        placeholder = copy.text(if (addingPastRead) "clubAddPastReadTitle" else "clubBookSearchPlaceholder", language),
        value = clubs.bookPickerTerm,
        onValueChange = actions.updateClubBookSearchTerm,
        clearLabel = copy.text("searchClear", language),
        onSubmit = actions.submitClubBookSearch,
    )
    clubs.bookPickerError?.let { BookclubNotice(it, true) }
    when {
        clubs.bookPickerError != null && clubs.bookPickerResults.isEmpty() && !clubs.bookPickerIsSearching -> Unit
        clubs.bookPickerIsSearching && clubs.bookPickerResults.isEmpty() -> ClubBookSearchLoading(copy.text("clubLoading", language))
        clubs.bookPickerResults.isEmpty() && !clubs.bookPickerHasSearched -> BookclubEmptyState(
            // intentionally no CTA: the search field above is the resolving action.
            title = copy.text("clubBooksTitle", language),
            body = copy.text("clubBookSearchEmpty", language),
            icon = Icons.Outlined.AutoStories,
            accent = BookclubThemeValues.accents.amber,
        )
        clubs.bookPickerResults.isEmpty() -> Text(
            copy.text("clubBookSearchNoResults", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        else -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            clubs.bookPickerResults.forEach { item ->
                ClubBookSearchRow(
                    item,
                    snapshot,
                    true,
                    addingPastRead,
                    state,
                    copy,
                    language,
                    actions,
                    clubId,
                    onDetails = { onDetails(item) },
                    onSelectPastRead = { onSelectPastRead(item) },
                )
            }
        }
    }
}
