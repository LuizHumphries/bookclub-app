package com.bookclub.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.theme.BookclubEmphasis
import com.bookclub.app.ui.theme.BookclubSize
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The empty-state illustration as the card's top-band backdrop, faded into the card surface. */
@Composable
internal fun BookclubEmptyStateBackdrop(@DrawableRes illustration: Int) {
    val surface = BookclubThemeValues.colors.surfaceContainerLowest
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(BookclubSize.emptyIllustration)
            .clipToBounds()
            .clearAndSetSemantics {},
    ) {
        // The artwork is square; crop its top so the band frames the focal area.
        Image(
            painter = painterResource(illustration),
            contentDescription = null,
            modifier = Modifier
                .requiredSize(maxWidth)
                .align(Alignment.TopStart)
                .offset(y = -maxWidth * 0.10f)
                .alpha(BookclubEmphasis.emptyIllustrationOpacity),
            contentScale = ContentScale.Crop,
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.5f to surface.copy(alpha = 0f),
                        1f to surface,
                    ),
                ),
        )
    }
}
