package com.bookclub.app.feature.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.feature.communitynotes.BookCommunityNotesSection
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.search.store.SearchViewModel
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubRatingBadge
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.components.BookclubPage

/** The selected catalogue result and its Search feature model, as in iOS BookSearchDetailView. */
@Composable
fun BookSearchDetailView(
    item: BookSearchItem,
    model: SearchViewModel,
    showsAddAction: Boolean = true,
) {
    val copy = LocalProductCopy.current
    val language = LocalProductLanguage.current
    val search by model.state.collectAsState()
    var selectedAuthor by remember(item.id) { mutableStateOf<String?>(null) }
    val isAdded = model.isAdded(item)
    val isAdding = model.isAdding(item)

    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        SearchDetailHeader(
            item = item,
            copy = copy,
            language = language,
            showsAddAction = showsAddAction,
            onSelectAuthor = { selectedAuthor = it },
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
        item.language?.takeIf(String::isNotBlank)?.let {
            SearchDetailLine(copy.text("searchLanguageLabel", language), it.uppercase())
        }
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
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
        if (item.existsLocally == true && item.bookID != null) {
            BookCommunityNotesSection(bookID = item.bookID)
        }
        BookSourceAttribution(source = item.source, copy = copy, language = language)
        if (showsAddAction) {
            SearchDetailAddButton(
                copy = copy,
                language = language,
                isAdded = isAdded,
                isAdding = isAdding,
                isDisabled = isAdded || isAdding || (search.addingID != null && !isAdding) || !item.isAddable,
                onAdd = { model.add(item, language) },
            )
        }
    }

    selectedAuthor?.let { author ->
        AuthorBooksSheet(
            author = author,
            sourceModel = model,
            onDismiss = { selectedAuthor = null },
        )
    }
}
