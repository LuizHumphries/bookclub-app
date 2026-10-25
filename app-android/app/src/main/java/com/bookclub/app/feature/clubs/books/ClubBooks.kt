package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubReading
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.clubs.detail.models.latestOpenReadings
import com.bookclub.app.feature.clubs.models.ClubCapabilities
import com.bookclub.app.feature.sharedreading.models.ClubBookCollectionPresentation
import com.bookclub.app.feature.sharedreading.models.clubBookCollectionPresentation
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBooks(
    snapshot: ClubSnapshot,
    library: List<LibraryBook>,
    capabilities: ClubCapabilities,
    isMutating: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val orderedBooks = snapshot.books.sortedBy {
        if (it.state == "available") 0 else if (it.state == "archived") 2 else if (it.state == "past_read") 3 else 1
    }
    val currentBooks = orderedBooks.filter { it.state != "past_read" }
    val pastBooks = orderedBooks.filter { it.state == "past_read" }
    val presentation = clubBookCollectionPresentation(currentBooks.size)

    if (orderedBooks.isEmpty()) {
        if (capabilities.canAddBook || capabilities.canAddPastRead) {
            BookclubEmptyState(
                title = copy.text("clubNoBooksTitle", language),
                body = copy.text("clubNoBooks", language),
                icon = Icons.Outlined.AutoStories,
                accent = BookclubThemeValues.accents.cobalt,
                action = copy.text("clubAddBookAction", language),
                onAction = { actions.showSheet(ProductSheet.ClubBookPicker(snapshot.club.id)) },
            )
        } else {
            // intentionally no CTA: read-only Club members cannot add a book.
            BookclubEmptyState(
                title = copy.text("clubNoBooksTitle", language),
                body = copy.text("clubNoBooks", language),
                icon = Icons.Outlined.AutoStories,
                accent = BookclubThemeValues.accents.cobalt,
            )
        }
        return
    }

    val latestByMember = latestOpenReadings(snapshot.readings)
    val counts = latestByMember.values.groupingBy(ClubReading::clubBookId).eachCount()
    val leaderId = counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .firstOrNull()?.key

    if (currentBooks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(copy.text("clubAddBookMode", language))
            when (presentation) {
                ClubBookCollectionPresentation.Empty -> Unit
                ClubBookCollectionPresentation.Single -> ClubBookRow(
                    snapshot = snapshot,
                    book = currentBooks.first(),
                    library = library,
                    capabilities = capabilities,
                    isMutating = isMutating,
                    counts = counts,
                    leaderId = leaderId,
                    copy = copy,
                    language = language,
                    actions = actions,
                )
                ClubBookCollectionPresentation.Deck -> {
                    ClubBookDeckCard(
                        books = currentBooks,
                        totalBookCount = currentBooks.size,
                        copy = copy,
                        language = language,
                        onOpen = { actions.showSheet(ProductSheet.ClubBooks(snapshot.club.id)) },
                    )
                }
            }
        }
    }

    if (pastBooks.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(
                title = copy.text("clubPastReadsTitle", language),
                count = pastBooks.size,
            )
            pastBooks.forEach { book ->
                ClubBookRow(
                    snapshot = snapshot,
                    book = book,
                    library = library,
                    capabilities = capabilities,
                    isMutating = isMutating,
                    counts = counts,
                    leaderId = leaderId,
                    copy = copy,
                    language = language,
                    actions = actions,
                )
            }
        }
    }
}
