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
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.readingGoalFailedBody
import com.bookclub.app.core.copy.readingGoalLoading
import com.bookclub.app.core.copy.readingGoalNoFinished
import com.bookclub.app.core.copy.readingGoalNoPlanned
import com.bookclub.app.core.copy.readingGoalPlannedAndFinished
import com.bookclub.app.core.copy.readingGoalPlannedFor
import com.bookclub.app.core.copy.readingGoalReadIn
import com.bookclub.app.core.copy.readingGoalTitle
import com.bookclub.app.feature.readinggoal.components.ReadingGoalBookSection
import com.bookclub.app.feature.readinggoal.components.ReadingGoalEditorSheet
import com.bookclub.app.feature.readinggoal.components.ReadingGoalSummaryCard
import com.bookclub.app.feature.readinggoal.components.ReadingGoalYearSwitcher
import com.bookclub.app.feature.readinggoal.models.ReadingGoalList
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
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
internal fun ReadingGoalView(store: ReadingGoalStore, onOpenBook: (String) -> Unit) {
    val copy = LocalProductCopy.current
    val language = LocalProductLanguage.current
    val dismiss = LocalReadingGoalDismiss.current
    val goal by store.uiState.collectAsState()
    val year = goal.selectedYear.takeIf { it != 0 } ?: store.currentYear
    val snapshot = goal.viewsByYear[year]
    var isEditing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(store) { store.refresh() }
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.Achievements,
        isRefreshing = year in goal.loadingYears && snapshot != null,
        onRefresh = store::refresh,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = copy.text("backAction", language),
                onClick = dismiss,
                modifier = Modifier.size(BookclubSpace.minimumTouchTarget)
                    .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
                tint = BookclubThemeValues.colors.onSurface,
            )
            Text(copy.readingGoalTitle(language), style = BookclubThemeValues.type.headlineLarge, color = BookclubThemeValues.colors.primary)
        }

        ReadingGoalYearSwitcher(
            year = year,
            isCurrent = year == store.currentYear,
            canShowPrevious = year > store.years.first,
            canShowNext = year < store.years.last,
            copy = copy,
            onPrevious = store::showPreviousYear,
            onNext = store::showNextYear,
        )

        when {
            snapshot != null -> {
                ReadingGoalSummaryCard(
                    snapshot = snapshot,
                    isEditable = store.isEditable(year),
                    copy = copy,
                    onEdit = { isEditing = true },
                )
                ReadingGoalBookSection(
                    title = copy.readingGoalReadIn(year, language),
                    emptyText = copy.readingGoalNoFinished(year, language),
                    items = snapshot.finishedBooks.items.map {
                        ReadingGoalBookSection.Item(it.id, it.userBookId, it.title, it.coverUrl)
                    },
                    hasNextPage = snapshot.finishedBooks.hasNextPage,
                    isLoadingMore = year in goal.loadingMoreYears,
                    copy = copy,
                    identifier = "reading-goal.finished",
                    onOpen = onOpenBook,
                    onShowMore = { store.loadMore(year, ReadingGoalList.Finished) },
                )
                ReadingGoalBookSection(
                    title = copy.readingGoalPlannedFor(year, language),
                    emptyText = copy.readingGoalNoPlanned(year, language),
                    items = snapshot.plannedBooks.items.map {
                        ReadingGoalBookSection.Item(it.id, it.userBookId, it.title, it.coverUrl)
                    },
                    hasNextPage = snapshot.plannedBooks.hasNextPage,
                    isLoadingMore = year in goal.loadingMoreYears,
                    copy = copy,
                    identifier = "reading-goal.planned",
                    onOpen = onOpenBook,
                    onShowMore = { store.loadMore(year, ReadingGoalList.Planned) },
                )
                if (snapshot.plannedAndFinished > 0) Text(
                    copy.readingGoalPlannedAndFinished(snapshot.plannedAndFinished, snapshot.year, language),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            year in goal.failedYears -> BookclubEmptyState(
                title = copy.readingGoalTitle(language),
                body = copy.readingGoalFailedBody(language),
                icon = Icons.Outlined.Refresh,
                action = copy.text("retryAction", language),
                onAction = store::retry,
            )
            else -> ReadingGoalLoadingState(copy.readingGoalLoading(language))
        }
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
