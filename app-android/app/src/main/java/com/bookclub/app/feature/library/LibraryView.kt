package com.bookclub.app.feature.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.R
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.components.LibraryStatsAction
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.plannedYearFailed
import com.bookclub.app.core.product.library.LibraryFilter
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubEmptyStateTone
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubViewModeToggle
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun LibraryView(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    canOpenStats: Boolean,
) {
    val library = state.product.library
    val language = state.language
    var query by remember { mutableStateOf(LibraryQuery()) }
    var isDateRangePickerPresented by remember { mutableStateOf(false) }
    var failedPlannedYearBookId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val onSetPlannedYear: (String, Int?) -> Unit = { id, year ->
        scope.launch {
            try {
                actions.setPlannedYear(year, id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                failedPlannedYearBookId = id
            }
        }
    }
    val categoryOptions = remember(library.entries, language) {
        libraryCategoryOptions(library.entries, copy, language)
    }
    val years = remember(library.entries) {
        (library.entries.mapNotNull { it.selectedLibraryDate?.atZone(ZoneId.systemDefault())?.year } + LocalDate.now().year)
            .distinct()
            .sortedDescending()
    }
    val plannedYears = remember(library.entries) {
        library.entries.filter { it.isWantToRead }
            .mapNotNull { it.userBook.plannedYear }
            .distinct()
            .sorted()
    }
    val entries = libraryEntries(library.entries, library.filter, query)

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        modifier = Modifier.testTag("tab.library.content"),
        isRefreshing = library.isLoading && !library.isInitialLoad,
        onRefresh = { actions.loadProduct(true) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                copy.text("libraryTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineLarge,
            )
            BookclubViewModeToggle(
                showsGrid = library.showsGrid,
                gridLabel = copy.text("libraryGridView", language),
                listLabel = copy.text("libraryListView", language),
                onGridSelected = { actions.setLibraryGrid(true) },
                onListSelected = { actions.setLibraryGrid(false) },
            )
        }

        if (canOpenStats) {
            LibraryStatsAction(copy.bookclubCopy(language), onOpen = { actions.openDetail(AppRoute.AdvancedStats) })
        }

        when {
            library.libraryLoadFailed && library.entries.isEmpty() && !library.isInitialLoad -> BookclubEmptyState(
                title = copy.text("libraryLoadFailedTitle", language),
                body = copy.text("libraryLoadFailed", language),
                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                tone = BookclubEmptyStateTone.Neutral,
                action = copy.text("libraryRetry", language),
                onAction = { actions.loadProduct(true) },
            )
            library.entries.isEmpty() && library.isInitialLoad ->
                LibraryLoadingState(copy.text("libraryLoading", language), library.showsGrid)
            library.entries.isEmpty() -> BookclubEmptyState(
                title = copy.text("libraryEmptyTitle", language),
                body = copy.text("libraryEmptyBody", language),
                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                accent = BookclubThemeValues.accents.moss,
                action = copy.text("addFirstBook", language),
                onAction = { actions.selectTab(AppTab.Search) },
                illustration = R.drawable.library_empty,
            )
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                    LibraryFilterChips(
                        selected = library.filter,
                        label = { libraryFilterLabel(copy, language, it) },
                        accent = { libraryFilterAccent(it) },
                        onSelect = actions.selectLibraryFilter,
                    )
                    LibraryQueryControls(
                        query = query,
                        onQueryChange = { query = it },
                        categories = categoryOptions,
                        years = years,
                        plannedYears = plannedYears,
                        copy = copy,
                        language = language,
                        isDateRangePickerPresented = isDateRangePickerPresented,
                        onDateRangePickerPresentedChange = { isDateRangePickerPresented = it },
                    )
                    if (entries.isEmpty()) {
                        if (query.hasContentFilters &&
                            libraryEntries(library.entries, library.filter, query.withoutContentFilters).isNotEmpty()
                        ) {
                            LibraryQueryEmptyState(copy, language) {
                                query = query.withoutContentFilters
                            }
                        } else {
                            LibraryFilterEmptyState(library.filter, copy, language) { actions.selectTab(AppTab.Search) }
                        }
                    } else if (library.showsGrid) {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap)) {
                            entries.chunked(BookclubLibraryCardMetric.gridColumnCount).forEach { rowEntries ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    rowEntries.forEach { entry ->
                                        LibraryTile(entry, copy, language, Modifier.weight(1f), state.product.streak.today.year, onSetPlannedYear) {
                                            actions.openDetail(AppRoute.PersonalBook(entry.id))
                                        }
                                    }
                                    repeat(BookclubLibraryCardMetric.gridColumnCount - rowEntries.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        LibraryList(entries, copy, language, state.product.streak.today.year, onSetPlannedYear) { id ->
                            actions.openDetail(AppRoute.PersonalBook(id))
                        }
                    }
                }
            }
        }
    }

    failedPlannedYearBookId?.let { id ->
        val dismissAlert = {
            if (state.product.library.operationErrors[id] == copy.plannedYearFailed(language)) {
                actions.clearBookOperationError(id)
            }
            failedPlannedYearBookId = null
        }
        AlertDialog(
            onDismissRequest = dismissAlert,
            title = { Text(copy.plannedYearFailed(language)) },
            confirmButton = {
                TextButton(onClick = dismissAlert) {
                    Text(copy.text("doneAction", language))
                }
            },
        )
    }
}

private fun libraryEntries(
    entries: List<LibraryBook>,
    filter: LibraryFilter,
    query: LibraryQuery = LibraryQuery(),
): List<LibraryBook> = query.applyTo(entries, filter)

private fun libraryFilterLabel(copy: ProductCopy, language: ProductLanguage, filter: LibraryFilter): String = copy.text(
    when (filter) {
        LibraryFilter.Reading -> "libraryFilterReading"
        LibraryFilter.Paused -> "libraryFilterPaused"
        LibraryFilter.OnTheGo -> "libraryFilterOnTheGo"
        LibraryFilter.WantToRead -> "libraryFilterWantToRead"
        LibraryFilter.Finished -> "libraryFilterFinished"
        LibraryFilter.All -> "libraryFilterAll"
    },
    language,
)

/** Status chips use stable filter keys, never localized labels, for accent choice. */
@Composable
private fun libraryFilterAccent(filter: LibraryFilter): BookclubAccent =
    BookclubThemeValues.accents.forKey(
        when (filter) {
            LibraryFilter.Reading -> "reading"
            LibraryFilter.Paused -> "paused"
            LibraryFilter.OnTheGo -> "on_the_go"
            LibraryFilter.WantToRead -> "want_to_read"
            LibraryFilter.Finished -> "finished"
            LibraryFilter.All -> "all"
        },
    )
