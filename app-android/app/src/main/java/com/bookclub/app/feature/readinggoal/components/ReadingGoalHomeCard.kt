package com.bookclub.app.feature.readinggoal.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.readingGoalBooksCount
import com.bookclub.app.core.copy.readingGoalHomeTitle
import com.bookclub.app.core.copy.readingGoalInvitation
import com.bookclub.app.core.copy.readingGoalLoading
import com.bookclub.app.core.copy.readingGoalPace
import com.bookclub.app.core.copy.readingGoalReached
import com.bookclub.app.core.copy.readingGoalSummary
import com.bookclub.app.feature.readinggoal.models.ReadingGoalSnapshot
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubReadingGoalRingMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReadingGoalHomeCard(
    store: ReadingGoalStore,
    copy: ProductCopy,
    onOpen: () -> Unit,
) {
    val goal by store.uiState.collectAsState()
    val language = LocalProductLanguage.current
    val snapshot = goal.viewsByYear[store.currentYear]
    when {
        snapshot != null -> ReadingGoalHomeCard(snapshot, copy, language, onOpen)
        store.isInitialLoading -> BookclubCard(
            contentPadding = BookclubSpace.zero,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = copy.readingGoalLoading(language)
            },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.stackSm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
            ) {
                Box(
                    Modifier.size(BookclubReadingGoalRingMetric.diameterCompact)
                        .background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                    BookclubSkeletonLine(BookclubThemeValues.type.headlineSmall)
                    BookclubSkeletonLine(BookclubThemeValues.type.labelSmall, width = BookclubSpace.s6 * 2 + BookclubSpace.s4 + BookclubSpace.s2)
                }
            }
        }
    }
}

@Composable
private fun ReadingGoalHomeCard(
    snapshot: ReadingGoalSnapshot,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
) {
    val target = snapshot.targetBooks
    val title = copy.readingGoalHomeTitle(snapshot.year, language)
    val summary = if (target == null) {
        "$title. ${copy.readingGoalInvitation(snapshot.year, language)}"
    } else {
        "$title. ${copy.readingGoalSummary(snapshot.finishedCount, target, snapshot.pace, snapshot.isReached, language)}"
    }
    val accessibilityLayout = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    BookclubCard(
        onClick = onOpen,
        contentPadding = BookclubSpace.zero,
        modifier = Modifier.testTag("home.reading-goal.card")
            .semantics(mergeDescendants = true) { contentDescription = summary },
    ) {
        if (accessibilityLayout) {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)
                    .padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.stackSm),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
            ) {
                ring(snapshot)
                text(snapshot, copy, language)
                chevron()
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = BookclubSpace.minimumTouchTarget)
                    .padding(horizontal = BookclubSpace.s2, vertical = BookclubSpace.stackSm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
            ) {
                ring(snapshot)
                text(snapshot, copy, language, Modifier.weight(1f))
                Spacer(Modifier.size(BookclubSpace.s1))
                chevron()
            }
        }
    }
}

@Composable
private fun ring(snapshot: ReadingGoalSnapshot) {
    val target = snapshot.targetBooks
    ReadingGoalRing(
        fraction = if (target == null || target == 0) 0.0 else snapshot.finishedCount.toDouble() / target,
        isCompact = true,
    ) {
        Icon(
            imageVector = if (target == null) Icons.Outlined.Add else Icons.AutoMirrored.Outlined.MenuBook,
            contentDescription = null,
            tint = BookclubThemeValues.colors.primary,
        )
    }
}

@Composable
private fun text(
    snapshot: ReadingGoalSnapshot,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
) {
    val target = snapshot.targetBooks
    val title = copy.readingGoalHomeTitle(snapshot.year, language)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
        Text(title, style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.primary)
        if (target != null) {
            Text(copy.readingGoalBooksCount(snapshot.finishedCount, target, language), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurface)
            if (snapshot.isReached) {
                Text(copy.readingGoalReached(language), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            } else snapshot.pace?.let { pace ->
                Text(copy.readingGoalPace(pace.difference, pace.expectedBooks, language), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
        } else Text(
            copy.readingGoalInvitation(snapshot.year, language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
    }
}

@Composable
private fun chevron() {
    Icon(Icons.AutoMirrored.Outlined.ArrowForwardIos, contentDescription = null, tint = BookclubThemeValues.colors.onSurfaceVariant)
}
