package com.bookclub.app.feature.streak.components

import com.bookclub.app.feature.streak.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.streak.models.FlameTier
import com.bookclub.app.ui.theme.BookclubFlameTiers
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * Streak (tier-coloured flame), reading days and pages as three big numerals on a soft reading-progress
 * wash. While the month loads the two month numerals become spinners of the same size, so the block
 * never changes height; zeros are dimmed, not hidden.
 */
@Composable
internal fun StreakMonthSummaryBlock(
    copy: BookclubCopy,
    streakDays: Int,
    tier: FlameTier,
    readingDays: Int,
    pages: Long,
    isLoading: Boolean,
    isHidden: Boolean,
) {
    val language = copy.language
    val colors = BookclubThemeValues.colors
    val streakLabel = copy.text("streakStatLabel", variant = if (streakDays == 1) 1 else 2)
    val dayLabel = copy.text("streakMonthStatLabels", variant = if (!isLoading && readingDays == 1) 1 else 2)
    val pageLabel = copy.text("streakMonthStatLabels", variant = if (!isLoading && pages == 1L) 3 else 4)
    val spoken = if (isLoading) "$dayLabel, $pageLabel" else streakSummaryText(readingDays, pages, copy, language)
    val flame = BookclubFlameTiers.style(
        if (tier == FlameTier.None) FlameTier.Ember else tier,
        BookclubThemeValues.isDarkTheme,
    ).color ?: colors.secondary
    val muted = colors.onSurfaceVariant.copy(alpha = 0.6f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (isHidden) Modifier.alpha(0f).clearAndSetSemantics { } else Modifier)
            .background(colors.tertiaryTint10, RoundedCornerShape(BookclubRadius.reactionMessage)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StreakSummaryStat(
            value = streakDays.toLong(), label = streakLabel, isLoading = false,
            color = if (streakDays > 0) flame else muted,
            leading = {
                Icon(
                    Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (streakDays > 0) flame else colors.outlineVariant,
                    modifier = Modifier.size(BookclubIconSize.medium),
                )
            },
            modifier = Modifier
                .weight(1f)
                .testTag("home.streak.flame")
                .clearAndSetSemantics { contentDescription = streakHeaderLabel(streakDays, tier, copy, language) },
        )
        StreakSummaryDivider()
        Box(
            Modifier
                .weight(2f)
                .clearAndSetSemantics { contentDescription = spoken }
                .testTag(if (isLoading) "home.streak.summary.loading" else if (isHidden) "home.streak.summary.placeholder" else "home.streak.summary"),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StreakSummaryStat(readingDays.toLong(), dayLabel, isLoading, if (readingDays > 0) colors.tertiary else muted, Modifier.weight(1f))
                StreakSummaryDivider()
                StreakSummaryStat(pages, pageLabel, isLoading, if (pages > 0L) colors.tertiary else muted, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StreakSummaryDivider() {
    Box(Modifier.size(width = 1.dp, height = 28.dp).background(BookclubThemeValues.colors.tertiary.copy(alpha = 0.24f)))
}

@Composable
private fun StreakSummaryStat(
    value: Long,
    label: String,
    isLoading: Boolean,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = BookclubThemeValues.colors
    Column(
        modifier = modifier.padding(vertical = BookclubSpace.micro),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.Primitive.tightGap),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier.alpha(if (isLoading) 0f else 1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.Primitive.tightGap),
            ) {
                leading?.invoke()
                Text(value.toString(), style = BookclubThemeValues.type.headlineMedium, color = color, maxLines = 1)
            }
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = colors.tertiary,
                )
            }
        }
        Text(label, style = BookclubThemeValues.type.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
    }
}
