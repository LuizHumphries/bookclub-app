package com.bookclub.app.feature.readinggoal.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.readingGoalBooksCount
import com.bookclub.app.core.copy.readingGoalEditAction
import com.bookclub.app.core.copy.readingGoalInvitation
import com.bookclub.app.core.copy.readingGoalNoGoal
import com.bookclub.app.core.copy.readingGoalPace
import com.bookclub.app.core.copy.readingGoalReadOnly
import com.bookclub.app.core.copy.readingGoalReached
import com.bookclub.app.core.copy.readingGoalReachedBody
import com.bookclub.app.core.copy.readingGoalSetAction
import com.bookclub.app.core.copy.readingGoalSummary
import com.bookclub.app.feature.readinggoal.models.ReadingGoalSnapshot
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReadingGoalSummaryCard(
    snapshot: ReadingGoalSnapshot,
    isEditable: Boolean,
    copy: ProductCopy,
    onEdit: () -> Unit,
) {
    val language = LocalProductLanguage.current
    val accessibilityLayout = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    BookclubCard(contentPadding = BookclubSpace.s2, contentSpacing = BookclubSpace.s2) {
        if (snapshot.targetBooks != null) {
            val target = snapshot.targetBooks
            val summary = copy.readingGoalSummary(snapshot.finishedCount, target, snapshot.pace, snapshot.isReached, language) +
                if (snapshot.isReached) ". ${copy.readingGoalReached(language)}" else ""
            if (accessibilityLayout) {
                Column(
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                        contentDescription = summary
                    },
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
                ) {
                    goalRing(snapshot, target)
                    ReadingGoalFacts(snapshot, target, copy, language)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
                        contentDescription = summary
                    },
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s3),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    goalRing(snapshot, target)
                    ReadingGoalFacts(snapshot, target, copy, language, Modifier.weight(1f))
                }
            }
        } else {
            Text(
                if (isEditable) copy.readingGoalInvitation(snapshot.year, language) else copy.readingGoalNoGoal(snapshot.year, language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurface,
            )
            if (!isEditable) Text(
                copy.readingGoalReadOnly(snapshot.year, language),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        if (isEditable) {
            BookclubButton(
                label = if (snapshot.hasGoal) copy.readingGoalEditAction(language) else copy.readingGoalSetAction(language),
                onClick = onEdit,
                variant = if (snapshot.hasGoal) BookclubButtonVariant.Tonal else BookclubButtonVariant.Solid,
                size = BookclubButtonSize.Medium,
                modifier = Modifier.testTag("reading-goal.edit"),
            )
        }
    }
}

@Composable
private fun goalRing(snapshot: ReadingGoalSnapshot, target: Int) {
    ReadingGoalRing(if (target > 0) snapshot.finishedCount.toDouble() / target else 0.0) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(snapshot.finishedCount.toString(), style = BookclubThemeValues.type.headlineLarge, color = BookclubThemeValues.colors.primary)
            Text(target.toString(), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReadingGoalFacts(
    snapshot: ReadingGoalSnapshot,
    target: Int,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
) {
    val paceText = snapshot.pace?.let { pace -> copy.readingGoalPace(pace.difference, pace.expectedBooks, language) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
        Text(
            copy.readingGoalBooksCount(snapshot.finishedCount, target, language),
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.onSurface,
        )
        if (snapshot.isReached) {
            Text(copy.readingGoalReached(language), Modifier.testTag("reading-goal.reached"), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.primary)
            Text(
                copy.readingGoalReachedBody(snapshot.finishedCount, snapshot.year, language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else if (paceText != null) {
            Text(paceText, Modifier.testTag("reading-goal.pace"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}
