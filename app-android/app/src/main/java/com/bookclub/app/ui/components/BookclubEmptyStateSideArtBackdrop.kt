package com.bookclub.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubEmphasis
import com.bookclub.app.ui.theme.BookclubSideArt
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BookclubEmptyStateSideArtBackdrop(art: BookclubEmptyStateSideArt, modifier: Modifier = Modifier) {
    val opacity = if (BookclubThemeValues.isDarkTheme) {
        BookclubEmphasis.emptySideArtOpacityDark
    } else {
        BookclubEmphasis.emptySideArtOpacity
    }
    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        BookclubSideArt.fadeStart to Color.Transparent,
                        BookclubSideArt.fadeEnd to Color.Black,
                        startX = 0f,
                        endX = size.width,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
            .clearAndSetSemantics {},
    ) {
        // Cover semantics: tall enough for heightScale, and wide enough to reach the trailing edge.
        val height = maxOf(maxHeight * art.heightScale, (maxWidth - (art.leadingOffset ?: 0.dp)) / BookclubSideArt.aspectRatio)
        val width = height * BookclubSideArt.aspectRatio
        Image(
            painter = painterResource(art.drawable),
            contentDescription = null,
            modifier = Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(
                    x = art.leadingOffset ?: (maxWidth - width),
                    y = (maxHeight - height) * art.verticalAnchor,
                )
                .size(width, height)
                .alpha(opacity),
            contentScale = ContentScale.FillBounds,
        )
    }
}
