package com.bookclub.app.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.bookclub.app.ui.theme.BookclubCompletion
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.delay

@Composable
internal fun BookclubCompletionBurst(modifier: Modifier = Modifier) {
    val allowsMotion = ValueAnimator.areAnimatorsEnabled()
    val progress = remember { Animatable(0f) }
    val colors = BookclubThemeValues.colors
    val palette = listOf(colors.primary, colors.secondary, colors.tertiary)
    LaunchedEffect(allowsMotion) {
        progress.snapTo(0f)
        if (!allowsMotion) return@LaunchedEffect
        delay(BookclubMotion.fastMillis.toLong())
        progress.animateTo(1f, tween(BookclubMotion.burstMillis * 2, easing = LinearEasing))
    }
    if (allowsMotion) {
        Box(modifier.clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            repeat(BookclubCompletion.particleCount) { index ->
                Box(
                    Modifier.graphicsLayer {
                        val position = BookclubCompletion.offset(index, progress.value)
                        translationX = position.x.toPx()
                        translationY = position.y.toPx()
                        rotationZ = BookclubCompletion.rotation(index, progress.value)
                        alpha = BookclubCompletion.opacity(progress.value)
                    }
                        .size(width = BookclubSpace.s1, height = BookclubSpace.micro)
                        .background(palette[index % palette.size], CircleShape),
                )
            }
        }
    }
}
