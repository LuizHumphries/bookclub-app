package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.feature.clubs.detail.models.latestOpenReadings
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubViewModeToggle
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookCollectionDrawerContent(
    clubId: String,
    snapshot: ClubSnapshot,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    var showsGrid by remember(clubId) { mutableStateOf(false) }
    var selectedTab by remember(clubId) { mutableStateOf(ClubBookCollectionTab.ToRead) }
    val orderedBooks = snapshot.books.sortedBy {
        if (it.state == "available") 0 else if (it.state == "archived") 2 else if (it.state == "past_read") 3 else 1
    }
    val currentBooks = orderedBooks.filter { it.state != "past_read" }
    val pastBooks = orderedBooks.filter { it.state == "past_read" }
    val counts = latestOpenReadings(snapshot.readings)
        .values
        .groupingBy { it.clubBookId }
        .eachCount()
    val leaderId = counts.entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .firstOrNull()
        ?.key
    val capabilities = clubCapabilities(snapshot)

    if (orderedBooks.isEmpty()) {
        // intentionally no CTA: this drawer only exposes the existing collection; Club detail owns Add book.
        BookclubEmptyState(
            title = copy.text("clubNoBooksTitle", language),
            body = copy.text("clubNoBooks", language),
            icon = Icons.Outlined.AutoStories,
            accent = BookclubThemeValues.accents.cobalt,
        )
    } else {
        val hasBothCategories = currentBooks.isNotEmpty() && pastBooks.isNotEmpty()
        val visibleTab = if (hasBothCategories) {
            selectedTab
        } else if (currentBooks.isEmpty()) {
            ClubBookCollectionTab.PastRead
        } else {
            ClubBookCollectionTab.ToRead
        }
        val visibleBooks = if (visibleTab == ClubBookCollectionTab.PastRead) pastBooks else currentBooks

        if (hasBothCategories) {
            ClubBookCollectionTabs(
                selected = selectedTab,
                copy = copy,
                language = language,
                onSelect = { selectedTab = it },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            BookclubViewModeToggle(
                showsGrid = showsGrid,
                gridLabel = copy.text("libraryGridView", language),
                listLabel = copy.text("libraryListView", language),
                onGridSelected = { showsGrid = true },
                onListSelected = { showsGrid = false },
            )
        }

        if (showsGrid) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap)) {
                visibleBooks.chunked(BookclubLibraryCardMetric.gridColumnCount).forEach { rowBooks ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap),
                        verticalAlignment = Alignment.Top,
                    ) {
                        rowBooks.forEach { book ->
                            ClubBookRow(
                                modifier = Modifier.weight(1f),
                                isGrid = true,
                                snapshot = snapshot, book = book, library = state.product.library.entries,
                                capabilities = capabilities, isMutating = state.product.clubs.isMutating,
                                counts = counts, leaderId = leaderId, copy = copy, language = language,
                                actions = actions,
                                onOpen = {
                                    actions.dismissSheet()
                                    actions.openDetail(com.bookclub.app.app.AppRoute.ClubBook(clubId, book.id))
                                },
                            )
                        }
                        repeat(BookclubLibraryCardMetric.gridColumnCount - rowBooks.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                visibleBooks.forEach { book ->
                    ClubBookRow(
                        isGrid = false,
                        snapshot = snapshot, book = book, library = state.product.library.entries,
                        capabilities = capabilities, isMutating = state.product.clubs.isMutating,
                        counts = counts, leaderId = leaderId, copy = copy, language = language,
                        actions = actions,
                        onOpen = {
                            actions.dismissSheet()
                            actions.openDetail(com.bookclub.app.app.AppRoute.ClubBook(clubId, book.id))
                        },
                    )
                }
            }
        }
    }

}
