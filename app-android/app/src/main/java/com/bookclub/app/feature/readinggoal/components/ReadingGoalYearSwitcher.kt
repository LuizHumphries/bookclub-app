package com.bookclub.app.feature.readinggoal.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.readingGoalNextYear
import com.bookclub.app.core.copy.readingGoalPreviousYear
import com.bookclub.app.core.copy.readingGoalYearAccessibility
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun ReadingGoalYearSwitcher(
    year: Int,
    isCurrent: Boolean,
    canShowPrevious: Boolean,
    canShowNext: Boolean,
    copy: ProductCopy,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val language = LocalProductLanguage.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        IconButton(
            onClick = onPrevious,
            enabled = canShowPrevious,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = BookclubThemeValues.colors.onSurface,
                disabledContentColor = BookclubThemeValues.colors.onSurface,
            ),
            modifier = Modifier.size(BookclubSpace.minimumTouchTarget)
                .alpha(if (canShowPrevious) 1f else 0.4f)
                .testTag("reading-goal.year.previous"),
        ) {
            Box(
                modifier = Modifier.size(BookclubSpace.tapTarget)
                    .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBackIos,
                    contentDescription = copy.readingGoalPreviousYear(language),
                    modifier = Modifier.size(BookclubIconSize.small),
                    tint = BookclubThemeValues.colors.onSurface,
                )
            }
        }
        Text(
            year.toString(),
            modifier = Modifier.weight(1f).semantics {
                contentDescription = copy.readingGoalYearAccessibility(year, isCurrent, language)
            }.testTag("reading-goal.year"),
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.primary,
            textAlign = TextAlign.Center,
        )
        IconButton(
            onClick = onNext,
            enabled = canShowNext,
            colors = IconButtonDefaults.iconButtonColors(
                contentColor = BookclubThemeValues.colors.onSurface,
                disabledContentColor = BookclubThemeValues.colors.onSurface,
            ),
            modifier = Modifier.size(BookclubSpace.minimumTouchTarget)
                .alpha(if (canShowNext) 1f else 0.4f)
                .testTag("reading-goal.year.next"),
        ) {
            Box(
                modifier = Modifier.size(BookclubSpace.tapTarget)
                    .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowForwardIos,
                    contentDescription = copy.readingGoalNextYear(language),
                    modifier = Modifier.size(BookclubIconSize.small),
                    tint = BookclubThemeValues.colors.onSurface,
                )
            }
        }
    }
}
