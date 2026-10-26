package com.bookclub.app.feature.badges.components

import com.bookclub.app.feature.badges.*
import com.bookclub.app.feature.badges.models.*

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.delay

@Composable
internal fun BadgeDecorativePreview(size: Dp) {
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
    var assetIndex by remember { mutableIntStateOf(0) }
    val turn = remember { Animatable(0f) }
    val resourceID = badgePreviewAssetResourceIDs[assetIndex]

    LaunchedEffect(enabled, lifecycleActive) {
        if (!enabled || !lifecycleActive) {
            turn.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            delay(BookclubMotion.badgePreviewPauseMillis.toLong())
            turn.animateTo(90f, tween(BookclubMotion.badgeTurnMillis / 2))
            var next = assetIndex
            while (next == assetIndex && badgePreviewAssetResourceIDs.size > 1) {
                next = (0 until badgePreviewAssetResourceIDs.size).random()
            }
            assetIndex = next
            turn.animateTo(360f, tween(BookclubMotion.badgeTurnMillis / 2))
            turn.snapTo(0f)
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                rotationY = turn.value
                cameraDistance = BookclubMotion.badgeCameraDistance * density
            },
        contentAlignment = Alignment.Center,
    ) {
        if (resourceID != 0) {
            Image(
                painter = painterResource(resourceID),
                contentDescription = null,
                modifier = Modifier.size(size),
            )
        } else {
            Box(Modifier.size(size).background(BookclubThemeValues.colors.primaryFixed, CircleShape))
        }
        BadgeMedallionShine(size)
    }
}
