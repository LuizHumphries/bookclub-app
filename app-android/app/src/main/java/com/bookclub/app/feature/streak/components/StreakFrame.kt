package com.bookclub.app.feature.streak.components

import com.bookclub.app.feature.streak.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bookclub.app.feature.streak.models.FlameTier
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubStreakFrame
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * The calendar's frame: a constant-width gradient stroke for the tier. One fixed-size frame for
 * every tier: the stroke is drawn inside the same box, so moving between tiers never shifts the layout.
 */
@Composable
internal fun StreakFrame(
    tier: FlameTier,
    cornerRadius: androidx.compose.ui.unit.Dp = BookclubRadius.card,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val frame = BookclubStreakFrame.style(tier, BookclubThemeValues.isDarkTheme)
    val shape = RoundedCornerShape(cornerRadius)
    val colors = BookclubThemeValues.colors
    val borderBrush: Brush = if (frame.gradientStart != null && frame.gradientEnd != null) {
        Brush.linearGradient(listOf(frame.gradientStart, frame.gradientEnd), start = Offset.Zero, end = Offset.Infinite)
    } else {
        SolidColor(colors.outlineVariant)
    }
    Box(
        modifier = modifier
            .background(colors.surfaceContainerLowest, shape)
            .border(BookclubStreakFrame.borderWidth, borderBrush, shape),
    ) {
        content()
        // Tier probe, like iOS `home.streak.frame.<tier>`: a sibling because the frame Box carries `home.streak.calendar`.
        Box(
            Modifier
                .matchParentSize()
                .testTag("home.streak.frame.${tier.name.lowercase()}")
                .clearAndSetSemantics { },
        )
    }
}
