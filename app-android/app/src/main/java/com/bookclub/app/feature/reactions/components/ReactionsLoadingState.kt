package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReactionsLoadingState(
    label: String,
    isClub: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.zero),
    ) {
        Text(
            label,
            modifier = Modifier.padding(bottom = BookclubSpace.stackSm),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        repeat(2) {
            HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubReactionsPageMetric.groupHeaderMinHeight)
                    .padding(vertical = BookclubSpace.stackSm),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            ) {
                BookclubSkeletonLine(BookclubThemeValues.type.headlineLarge)
                BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = BookclubSpace.s6 * 2)
            }
            repeat(2) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = if (isClub) BookclubReactionsPageMetric.clubRowMinHeight
                            else BookclubReactionsPageMetric.yoursRowMinHeight,
                        ),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    if (isClub) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(BookclubSpace.avatarDefault).background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape))
                            BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = BookclubSpace.s6 * 2)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    ) {
                        Box(Modifier.size(BookclubReactionsPageMetric.reactionGlyphBox).background(BookclubThemeValues.colors.surfaceContainerHigh, CircleShape))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                        ) {
                            BookclubSkeletonLine(BookclubThemeValues.type.headlineSmall)
                            BookclubSkeletonLine(BookclubThemeValues.type.bodyMedium, width = BookclubSpace.s6 * 2)
                        }
                    }
                }
            }
        }
    }
}
