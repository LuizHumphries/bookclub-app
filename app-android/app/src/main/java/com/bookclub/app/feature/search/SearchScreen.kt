package com.bookclub.app.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.item
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSearchField
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun SearchScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val search = state.product.search
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        modifier = Modifier.testTag("tab.search.content"),
    ) {
        Text(copy.text("searchTitle", language), style = BookclubThemeValues.type.headlineLarge)
        BookclubSearchField(
            placeholder = copy.text("searchPlaceholder", language),
            value = search.term,
            onValueChange = actions.updateSearchTerm,
            clearLabel = copy.text("searchClear", language),
            onSubmit = actions.submitSearch,
            modifier = Modifier.testTag("search.field"),
        )
        search.addErrorMessage?.let { BookclubNotice(it, true) }

        when {
            search.errorMessage != null && search.results.isEmpty() -> BookclubNotice(search.errorMessage, true)
            search.isSearching && search.results.isEmpty() ->
                SearchLoadingState(copy.text("searchLoading", language))
            search.results.isNotEmpty() -> {
                search.errorMessage?.let { BookclubNotice(it, true) }
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    search.results.forEach { item ->
                        SearchResultRow(
                            item = item,
                            copy = copy,
                            language = language,
                            isAdded = isOwned(item, state.product.library.entries) || item.id in search.addedIds,
                            isAdding = search.addingId == item.id,
                            isAddDisabled = search.addingId != null,
                            onOpen = { actions.openSearchDetail(item.id) },
                            onAdd = { actions.addSearchBook(item.id) },
                        )
                    }
                    BookSourceAttributionList(items = search.results, copy = copy, language = language)
                }
                when {
                    search.isLoadingMore -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
                    }
                    search.hasNextPage -> BookclubButton(
                        copy.text("searchLoadMore", language),
                        actions.loadMoreSearch,
                        variant = BookclubButtonVariant.Ghost,
                        size = BookclubButtonSize.Medium,
                    )
                }
            }
            search.submittedTerm.isEmpty() -> BookclubEmptyState(
                // intentionally no CTA: typing in the search field above is the resolving action.
                title = copy.text("searchIdleTitle", language),
                body = copy.text("searchIdleBody", language),
                icon = Icons.Outlined.Search,
                accent = BookclubThemeValues.accents.amber,
            )
            else -> Text(
                copy.text(
                    "searchNoResults",
                    language,
                    parameters = mapOf("term" to search.submittedTerm),
                ),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
    }
}
