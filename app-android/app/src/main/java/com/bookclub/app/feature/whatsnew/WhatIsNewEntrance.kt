package com.bookclub.app.feature.whatsnew

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.bookclub.app.ui.theme.BookclubChangelogMetric
import com.bookclub.app.ui.theme.BookclubMotion

/**
 * One stage of the arrival. Each stage is a whole number of 80ms steps into the same 900ms
 * pass, so the card, the art, the three lines of copy and the footer read as one movement
 * rather than as six animations.
 */
private val changelogEntranceTimelineMillis =
    BookclubMotion.changelogEntranceMillis +
        BookclubMotion.changelogStaggerMillis * BookclubChangelogMetric.entranceFooterStep

/**
 * Drives the whole staged arrival from one linear progress value. Compose has no implicit
 * animations, so the Android side keeps the timeline here where iOS uses `hasEntered`.
 */
@Composable
internal fun rememberWhatIsNewEntranceProgress(): Float {
    val animate = shouldAnimateChangelogEntrance()
    val entrance = remember(animate) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate) {
            entrance.animateTo(
                targetValue = 1f,
                // The driver is linear and covers the last stage's tail; the curve is applied
                // per stage, so every element travels the same 900ms shape, just later.
                animationSpec = tween(
                    durationMillis = changelogEntranceTimelineMillis,
                    easing = LinearEasing,
                ),
            )
        }
    }
    return entrance.value
}

/** The scrim leads: a plain 200ms colour fade on the standard curve, ahead of the card. */
internal fun scrimProgress(progress: Float): Float {
    val elapsed = progress * changelogEntranceTimelineMillis
    return BookclubMotion.pressEasing.transform(
        (elapsed / BookclubMotion.baseMillis).coerceIn(0f, 1f)
    )
}

internal fun stageProgress(progress: Float, step: Int): Float {
    val elapsed = progress * changelogEntranceTimelineMillis
    val local = (elapsed - BookclubMotion.changelogStaggerMillis * step) /
        BookclubMotion.changelogEntranceMillis
    return BookclubMotion.changelogEasing.transform(local.coerceIn(0f, 1f))
}

/** The platform's disabled-animation setting removes the whole sequence, final state kept. */
@Composable
private fun shouldAnimateChangelogEntrance(): Boolean {
    val view = LocalView.current
    return remember(view) {
        Settings.Global.getFloat(
            view.context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}
