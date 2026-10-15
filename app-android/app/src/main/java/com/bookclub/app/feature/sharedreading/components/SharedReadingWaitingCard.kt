package com.bookclub.app.feature.sharedreading.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingWaitingCard(
    copy: ProductCopy,
    language: ProductLanguage,
    allowsMotion: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "shared-reading-waiting")
    val rotation by transition.animateFloat(
        initialValue = BookclubLayout.transparentAlpha,
        targetValue = BookclubMotion.waitingHalfTurn,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = BookclubMotion.waitingMillis,
                easing = BookclubMotion.pressEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shared-reading-hourglass",
    )
    BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(BookclubSpace.controlHeightMd)
                    .background(BookclubThemeValues.colors.primaryTint10, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.HourglassBottom,
                    contentDescription = null,
                    modifier = Modifier
                        .size(BookclubIconSize.extraLarge)
                        .graphicsLayer { rotationZ = if (allowsMotion) rotation else 0f },
                    tint = BookclubThemeValues.colors.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                Text(copy.text("sharedReadingWaitingTitle", language), style = BookclubThemeValues.type.headlineSmall)
                Text(
                    copy.text("sharedReadingWaitingBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
    }
}
