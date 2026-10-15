package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer

internal const val COMMUNITY_NOTES_PREVIEW = 3

internal const val COMMUNITY_REVIEWS_PREVIEW = 1

/** Fades the bottom edge of a cut-off preview out, hinting that more text follows. */
internal fun Modifier.bottomFade(height: androidx.compose.ui.unit.Dp): Modifier =
    this
        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val fade = height.toPx().coerceAtMost(size.height)
            drawRect(
                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.Transparent),
                    startY = size.height - fade,
                    endY = size.height,
                ),
                topLeft = androidx.compose.ui.geometry.Offset(0f, size.height - fade),
                size = androidx.compose.ui.geometry.Size(size.width, fade),
                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
            )
        }
