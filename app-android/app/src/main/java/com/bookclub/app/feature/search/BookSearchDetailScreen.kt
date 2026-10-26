package com.bookclub.app.feature.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.communitynotes.CommunityNotesSection
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubRatingBadge
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * The book details body, hosted by the caller's page or sheet column. [showsAddAction] false hides
 * every path to an add action (the Add button and author results), which is how the club picker
 * shows a book without leaving its own add flow.
 */
@Composable
internal fun ColumnScope.BookSearchDetailScreen(
    item: BookSearchItem,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    showsAddAction: Boolean,
    onBack: () -> Unit,
) {
    val language = state.language
    val owned = isOwned(item, state.product.library.entries) || item.id in state.product.search.addedIds
    val adding = state.product.search.addingId == item.id
    run {
        BookclubBackHeader(copy.text("backAction", language), onBack)
        Text(copy.text("searchDetailsTitle", language), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
        SearchDetailHeader(
            item = item,
            copy = copy,
            language = language,
            showsAddAction = showsAddAction,
            onSelectAuthor = { actions.openAuthorBooks(it) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            item.publisher.takeIf(String::isNotBlank)?.let {
                SearchDetailFact(copy.text("searchPublisherLabel", language), it, Modifier.weight(1f))
            }
            item.publishedYear?.let {
                SearchDetailFact(copy.text("searchPublishedLabel", language), it, Modifier.weight(1f))
            }
            item.pageCount?.takeIf { it > 0 }?.let {
                SearchDetailFact(
                    copy.text("searchPagesLabel", language),
                    copy.text("searchPageCount", language, parameters = mapOf("pages" to it.toString())),
                    Modifier.weight(1f),
                )
            }
        }
        item.readableDescription?.let {
            BookclubSectionTitle(copy.text("searchDescriptionTitle", language))
            Text(it, style = BookclubThemeValues.type.bodyMedium)
        }
        item.isbnLine?.let { SearchDetailLine(copy.text("searchIsbnLabel", language), it) }
        item.language?.takeIf(String::isNotBlank)?.let { SearchDetailLine(copy.text("searchLanguageLabel", language), it.uppercase()) }
        (item.mainCategory?.takeIf(String::isNotBlank) ?: item.categories.firstOrNull())?.let {
            SearchDetailLine(copy.text("searchCategoryLabel", language), copy.libraryCategoryLabel(it, language))
        }
        if (item.categories.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                item.categories.forEach { category ->
                    BookclubStatusBadge(copy.libraryCategoryLabel(category, language))
                }
            }
        }
        item.communityRating?.let { BookclubCommunityRating(it, copy, language) }
        item.averageRating?.value?.let { rating ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                BookclubRatingBadge(rating)
                item.ratingsCount?.takeIf { it > 0 }?.let { count ->
                    Text(
                        copy.text(
                            "searchRatingCount",
                            language,
                            variant = if (count == 1) 1 else 2,
                            parameters = mapOf("count" to count.toString()),
                        ),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
            }
        }
        // Only a row the API already stores has a book id to ask about.
        if (item.existsLocally == true && item.bookID != null) {
            CommunityNotesSection(item.bookID, state, copy, actions, allowsReport = showsAddAction)
        }
        BookSourceAttribution(source = item.source, copy = copy, language = language)
        if (showsAddAction) {
            SearchDetailAddButton(
                copy = copy,
                language = language,
                isAdded = owned,
                isAdding = adding,
                isDisabled = owned || adding || state.product.search.addingId != null || !item.isAddable,
                onAdd = { actions.addSearchBook(item.id) },
            )
        }
    }
}
