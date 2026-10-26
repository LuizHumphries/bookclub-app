package com.bookclub.app.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.feature.search.store.SearchViewModel
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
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

/** Search inputs and results owned by [SearchViewModel]; Compose supplies the route callback. */
@Composable
fun SearchView(
    model: SearchViewModel,
    onOpenDetail: (String) -> Unit,
) {
    val copy = LocalProductCopy.current
    val language = LocalProductLanguage.current
    val search by model.state.collectAsState()
    val searchError = search.errorMessage
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        modifier = Modifier.testTag("tab.search.content"),
    ) {
        Text(copy.text("searchTitle", language), style = BookclubThemeValues.type.headlineLarge)
        BookclubSearchField(
            placeholder = copy.text("searchPlaceholder", language),
            value = search.term,
            onValueChange = { model.termChanged(it, language) },
            clearLabel = copy.text("searchClear", language),
            onSubmit = { model.submit(language) },
            modifier = Modifier.testTag("search.field"),
        )
        search.addErrorMessage?.let { BookclubNotice(it, true) }

        when {
            searchError != null && search.results.isEmpty() -> BookclubNotice(searchError, true)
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
                            isAdded = model.isAdded(item),
                            isAdding = model.isAdding(item),
                            isAddDisabled = model.isAddingAny && !model.isAdding(item),
                            onOpen = { onOpenDetail(item.id) },
                            onAdd = { model.add(item, language) },
                        )
                    }
                    BookSourceAttributionList(items = search.results, copy = copy, language = language)
                }
                when {
                    search.isLoadingMore -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
                    }
                    model.canLoadMore -> BookclubButton(
                        copy.text("searchLoadMore", language),
                        { model.loadMore(language) },
                        variant = BookclubButtonVariant.Ghost,
                        size = BookclubButtonSize.Medium,
                    )
                }
            }
            search.submittedTerm.isEmpty() -> BookclubEmptyState(
                // Typing in the search field above is the resolving action.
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
