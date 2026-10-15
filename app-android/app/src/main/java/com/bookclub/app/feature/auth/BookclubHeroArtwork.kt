package com.bookclub.app.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bookclub.app.R
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BookclubHeroArtwork(heightFraction: Float) {
    val surface = BookclubThemeValues.colors.surface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(heightFraction)
            .statusBarsPadding(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
        ) {
            val topCrop = maxHeight * BookclubLayout.authHeroTopCropFraction
            Image(
                painter = painterResource(R.drawable.reading_room),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(maxHeight + topCrop)
                    .offset(y = -topCrop),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(BookclubLayout.authHeroGradientHeightFraction)
                    .background(
                        Brush.verticalGradient(
                            BookclubLayout.transparentAlpha to Color.Transparent,
                            BookclubLayout.authHeroFadeStartFraction to surface.copy(
                                alpha = BookclubLayout.authHeroSurfaceFadeAlpha,
                            ),
                            BookclubLayout.authHeroFadeEndFraction to surface,
                            BookclubLayout.fullAlpha to surface,
                        )
                    )
            )
        }
    }
}
