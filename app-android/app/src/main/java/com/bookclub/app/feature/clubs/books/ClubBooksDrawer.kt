package com.bookclub.app.feature.clubs.books

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.ClubBookRowCard
import com.bookclub.app.ui.clubCapabilities
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubViewModeToggle
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.latestOpenReadings
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBooksDrawer(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    var showsGrid by remember(clubId) { mutableStateOf(false) }
    var selectedTab by remember(clubId) { mutableStateOf(ClubBookCollectionTab.ToRead) }

    ClubSheetColumn {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                copy.text("clubBooksTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineMedium,
            )
            BookclubIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = copy.text("closeAction", language),
                onClick = actions.dismissSheet,
            )
        }

        if (snapshot == null) {
            BookclubNotice(copy.text("clubLoadFailed", language), true)
        } else {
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
                                    ClubBookRowCard(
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
                            ClubBookRowCard(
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
    }
}

internal enum class ClubBookCollectionTab {
    ToRead,
    PastRead,
}

@Composable
internal fun ClubBookCollectionTabs(
    selected: ClubBookCollectionTab,
    copy: ProductCopy,
    language: ProductLanguage,
    enabled: Boolean = true,
    onSelect: (ClubBookCollectionTab) -> Unit,
) {
    val colors = BookclubThemeValues.colors
    val shape = RoundedCornerShape(BookclubRadius.pill)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = colors.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BookclubRadius.hairline),
        ) {
            ClubBookCollectionTabButton(
                label = copy.text("clubAddBookMode", language),
                selected = selected == ClubBookCollectionTab.ToRead,
                selectedFill = colors.primaryFixed,
                selectedInk = colors.onPrimaryFixedVariant,
                shape = shape,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = { onSelect(ClubBookCollectionTab.ToRead) },
            )
            ClubBookCollectionTabButton(
                label = copy.text("clubPastReadsTitle", language),
                selected = selected == ClubBookCollectionTab.PastRead,
                selectedFill = colors.tertiary,
                selectedInk = colors.onTertiary,
                shape = shape,
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = { onSelect(ClubBookCollectionTab.PastRead) },
            )
        }
    }
}

@Composable
private fun ClubBookCollectionTabButton(
    label: String,
    selected: Boolean,
    selectedFill: androidx.compose.ui.graphics.Color,
    selectedInk: androidx.compose.ui.graphics.Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .alpha(if (enabled) BookclubLayout.fullAlpha else BookclubLayout.disabledAlpha)
            .background(if (selected) selectedFill else androidx.compose.ui.graphics.Color.Transparent, shape)
            .bookclubSelectable(
                selected = selected,
                enabled = enabled,
                role = Role.Tab,
                shape = shape,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = BookclubSpace.stackSm),
            style = BookclubThemeValues.type.labelBold,
            color = if (selected) selectedInk else BookclubThemeValues.colors.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
