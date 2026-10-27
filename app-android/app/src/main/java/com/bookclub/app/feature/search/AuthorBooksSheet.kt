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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.search.store.SearchViewModel
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

/** Local navigation adapter for the iOS SearchViewModel's secondary author search sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorBooksSheet(
    author: String,
    sourceModel: SearchViewModel,
    onDismiss: () -> Unit,
) {
    val copy = LocalProductCopy.current
    val language = LocalProductLanguage.current
    val model = remember(sourceModel, author) { sourceModel.makeSecondarySearchModel() }
    val search by model.state.collectAsState()
    val sourceState by sourceModel.state.collectAsState()
    val results = search.results.filter { it.matchesAuthor(author) }
    val searchError = search.errorMessage
    var selectedItem by remember(sourceModel, author) { mutableStateOf<BookSearchItem?>(null) }

    LaunchedEffect(author, language) {
        model.searchImmediately(forQuery = author, language = language)
    }
    LaunchedEffect(sourceState.addedBook) {
        if (sourceState.addedBook != null) onDismiss()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, modifier = Modifier.semantics { testTagsAsResourceId = true }) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

        selectedItem?.let { item ->
            BookSearchDetailRouteSheet(
                item = item,
                model = sourceModel,
                onBack = { selectedItem = null },
            )
        } ?: Column(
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
                        parameters = mapOf("author" to author),
                    ),
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.headlineLarge,
                )
                BookclubButton(
                    copy.text("closeAction", language),
                    onDismiss,
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
                )
            }

            sourceState.addErrorMessage?.let { BookclubNotice(it, true) }
            when {
                searchError != null && search.results.isEmpty() -> BookclubNotice(searchError, true)
                search.isSearching && search.results.isEmpty() -> SearchLoadingState(copy.text("searchLoading", language))
                results.isNotEmpty() -> Column(
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
                ) {
                    results.forEach { item ->
                        SearchResultRow(
                            item = item,
                            copy = copy,
                            language = language,
                            isAdded = sourceModel.isAdded(item),
                            isAdding = sourceModel.isAdding(item),
                            isAddDisabled = sourceModel.isAddingAny && !sourceModel.isAdding(item),
                            onOpen = { selectedItem = item },
                            onAdd = { sourceModel.add(item, language) },
                        )
                    }
                }
                else -> Text(
                    copy.text(
                        "searchNoResults",
                        language,
                        parameters = mapOf("term" to author),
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
                model.canLoadMore -> BookclubButton(
                    copy.text("searchLoadMore", language),
                    { model.loadMore(language) },
                    variant = BookclubButtonVariant.Ghost,
                    size = BookclubButtonSize.Medium,
                )
            }
            Spacer(Modifier.height(BookclubSpace.s2))
        }
    }
}

@Composable
private fun BookSearchDetailRouteSheet(
    item: BookSearchItem,
    model: SearchViewModel,
    onBack: () -> Unit,
) {
    val copy = LocalProductCopy.current
    val language = LocalProductLanguage.current
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
        BookclubBackHeader(copy.text("backAction", language), onBack)
        BookSearchDetailView(item = item, model = model)
    }
}
