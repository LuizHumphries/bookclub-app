package com.bookclub.app.feature.userbook

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.item
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.catalog.SearchBook
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.feature.communitynotes.CommunityNotesSection
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubCommunityRating
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubRatingBadge
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun SearchBookDetailScreen(
    searchBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val search = state.product.search
    val item = search.results.firstOrNull { it.id == searchBookId }
        ?: search.authorBooks.results.firstOrNull { it.id == searchBookId }
    val language = state.language
    if (item == null) {
        BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            BookclubNotice(copy.text("searchFailed", language), true)
        }
        return
    }
    BookDetailsContent(item, state, copy, actions)
}

/** The library's "View more details": the same details page, opened from a book the reader owns. */
@Composable
fun LibraryBookDetailScreen(
    userBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val entry = state.product.library.entries.firstOrNull { it.id == userBookId }
    if (entry == null) {
        BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
            BookclubBackHeader(copy.text("backAction", state.language), actions.closeDetail)
            BookclubNotice(copy.text("searchFailed", state.language), true)
        }
        return
    }
    val book = entry.book
    BookDetailsContent(
        SearchBook(
            bookId = book.id,
            source = book.source,
            externalId = book.externalId,
            title = book.title,
            subtitle = book.subtitle,
            authors = book.authors,
            pageCount = book.pageCount.takeIf { it > 0 },
            publisher = book.publisher,
            coverImageUrl = book.coverImageUrl,
            averageRating = book.averageRating,
            ratingsCount = book.ratingsCount,
            description = book.description,
            publishedDate = book.publishedDate,
            mainCategory = book.mainCategory,
            categories = book.categories,
            language = book.language,
            isbn10 = book.isbn10,
            isbn13 = book.isbn13,
            communityRating = book.communityRating,
            existsLocally = true,
        ),
        state,
        copy,
        actions,
    )
}

@Composable
private fun BookDetailsContent(
    item: SearchBook,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        BookDetailsBody(item, state, copy, actions, readOnly = false, onBack = actions.closeDetail)
    }
}

/**
 * The shared details body. [readOnly] hides every path to an add action (the Add button and author
 * results), which is how the club picker shows a book without leaving its own add flow.
 */

@Composable
internal fun ColumnScope.BookDetailsBody(
    item: SearchBook,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    readOnly: Boolean,
    onBack: () -> Unit,
) {
    val language = state.language
    val owned = isOwned(item, state.product.library.entries) || item.id in state.product.search.addedIds
    val adding = state.product.search.addingId == item.id
    run {
        BookclubBackHeader(copy.text("backAction", language), onBack)
        Text(copy.text("searchDetailsTitle", language), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            BookclubCover(
                item.title,
                item.normalizedCoverUrl,
                width = BookclubCoverMetric.largeWidth,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(item.title, style = BookclubThemeValues.type.headlineLarge)
                item.subtitle?.takeIf(String::isNotBlank)?.let {
                    Text(it, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
                }
                if (item.authors.isEmpty() || readOnly) {
                    Text(
                        item.authorLine,
                        style = BookclubThemeValues.type.labelBold,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                } else {
                    item.authors.forEach { author ->
                        Text(
                            author,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = BookclubSpace.minimumTouchTarget)
                                .bookclubPress(role = Role.Button) {
                                    actions.openAuthorBooks(author)
                                }
                                .padding(vertical = BookclubSpace.s1)
                                .semantics {
                                    contentDescription = copy.text(
                                        "searchAuthorAction",
                                        language,
                                        parameters = mapOf("author" to author),
                                    )
                                },
                            style = BookclubThemeValues.type.labelBold,
                            color = BookclubThemeValues.colors.primary,
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            item.publisher.takeIf(String::isNotBlank)?.let {
                DetailFact(copy.text("searchPublisherLabel", language), it, Modifier.weight(1f))
            }
            item.publishedYear?.let {
                DetailFact(copy.text("searchPublishedLabel", language), it, Modifier.weight(1f))
            }
            item.pageCount?.takeIf { it > 0 }?.let {
                DetailFact(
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
        item.isbnLine?.let { DetailLine(copy.text("searchIsbnLabel", language), it) }
        item.language?.takeIf(String::isNotBlank)?.let { DetailLine(copy.text("searchLanguageLabel", language), it.uppercase()) }
        (item.mainCategory?.takeIf(String::isNotBlank) ?: item.categories.firstOrNull())?.let {
            DetailLine(copy.text("searchCategoryLabel", language), copy.libraryCategoryLabel(it, language))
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
        item.averageRatingValue?.let { rating ->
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
        item.communityRating?.let { BookclubCommunityRating(it, copy, language) }
        if (!readOnly) {
            BookclubButton(
                label = when {
                    owned -> copy.text("searchAdded", language)
                    adding -> copy.text("searchAdding", language)
                    else -> copy.text("searchDetailAddAction", language)
                },
                onClick = { actions.addSearchBook(item.id) },
                enabled = !owned && !adding && state.product.search.addingId == null && item.isAddable,
                isLoading = adding,
            )
        }
        // Only a row the API already stores has a book id to ask about.
        if (item.existsLocally == true && item.bookId != null) {
            CommunityNotesSection(item.bookId, state, copy, actions, allowsReport = !readOnly)
        }
    }
}

@Composable
private fun DetailFact(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        Text(value, style = BookclubThemeValues.type.labelBold)
    }
}

@Composable
private fun DetailLine(title: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Text(title, style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
        Text(value, modifier = Modifier.weight(1f), style = BookclubThemeValues.type.bodyMedium)
    }
}

internal fun isOwned(item: SearchBook, entries: List<LibraryEntry>): Boolean = entries.any { entry ->
    item.source == entry.book.source &&
        (item.bookId?.let { it == entry.book.id } == true ||
            (!item.externalId.isNullOrBlank() && item.externalId == entry.book.externalId))
}

internal fun pageLine(copy: ProductCopy, language: ProductLanguage, page: Int, total: Int): String = copy.text(
    "homePageOf",
    language,
    parameters = mapOf("page" to page.toString(), "total" to total.toString()),
)

internal fun clubSummary(
    copy: ProductCopy,
    language: ProductLanguage,
    members: Int,
    books: Int,
): String {
    val memberText = copy.text(
        "clubMemberCount",
        language,
        variant = if (members == 1) 1 else 2,
        parameters = mapOf("count" to members.toString()),
    )
    val bookText = copy.text(
        "clubBookCount",
        language,
        variant = if (books == 1) 1 else 2,
        parameters = mapOf("count" to books.toString()),
    )
    return "$memberText · $bookText"
}
