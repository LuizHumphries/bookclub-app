package com.bookclub.app.feature.readinginsights.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.advancedStatsLoadFailed
import com.bookclub.app.core.copy.advancedStatsLoading
import com.bookclub.app.core.copy.advancedStatsRangeAction
import com.bookclub.app.core.copy.advancedStatsRangeLabel
import com.bookclub.app.core.copy.advancedStatsTitle
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.advancedStatsGenres
import com.bookclub.app.core.copy.advancedStatsAuthors
import com.bookclub.app.core.copy.advancedStatsNoBreakdown
import com.bookclub.app.app.LocalPerkScreenDismiss
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.readinginsights.components.AdvancedStatsGoalsSection
import com.bookclub.app.feature.readinginsights.components.AdvancedStatsMonthlySection
import com.bookclub.app.feature.readinginsights.components.AdvancedStatsRangeSheet
import com.bookclub.app.feature.readinginsights.components.AdvancedStatsRatingsSection
import com.bookclub.app.feature.readinginsights.components.AdvancedStatsSummaryCard
import com.bookclub.app.feature.readinginsights.components.ReadingInsightRankSection
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubDetailScaffold
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import kotlinx.coroutines.launch

@Composable
internal fun AdvancedStatsView(store: ReadingInsightsStore) {
    val productCopy = LocalProductCopy.current
    val language = LocalProductLanguage.current
    val copy = productCopy.bookclubCopy(language)
    val dismiss = LocalPerkScreenDismiss.current
    val state by store.state.collectAsState()
    val scope = rememberCoroutineScope()
    var choosingRange by remember { mutableStateOf(false) }
    LaunchedEffect(store) { store.refreshStats() }

    BookclubDetailScaffold(
        title = copy.advancedStatsTitle,
        backLabel = copy.text("backAction"),
        onBack = dismiss,
    ) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.None,
            modifier = Modifier.testTag("advanced-stats.content"),
            isRefreshing = state.isLoadingStats && state.stats != null,
            onRefresh = { scope.launch { store.refreshStats() } },
        ) {
        val stats = state.stats
        if (stats != null) {
            BookclubButton(
                label = copy.advancedStatsRangeLabel(stats.from, stats.to),
                onClick = { choosingRange = true },
                variant = BookclubButtonVariant.Tonal,
                size = BookclubButtonSize.Medium,
                modifier = Modifier.testTag("advanced-stats.range.open").semantics {
                    contentDescription = copy.advancedStatsRangeAction
                },
            )
            if (state.statsFailed) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubNotice(copy.advancedStatsLoadFailed, isError = true)
                    BookclubButton(copy.retryAction, { scope.launch { store.refreshStats() } },
                        modifier = Modifier.testTag("advanced-stats.retry"), size = BookclubButtonSize.Medium)
                }
            }
            AdvancedStatsSummaryCard(stats, copy)
            AdvancedStatsMonthlySection(stats.monthly, copy)
            ReadingInsightRankSection(copy.advancedStatsGenres, stats.genres, copy.advancedStatsNoBreakdown, copy, "advanced-stats.genres")
            ReadingInsightRankSection(copy.advancedStatsAuthors, stats.authors, copy.advancedStatsNoBreakdown, copy, "advanced-stats.authors")
            AdvancedStatsRatingsSection(stats.ratingDistribution, copy)
            AdvancedStatsGoalsSection(stats.goalHistory, copy)
        } else if (state.statsFailed) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                BookclubNotice(copy.advancedStatsLoadFailed, isError = true)
                BookclubButton(copy.retryAction, { scope.launch { store.refreshStats() } },
                    modifier = Modifier.testTag("advanced-stats.retry"), size = BookclubButtonSize.Medium)
            }
        } else {
            BookclubSkeletonLine(BookclubThemeValues.type.headlineSmall, label = copy.advancedStatsLoading)
        }
        }
    }

    if (choosingRange && state.stats != null) {
        AdvancedStatsRangeSheet(
            range = state.stats!!.range,
            copy = copy,
            onApply = { range -> choosingRange = false; scope.launch { store.loadStats(range) } },
            onCancel = { choosingRange = false },
        )
    }
}
