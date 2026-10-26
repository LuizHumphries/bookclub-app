package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import com.bookclub.app.feature.streak.StreakBadgeArt
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Raster or vector coin art for a badge, with the locked / in-progress treatment applied. */
@Composable
internal fun BadgeMedallionArt(
    itemId: String,
    resourceID: Int,
    size: Dp,
    displayState: BadgeDisplayState,
) {
    val locked = displayState == BadgeDisplayState.Locked
    val inProgress = displayState == BadgeDisplayState.InProgress
    val (artSaturation, artOpacity) = badgeArtTreatment(displayState)
    if (resourceID != 0) {
        Image(
            painter = painterResource(resourceID),
            contentDescription = null,
            modifier = Modifier.size(size),
            colorFilter = if (locked || inProgress) {
                ColorFilter.colorMatrix(
                    ColorMatrix().apply {
                        setToSaturation(if (locked) 0f else BookclubMotion.badgeInProgressSaturation)
                    },
                )
            } else null,
            alpha = artOpacity,
        )
    } else {
        // Same locked / in-progress treatment as the raster art and iOS `coinArt`.
        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    alpha = artOpacity
                    colorFilter = if (artSaturation < 1f) {
                        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(artSaturation) })
                    } else null
                }
                .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // Unknown definitions stay as a quiet coin until the asset catalog catches up.
            val streakDays = streakBadgeDays(itemId)
            if (streakDays != null) {
                StreakBadgeArt(streakDays, size, 1f)
            }
        }
    }
}

/** Diagonal light sheen laid over earned coins and the decorative Home preview. */
@Composable
internal fun BadgeMedallionShine(size: Dp) {
    Box(
        Modifier
            .size(size)
            .background(
                Brush.linearGradient(
                    listOf(
                        BookclubThemeValues.colors.onGradient.copy(alpha = BookclubMotion.badgeLightOpacity),
                        Color.Transparent,
                        BookclubThemeValues.colors.primary.copy(alpha = BookclubMotion.badgeSecondaryLightOpacity),
                    )
                ),
                CircleShape,
            )
    )
}
