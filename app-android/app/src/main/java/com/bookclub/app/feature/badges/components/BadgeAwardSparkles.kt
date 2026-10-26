package com.bookclub.app.feature.badges.components

import com.bookclub.app.feature.badges.models.*

import android.animation.ValueAnimator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.theme.BookclubBadgeMetric
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubSelection
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun BadgeAwardSparkles(
    isVisible: Boolean,
) {
    val enabled = ValueAnimator.areAnimatorsEnabled()
    if (!enabled) return
    val progress = run {
        animateFloatAsState(
            targetValue = if (isVisible) 1f else 0f,
            animationSpec = tween(BookclubMotion.burstMillis, easing = BookclubMotion.badgeTurnEasing),
            label = "badge-award-sparkles",
        ).value
    }
    Box(Modifier.size(BookclubBadgeMetric.expandedArt), contentAlignment = Alignment.Center) {
        repeat(BookclubSelection.sparkCount) { index ->
            val angle = index.toFloat() * 2f * Math.PI.toFloat() / BookclubSelection.sparkCount
            Icon(
                imageVector = if (index % 2 == 0) Icons.Outlined.AutoAwesome else Icons.Outlined.Diamond,
                contentDescription = null,
                modifier = Modifier
                    .size(BookclubSelection.sparkSize)
                    .offset(
                        x = BookclubSelection.sparkRadius * cos(angle.toDouble()).toFloat() * progress,
                        y = BookclubSelection.sparkRadius * sin(angle.toDouble()).toFloat() * progress,
                    )
                    .graphicsLayer { rotationZ = BookclubSelection.sparkRotation * index * progress }
                    .graphicsLayer {
                        alpha = progress
                        scaleX = BookclubSelection.sparkInitialScale + (1f - BookclubSelection.sparkInitialScale) * progress
                        scaleY = scaleX
                    }
                    .clearAndSetSemantics { },
                tint = listOf(
                    BookclubThemeValues.colors.primary,
                    BookclubThemeValues.colors.secondary,
                    BookclubThemeValues.colors.tertiary,
                )[index % 3],
            )
        }
    }
}
