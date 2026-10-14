package com.bookclub.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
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
import com.bookclub.app.ui.theme.BookclubNookArtMetric
import com.bookclub.app.ui.theme.BookclubThemeValues
/** The writing-nook art, blurred and faded out toward the bottom, behind a sheet's top edge. */
@Composable
internal fun BookclubNookArtBackground(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(
            if (BookclubThemeValues.isDarkTheme) {
                com.bookclub.app.R.drawable.review_nook_dark
            } else {
                com.bookclub.app.R.drawable.review_nook_light
            },
        ),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .height(BookclubNookArtMetric.height)
            .blur(BookclubNookArtMetric.blurRadius)
            .alpha(BookclubNookArtMetric.opacity)
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(listOf(Color.Black, Color.Transparent)),
                    blendMode = BlendMode.DstIn,
                )
            }
            .clearAndSetSemantics { },
    )
}

/** The sheet's own handle sits above its content, so it is drawn here, over the art. */
@Composable
internal fun NookSheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .padding(top = BookclubNookArtMetric.handleTop)
            .size(BookclubNookArtMetric.handleWidth, BookclubNookArtMetric.handleHeight)
            .clip(CircleShape)
            .background(BookclubThemeValues.colors.onSurfaceVariant.copy(alpha = 0.4f))
            .clearAndSetSemantics { },
    )
}
