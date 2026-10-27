package com.bookclub.app.feature.badges.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.bookclub.app.ui.theme.BookclubMotion
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The content owns its touch rotation; this wrapper owns only the entrance. */
@Composable
internal fun BadgeEntrance(
    itemID: String,
    animatesEntrance: Boolean = true,
    onSparklesChanged: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val active = rememberBadgeSceneActive()
    val reduced = !ValueAnimator.areAnimatorsEnabled() || LocalInspectionMode.current
    val progress = remember(itemID) { Animatable(1f) }
    val scale = remember(itemID) { Animatable(1f) }
    val notifySparkles by rememberUpdatedState(onSparklesChanged)
    LaunchedEffect(itemID, animatesEntrance, reduced, active) {
        progress.snapTo(1f)
        scale.snapTo(1f)
        notifySparkles(false)
        if (!animatesEntrance || reduced || !active) return@LaunchedEffect
        progress.snapTo(0f)
        scale.snapTo(BookclubMotion.badgeAwardInitialScale)
        try {
            coroutineScope {
                launch { progress.animateTo(1f, tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing)) }
                launch {
                    scale.animateTo(1f + BookclubMotion.badgeAwardZoomOvershoot,
                        tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing))
                    scale.animateTo(1f, tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing))
                }
                launch {
                    delay(BookclubMotion.badgeAwardSparklesDelayMillis.toLong())
                    notifySparkles(true)
                }
            }
        } finally {
            withContext(NonCancellable) {
                progress.snapTo(1f)
                scale.snapTo(1f)
            }
        }
    }
    DisposableEffect(itemID) { onDispose { notifySparkles(false) } }
    Box(Modifier.graphicsLayer {
        translationY = if (reduced) 0f else BookclubMotion.badgeAwardRiseDistance.toPx() * (1f - progress.value)
        scaleX = if (reduced) 1f else scale.value
        scaleY = scaleX
        rotationY = if (reduced) 0f else 360f * progress.value
        cameraDistance = BookclubMotion.badgeCameraDistance * density
    }) { content() }
}

/** Android lifecycle adapter for SwiftUI's scenePhase environment. */
@Composable
internal fun rememberBadgeSceneActive(): Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var active by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            active = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return active
}
