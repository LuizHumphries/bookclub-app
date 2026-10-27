package com.bookclub.app.feature.sharedreading.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.sharedreading.models.SharedReadingDrawPlan
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun SharedReadingDrawStage(
    books: List<APIClubBook>, plan: SharedReadingDrawPlan?, position: Float, revealed: Boolean, allowsMotion: Boolean = true,
) {
    val celebration by animateFloatAsState(if (revealed) 1f else 0f, tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing), label = "draw-celebration")
    val density = LocalDensity.current
    val radius = with(density) { BookclubSelection.sparkRadius.toPx() }
    SelectionSurface {
        BoxWithConstraints(Modifier.fillMaxWidth().height(BookclubSelection.carouselHeight).clipToBounds()) {
            val center = with(density) { (maxWidth - BookclubCoverMetric.largeWidth).toPx() / 2 }
            val stride = with(density) { (BookclubCoverMetric.largeWidth + BookclubSelection.carouselSpacing).toPx() }
            Row(
                Modifier.align(Alignment.CenterStart).wrapContentWidth(Alignment.Start, unbounded = true)
                    .graphicsLayer { translationX = center - position * stride },
                horizontalArrangement = Arrangement.spacedBy(BookclubSelection.carouselSpacing),
            ) {
                repeat(if (books.size == 1) 1 else (plan?.landingIndex ?: 0) + 3) { index ->
                    val book = if (plan == null) books.firstOrNull() else books.firstOrNull { it.id == plan.bookID(index) }
                    if (book != null)
                    BookclubCover(
                        book.book.title, book.book.coverURL, width = BookclubCoverMetric.largeWidth,
                        modifier = Modifier.graphicsLayer {
                            val scale = if (index == plan?.landingIndex) BookclubSelection.carouselScale + (1 - BookclubSelection.carouselScale) * celebration else BookclubSelection.carouselScale
                            scaleX = scale; scaleY = scale
                            alpha = if (index == plan?.landingIndex) 1f else 1 - (1 - BookclubSelection.quietOpacity) * celebration
                        },
                    )
                }
            }
            if (allowsMotion) repeat(BookclubSelection.sparkCount) { index ->
                val angle = index * PI * 2 / BookclubSelection.sparkCount
                Box(
                    Modifier.align(Alignment.Center).width(BookclubSelection.sparkSize / 2).height(BookclubSelection.sparkSize)
                        .graphicsLayer {
                            translationX = cos(angle).toFloat() * radius * celebration
                            translationY = sin(angle).toFloat() * radius * celebration
                            rotationZ = index * BookclubSelection.sparkRotation * celebration
                            alpha = celebration
                        }
                        .background(if (index % 2 == 0) BookclubThemeValues.colors.primary else BookclubThemeValues.accents.amber.ink, CircleShape),
                )
            }
        }
    }
}
