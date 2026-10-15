package com.bookclub.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.roundToInt

@Composable
fun BookclubClubTape(
    clubName: String,
    active: Boolean,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
) {
    val accent = BookclubThemeValues.accents.forKey(clubName)
    var segmentWidth by remember(clubName) { mutableIntStateOf(0) }
    val transition = rememberInfiniteTransition(label = "club tape")
    val movingOffset by transition.animateFloat(
        initialValue = 0f,
        targetValue = -segmentWidth.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(BookclubMotion.tapeMillis, easing = LinearEasing),
        ),
        label = "club tape offset",
    )

    @Composable
    fun Segment(measure: Boolean) {
        Row(
            modifier = Modifier
                .then(if (measure) Modifier.onSizeChanged { segmentWidth = it.width } else Modifier)
                .padding(end = BookclubSpace.stackSm),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(3) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.extraSmall),
                    tint = accent.ink,
                )
                Text(
                    clubName,
                    style = BookclubThemeValues.type.labelBold,
                    color = accent.ink,
                    maxLines = 1,
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BookclubSpace.controlHeightSm)
            .clip(RoundedCornerShape(BookclubRadius.pill))
            .background(accent.fill)
            .graphicsLayer {
                colorFilter = ColorFilter.colorMatrix(
                    ColorMatrix().apply {
                        setToSaturation(
                            if (active) 1f else BookclubMotion.clubTapeInactiveSaturation,
                        )
                    }
                )
            }
            .clearAndSetSemantics { contentDescription = accessibilityLabel },
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.offset {
                IntOffset(if (active && segmentWidth > 0) movingOffset.roundToInt() else 0, 0)
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(4) { Segment(measure = it == 0) }
        }
    }
}
