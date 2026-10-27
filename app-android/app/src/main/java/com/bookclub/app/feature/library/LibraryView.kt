package com.bookclub.app.feature.library

import com.bookclub.app.feature.library.components.*

import com.bookclub.app.feature.library.models.*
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
import com.bookclub.app.ui.components.BookclubZoomScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.R
import com.bookclub.app.feature.home.HomeRoute
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.components.LibraryStatsAction
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.plannedYearFailed
import com.bookclub.app.feature.library.models.LibraryFilter
import com.bookclub.app.feature.library.models.LibraryQuery
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.loadIfNeeded
import com.bookclub.app.feature.library.store.reload
import com.bookclub.app.feature.library.store.setPlannedYear
import com.bookclub.app.feature.library.store.preferredLibraryFilter
import com.bookclub.app.feature.library.store.entries
import com.bookclub.app.ui.LocalAuthService
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.rememberBookclubRouteState
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubEmptyStateTone
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubViewModeToggle
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubLibraryCardMetric
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.BookclubViewMode
import com.bookclub.app.ui.theme.PageBackdrop
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun LibraryView(
    store: LibraryStore,
    filter: MutableState<LibraryFilter>,
    isFilterRequested: Boolean = false,
    onNavigate: (HomeRoute) -> Unit,
    onOpenBook: (String) -> Unit,
    plannedYearBase: Int = LocalDate.now().year,
    canOpenStats: Boolean = false,
    onOpenStats: () -> Unit = {},
    namespace: BookclubZoomScope? = null,
) {
    val copy: ProductCopy = LocalProductCopy.current
    val language: ProductLanguage = LocalProductLanguage.current
    val libraryState by store.state.collectAsState()
    val viewMode = rememberBookclubRouteState("LibraryView.viewMode") { mutableStateOf(BookclubViewMode.Grid) }
    var hasResolvedInitialFilter by rememberBookclubRouteState("LibraryView.hasResolvedInitialFilter") { mutableStateOf(false) }
    val query = rememberBookclubRouteState("LibraryView.query") { mutableStateOf(LibraryQuery()) }
    var isDateRangePickerPresented by rememberBookclubRouteState("LibraryView.isDateRangePresented") { mutableStateOf(false) }
    var failedPlannedYearBookId by rememberBookclubRouteState("LibraryView.plannedYearFailed") { mutableStateOf<String?>(null) }
    val customRangeStart = rememberBookclubRouteState("LibraryView.customRangeStart") { mutableStateOf(LocalDate.now().minusMonths(1)) }
    val customRangeEnd = rememberBookclubRouteState("LibraryView.customRangeEnd") { mutableStateOf(LocalDate.now()) }
    val scope = rememberCoroutineScope()
    val taskScope = LocalBookclubTaskScope.current
    val auth = LocalAuthService.current
    val featureCopy = copy.bookclubCopy(language)
    val onSetPlannedYear: (String, Int?) -> Unit = { id, year ->
        val accountID = auth.currentUser?.id
        val session = auth.sessionGeneration
        fun isCurrentSession() = auth.currentUser?.id == accountID && auth.sessionGeneration == session
        taskScope.launch {
            try {
                if (!isCurrentSession()) return@launch
                store.setPlannedYear(year, forID = id)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Throwable) {
                if (isCurrentSession()) failedPlannedYearBookId = id
            }
        }
    }
    val entries = libraryState.books
    val categoryOptions = remember(entries, language) {
        libraryCategoryOptions(entries, copy, language)
    }
    val years = remember(entries) {
        (entries.mapNotNull { it.selectedLibraryDate?.atZone(ZoneId.systemDefault())?.year } + LocalDate.now().year)
            .distinct()
            .sortedDescending()
    }
    val plannedYears = remember(entries) {
        entries.filter { it.isWantToRead }
            .mapNotNull { it.userBook.plannedYear }
            .distinct()
            .sorted()
    }
    val visibleEntries = store.entries(filter.value, query.value)

    LaunchedEffect(store) {
        store.loadIfNeeded()
    }

    LaunchedEffect(
        libraryState.books.map(LibraryBook::id),
        libraryState.isLoading,
        libraryState.loadFailed,
        filter.value,
        isFilterRequested,
    ) {
        if (hasResolvedInitialFilter || libraryState.isInitialLoad || libraryState.isLoading || libraryState.loadFailed) {
            return@LaunchedEffect
        }
        if (!isFilterRequested && store.entries(filter.value).isEmpty()) {
            filter.value = store.preferredLibraryFilter
        }
        hasResolvedInitialFilter = true
    }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        modifier = Modifier.testTag("tab.library.content"),
        isRefreshing = libraryState.isLoading && !libraryState.isInitialLoad,
        onRefresh = { scope.launch { store.reload() } },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                copy.text("libraryTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineLarge,
            )
            BookclubViewModeToggle(
                mode = viewMode,
                gridLabel = copy.text("libraryGridView", language),
                listLabel = copy.text("libraryListView", language),
            )
        }

        if (canOpenStats) {
            LibraryStatsAction(copy.bookclubCopy(language), onOpen = onOpenStats)
        }

        when {
            libraryState.loadFailed && entries.isEmpty() && !libraryState.isInitialLoad -> BookclubEmptyState(
                title = copy.text("libraryLoadFailedTitle", language),
                body = copy.text("libraryLoadFailed", language),
                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                tone = BookclubEmptyStateTone.Neutral,
                action = copy.text("libraryRetry", language),
                onAction = { scope.launch { store.reload() } },
            )
            entries.isEmpty() && libraryState.isInitialLoad ->
                LibraryLoadingState(copy.text("libraryLoading", language), viewMode.value == BookclubViewMode.Grid)
            entries.isEmpty() -> BookclubEmptyState(
                title = copy.text("libraryEmptyTitle", language),
                body = copy.text("libraryEmptyBody", language),
                icon = Icons.AutoMirrored.Outlined.LibraryBooks,
                accent = BookclubThemeValues.accents.moss,
                action = copy.text("addFirstBook", language),
                onAction = { onNavigate(HomeRoute.Search) },
                illustration = R.drawable.library_empty,
            )
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
                    LibraryFilterChips(
                        selected = filter.value,
                        label = { libraryFilterLabel(copy, language, it) },
                        accent = { libraryFilterAccent(it) },
                        onSelect = { filter.value = it },
                    )
                    LibraryQueryControls(
                        query = query.value,
                        onQueryChange = { query.value = it },
                        categories = categoryOptions,
                        years = years,
                        plannedYears = plannedYears,
                        customRangeStart = customRangeStart,
                        customRangeEnd = customRangeEnd,
                        copy = copy,
                        language = language,
                        isDateRangePickerPresented = isDateRangePickerPresented,
                        onDateRangePickerPresentedChange = { isDateRangePickerPresented = it },
                    )
                    if (visibleEntries.isEmpty()) {
                        if (query.value.hasContentFilters &&
                            store.entries(filter.value, query.value.withoutContentFilters).isNotEmpty()
                        ) {
                            LibraryQueryEmptyState(copy, language) {
                                query.value = query.value.withoutContentFilters
                            }
                        } else {
                            LibraryFilterEmptyState(filter.value, copy, language) { onNavigate(HomeRoute.Search) }
                        }
                    } else if (viewMode.value == BookclubViewMode.Grid) {
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap)) {
                            visibleEntries.chunked(libraryGridColumns).forEach { rowEntries ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(BookclubLibraryCardMetric.gridGap),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    rowEntries.forEach { entry ->
                                        LibraryTile(
                                            entry = entry,
                                            copy = featureCopy,
                                            modifier = Modifier.weight(1f),
                                            plannedYearBase = plannedYearBase,
                                            onSetPlannedYear = { year -> onSetPlannedYear(entry.id, year) },
                                            namespace = namespace,
                                            onOpen = { onOpenBook(entry.id) },
                                        )
                                    }
                                    repeat(libraryGridColumns - rowEntries.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        LibraryList(
                            entries = visibleEntries,
                            copy = featureCopy,
                            plannedYearBase = plannedYearBase,
                            onSetPlannedYear = onSetPlannedYear,
                            namespace = namespace,
                            onOpenBook = onOpenBook,
                        )
                    }
                }
            }
        }
    }

    failedPlannedYearBookId?.let { id ->
        com.bookclub.app.ui.NativeSheetPresentationEffect()
        val dismissAlert = {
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
