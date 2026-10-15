package com.bookclub.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.R
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BookclubPatternBackground() {
    val surface = BookclubThemeValues.colors.surface
    val transition = rememberInfiniteTransition(label = "Bookclub auth backdrop")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(BookclubMotion.authBackdropMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "Bookclub auth backdrop offset",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val tileHeight = maxWidth / BookclubLayout.readingRoomAspectRatio
        val tileCount = (maxHeight / tileHeight).toInt() + 2
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = tileHeight * drift),
        ) {
            repeat(tileCount) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tileHeight),
                ) {
                    Image(
                        painter = painterResource(R.drawable.reading_room),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(BookclubLayout.authPatternTint),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    0f to surface,
                                    BookclubLayout.authPatternFadeInFraction to Color.Transparent,
                                    BookclubLayout.authPatternFadeOutFraction to Color.Transparent,
                                    BookclubLayout.fullAlpha to surface,
                                )
                            )
                    )
                }
            }
        }
    }
}
