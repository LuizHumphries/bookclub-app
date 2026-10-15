package com.bookclub.app.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun AuthorBooksSheet(
    sheet: ProductSheet.AuthorBooks,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val search = state.product.search.authorBooks
    val results = search.results.filter { it.matchesAuthor(sheet.author) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Text(
                copy.text(
                    "searchAuthorBooksTitle",
                    language,
                    parameters = mapOf("author" to sheet.author),
                ),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineLarge,
            )
            BookclubButton(
                copy.text("closeAction", language),
                actions.dismissSheet,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
                fullWidth = false,
            )
        }

        state.product.search.addErrorMessage?.let { BookclubNotice(it, true) }

        when {
            search.errorMessage != null && search.results.isEmpty() ->
                BookclubNotice(search.errorMessage, true)
            search.isSearching && search.results.isEmpty() -> SearchLoadingState(copy.text("searchLoading", language))
            results.isNotEmpty() -> Column(
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)
            ) {
                results.forEach { item ->
                    SearchResultRow(
                        item = item,
                        copy = copy,
                        language = language,
                        isAdded = isOwned(item, state.product.library.entries) || item.id in state.product.search.addedIds,
                        isAdding = state.product.search.addingId == item.id,
                        isAddDisabled = state.product.search.addingId != null,
                        onOpen = { actions.openSearchDetail(item.id) },
                        onAdd = { actions.addSearchBook(item.id) },
                    )
                }
            }
            else -> Text(
                copy.text(
                    "searchNoResults",
                    language,
                    parameters = mapOf("term" to sheet.author),
                ),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }

        when {
            search.isLoadingMore -> Box(
                Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
            }
            search.hasNextPage -> BookclubButton(
                copy.text("searchLoadMore", language),
                actions.loadMoreAuthorBooks,
                variant = BookclubButtonVariant.Ghost,
                size = BookclubButtonSize.Medium,
            )
        }

        Spacer(Modifier.height(BookclubSpace.s2))
    }
}
