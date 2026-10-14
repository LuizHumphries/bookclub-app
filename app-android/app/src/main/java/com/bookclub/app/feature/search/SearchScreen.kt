package com.bookclub.app.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.item
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.catalog.SearchBook
import com.bookclub.app.feature.userbook.isOwned
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubRatingBadge
import com.bookclub.app.ui.components.BookclubSearchField
import com.bookclub.app.ui.components.BookclubSearchLoadingRows
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubIconSize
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
                        SearchResultCard(item, state, copy, actions)
                    }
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

@Composable
internal fun SearchLoadingState(label: String) {
    BookclubSearchLoadingRows(label)
}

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
            search.isSearching -> SearchLoadingState(copy.text("searchLoading", language))
            results.isNotEmpty() -> Column(
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)
            ) {
                results.forEach { item -> SearchResultCard(item, state, copy, actions) }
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

@Composable
private fun SearchResultCard(
    item: SearchBook,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val search = state.product.search
    val owned = isOwned(item, state.product.library.entries) || item.id in search.addedIds
    val adding = search.addingId == item.id
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            BookclubCover(
                item.title,
                item.normalizedCoverUrl,
                width = BookclubCoverMetric.smallWidth,
                onClick = { actions.openSearchDetail(item.id) },
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(
                        Modifier.weight(1f).bookclubPress(role = Role.Button) { actions.openSearchDetail(item.id) },
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Text(item.title, style = BookclubThemeValues.type.headlineSmall)
                        Text(
                            item.authorLine,
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                            maxLines = 2,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1), verticalAlignment = Alignment.CenterVertically) {
                            item.pageCount?.takeIf { it > 0 }?.let {
                                Text(
                                    copy.text("searchPageCount", language, parameters = mapOf("pages" to it.toString())),
                                    style = BookclubThemeValues.type.labelSmall,
                                    color = BookclubThemeValues.colors.onSurfaceVariant,
                                )
                            }
                            item.averageRatingValue?.let { BookclubRatingBadge(it) }
                        }
                    }
                    // The button is taller than one title line; pull it up so its centre sits on the title line.
                    val titleLine = with(LocalDensity.current) { BookclubThemeValues.type.headlineSmall.lineHeight.toDp() }
                    BookclubIconButton(
                        icon = Icons.Outlined.Info,
                        contentDescription = copy.text("searchDetailsAction", language),
                        onClick = { actions.openSearchDetail(item.id) },
                        modifier = Modifier.offset(y = (titleLine - BookclubSpace.minimumTouchTarget) / 2),
                        tint = BookclubThemeValues.colors.primary,
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Weighted without fill: the Add action is measured first so a wide rating or a large font scale can never squeeze it out.
                    item.communityRating?.let {
                        BookclubCommunityRating(it, copy, language, Modifier.weight(1f, fill = false))
                    } ?: Spacer(Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(BookclubSpace.s1))
                    SearchAddControl(item, owned, adding, search.addingId != null, copy, language, actions)
                }
            }
        }
    }
}

@Composable
private fun SearchAddControl(
    item: SearchBook,
    owned: Boolean,
    adding: Boolean,
    addingAny: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    when {
        owned -> Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = BookclubThemeValues.colors.primary,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
            )
            Spacer(Modifier.width(BookclubSpace.micro))
            Text(copy.text("searchAdded", language), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary)
        }
        adding -> CircularProgressIndicator(Modifier.size(BookclubIconSize.extraLarge), color = BookclubThemeValues.colors.primary)
        item.isAddable -> BookclubButton(
            label = copy.text("searchAddAction", language),
            onClick = { actions.addSearchBook(item.id) },
            modifier = Modifier.testTag("search.add.${item.id}"),
            enabled = !addingAny,
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Small,
            fullWidth = false,
        )
        else -> Text(
            copy.text("searchNotAddable", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
