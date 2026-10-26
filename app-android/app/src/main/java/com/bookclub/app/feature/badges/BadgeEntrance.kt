package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamilyProgress
import com.bookclub.app.ui.theme.BookclubBadgeMetric
import com.bookclub.app.ui.theme.BookclubMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
internal fun BadgeEntrance(
    item: BadgeDefinition,
    familyProgress: BadgeFamilyProgress?,
    accessibilityLabel: String,
    spinActionLabel: String,
    animatesEntrance: Boolean = true,
    showsSparkles: Boolean = false,
) {
    val enabled = ValueAnimator.areAnimatorsEnabled()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var lifecycleActive by remember(lifecycle) {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            lifecycleActive = event == androidx.lifecycle.Lifecycle.Event.ON_RESUME ||
                (event != androidx.lifecycle.Lifecycle.Event.ON_PAUSE && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val inspectionMode = LocalInspectionMode.current
    val entranceAnimating = enabled && lifecycleActive && !inspectionMode && animatesEntrance
    val progress = remember(item.id) { Animatable(if (entranceAnimating) 0f else 1f) }
    val scale = remember(item.id) { Animatable(if (entranceAnimating) BookclubMotion.badgeAwardInitialScale else 1f) }
    var sparkleVisible by remember(item.id) { mutableStateOf(false) }

    LaunchedEffect(item.id, entranceAnimating, showsSparkles, animatesEntrance) {
        if (!entranceAnimating) {
            progress.snapTo(1f)
            scale.snapTo(1f)
            sparkleVisible = false
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        scale.snapTo(BookclubMotion.badgeAwardInitialScale)
        sparkleVisible = false
        coroutineScope {
            launch {
                progress.animateTo(
                    1f,
                    tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing),
                )
            }
            launch {
                scale.animateTo(
                    1f + BookclubMotion.badgeAwardZoomOvershoot,
                    tween(BookclubMotion.burstMillis, easing = BookclubMotion.burstEasing),
                )
                scale.animateTo(
                    1f,
                    tween(BookclubMotion.baseMillis, easing = BookclubMotion.pressEasing),
                )
            }
            if (showsSparkles) {
                launch {
                    delay(BookclubMotion.badgeAwardSparklesDelayMillis.toLong())
                    if (kotlinx.coroutines.currentCoroutineContext().isActive) sparkleVisible = true
                }
            }
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            translationY = BookclubMotion.badgeAwardRiseDistance.toPx() * (1f - progress.value)
            scaleX = scale.value
            scaleY = scale.value
            rotationY = 360f * progress.value
            cameraDistance = BookclubMotion.badgeCameraDistance * density
        },
        contentAlignment = Alignment.Center,
    ) {
        if (showsSparkles) BadgeAwardSparkles(visible = sparkleVisible, animate = entranceAnimating)
        BadgeMedallion(
            item = item,
            size = BookclubBadgeMetric.expandedArt,
            familyProgress = familyProgress,
            interactive = true,
            accessibilityLabel = accessibilityLabel,
            spinActionLabel = spinActionLabel,
        )
    }
}
