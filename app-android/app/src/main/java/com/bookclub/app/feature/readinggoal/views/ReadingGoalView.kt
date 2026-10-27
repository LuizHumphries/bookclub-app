package com.bookclub.app.feature.readinggoal.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.readingGoalFailedBody
import com.bookclub.app.core.copy.readingGoalLoading
import com.bookclub.app.core.copy.readingGoalNoFinished
import com.bookclub.app.core.copy.readingGoalNoPlanned
import com.bookclub.app.core.copy.readingGoalPlannedAndFinished
import com.bookclub.app.core.copy.readingGoalPlannedFor
import com.bookclub.app.core.copy.readingGoalReadIn
import com.bookclub.app.core.copy.readingGoalTitle
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.reload
import com.bookclub.app.feature.readinggoal.components.ReadingGoalBooksSheet
import com.bookclub.app.feature.readinggoal.components.ReadingGoalBookSection
import com.bookclub.app.feature.readinggoal.components.ReadingGoalEditorSheet
import com.bookclub.app.feature.readinggoal.components.ReadingGoalSummaryCard
import com.bookclub.app.feature.readinggoal.components.ReadingGoalYearSwitcher
import com.bookclub.app.feature.readinggoal.store.ReadingGoalList
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import kotlinx.coroutines.launch

/** SwiftUI's Environment.dismiss equivalent for the Android navigation host. */
internal val LocalReadingGoalDismiss = staticCompositionLocalOf<() -> Unit> {
    error("ReadingGoal dismissal was not provided")
}

@Composable
internal fun ReadingGoalView(store: ReadingGoalStore, library: LibraryStore, onOpenBook: (String) -> Unit) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalProductLanguage.current)
    val dismiss = LocalReadingGoalDismiss.current
    val goal by store.uiState.collectAsState()
    val year = store.selectedYear
    val snapshot = goal.viewsByYear[year]
    var isEditing by remember { mutableStateOf(false) }
    var isChoosingBooks by remember { mutableStateOf(false) }
    val libraryState by library.state.collectAsState()
    val coroutineScope = com.bookclub.app.ui.LocalBookclubTaskScope.current

    LaunchedEffect(store) { store.refresh() }
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.Achievements,
        isRefreshing = year in goal.loadingYears && snapshot != null,
        onRefresh = { coroutineScope.launch { store.refresh() } },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = copy.text("backAction"),
                onClick = dismiss,
                modifier = Modifier.size(BookclubSpace.tapTarget)
                    .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
                tint = BookclubThemeValues.colors.onSurface,
            )
            Text(copy.readingGoalTitle(), style = BookclubThemeValues.type.headlineLarge, color = BookclubThemeValues.colors.primary)
        }

        ReadingGoalYearSwitcher(
            year = year,
            isCurrent = year == store.currentYear,
            canShowPrevious = year > store.years.first,
            canShowNext = year < store.years.last,
            copy = copy,
            onPrevious = { coroutineScope.launch { store.showPreviousYear() } },
            onNext = { coroutineScope.launch { store.showNextYear() } },
        )

        when {
            snapshot != null -> {
                ReadingGoalSummaryCard(
                    snapshot = snapshot,
                    isEditable = store.isEditable(year),
                    copy = copy,
                    onEdit = { isEditing = true },
                )
                if (snapshot.hasGoal) {
                    Text(copy.text("readingGoalSelectionHint"), style = BookclubThemeValues.type.bodyMedium,
                        color = BookclubThemeValues.colors.onSurfaceVariant)
                    ReadingGoalBookSection(
                        title = copy.text("readingGoalSelectedBooks"),
                        emptyText = copy.text("readingGoalNoSelectedBooks"),
                        items = snapshot.goalBooks.map { ReadingGoalBookSection.Item(it.id, it.userBookId, it.title, it.coverUrl) },
                        hasNextPage = false, isLoadingMore = false, copy = copy,
                        identifier = "reading-goal.selected", onOpen = onOpenBook, onShowMore = {},
                    )
                    if (store.isEditable(year)) BookclubButton(
                        label = copy.text("readingGoalChooseBooks"), onClick = { isChoosingBooks = true },
                        modifier = Modifier.testTag("reading-goal.choose-books"), variant = BookclubButtonVariant.Tonal,
                    )
                }
                ReadingGoalBookSection(
                    title = copy.readingGoalReadIn(year),
                    emptyText = copy.readingGoalNoFinished(year),
                    items = snapshot.finishedBooks.items.map {
                        ReadingGoalBookSection.Item(it.id, it.userBookId, it.title, it.coverUrl)
                    },
                    hasNextPage = snapshot.finishedBooks.hasNextPage,
                    isLoadingMore = year in goal.loadingMoreYears,
                    copy = copy,
                    identifier = "reading-goal.finished",
                    onOpen = onOpenBook,
                    onShowMore = { coroutineScope.launch { store.loadMore(year, ReadingGoalList.Finished) } },
                )

            }
            store.selectedFailed -> BookclubEmptyState(
                title = copy.readingGoalTitle(),
                body = copy.readingGoalFailedBody(),
                icon = Icons.Outlined.Refresh,
                action = copy.text("retryAction"),
                onAction = { coroutineScope.launch { store.retry() } },
            )
            else -> ReadingGoalLoadingState(copy.readingGoalLoading())
        }
    }

    if (isChoosingBooks && snapshot?.targetBooks != null && store.isEditable(year)) {
        ReadingGoalBooksSheet(
            books = libraryState.books, selectedIDs = snapshot.goalBooks.map { it.userBookId }.toSet(),
            isLoading = libraryState.isLoading || (libraryState.isInitialLoad && !libraryState.loadFailed),
            loadFailed = libraryState.loadFailed, onRetry = { coroutineScope.launch { library.reload() } },
            isSaving = goal.isSaving, saveFailed = goal.saveFailed, copy = copy,
            onSave = { ids -> coroutineScope.launch { if (store.save(snapshot.targetBooks, selectedBookIds = ids)) isChoosingBooks = false } },
            onCancel = { isChoosingBooks = false; store.clearSaveFailure() },
        )
    }

    if (isEditing && snapshot != null && store.isEditable(year)) {
        ReadingGoalEditorSheet(
            year = year,
            initialTarget = snapshot.targetBooks,
            isSaving = goal.isSaving,
            saveFailed = goal.saveFailed,
            copy = copy,
            onSave = { target -> coroutineScope.launch { if (store.save(target)) isEditing = false } },
            onRemove = { coroutineScope.launch { if (store.save(0)) isEditing = false } },
            onCancel = {
                isEditing = false
                store.clearSaveFailure()
            },
        )
    }
}

@Composable
private fun ReadingGoalLoadingState(label: String) {
    BookclubCard(
        contentPadding = BookclubSpace.s2,
        contentSpacing = BookclubSpace.zero,
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSkeletonLine(BookclubThemeValues.type.headlineSmall)
            BookclubSkeletonLine(BookclubThemeValues.type.labelSmall, width = 150.dp)
        }
    }
}
