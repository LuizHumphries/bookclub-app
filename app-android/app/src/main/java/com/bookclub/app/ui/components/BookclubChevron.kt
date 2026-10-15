package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp

/**
 * The trailing disclosure chevron. The Material glyph fills about a third of its box where the
 * SF Symbol `chevron.right` fills most of it, so the glyph is scaled up inside the same layout
 * box to match iOS at the same `BookclubIconSize` token.
 */
@Composable
fun BookclubChevron(
    size: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Icon(
        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
        contentDescription = null,
        modifier = modifier.size(size).scale(CHEVRON_GLYPH_SCALE),
        tint = tint,
    )
}

private const val CHEVRON_GLYPH_SCALE = 2f
