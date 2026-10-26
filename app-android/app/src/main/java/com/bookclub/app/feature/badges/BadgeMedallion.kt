package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*

import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamilyProgress
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubMotion
import kotlin.math.ceil
import kotlin.math.floor

@Composable
internal fun BadgeMedallion(
    item: BadgeDefinition,
    size: Dp,
    familyProgress: BadgeFamilyProgress? = null,
    interactive: Boolean = false,
    accessibilityLabel: String? = null,
    spinActionLabel: String? = null,
    continuouslyRotates: Boolean = false,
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
    val continuousTurn = if (continuouslyRotates && lifecycleActive && enabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "badge-continuous")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(BookclubMotion.badgeContinuousTurnMillis, easing = LinearEasing),
            ),
            label = "badge-continuous-turn",
        ).value
    } else {
        0f
    }
    var targetTurn by remember(item.id) { mutableFloatStateOf(0f) }
    val settledTurn by animateFloatAsState(
        targetValue = targetTurn,
        animationSpec = tween(BookclubMotion.badgeTurnMillis),
        label = "badge-settle-${item.id}",
    )
    var dragTurn by remember(item.id) { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    val resourceID = remember(item.id) { badgeArtworkResourceId(item.id) }
    val displayState = item.displayState(familyProgress)

    fun spinOnce() {
        if (enabled) {
            targetTurn += 360f
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                rotationY = settledTurn + dragTurn +
                    if (continuouslyRotates && lifecycleActive && enabled) continuousTurn else 0f
                cameraDistance = BookclubMotion.badgeCameraDistance * density
            }
            .then(
                if (interactive) Modifier.pointerInput(item.id, enabled) {
                    detectDragGestures(
                        onDrag = { change, amount ->
                            if (!enabled) return@detectDragGestures
                            dragTurn += amount.x / BookclubMotion.badgeDragSensitivity
                        },
                        onDragEnd = {
                            if (!enabled) return@detectDragGestures
                            val currentTurn = targetTurn + dragTurn
                            val direction = if (dragTurn >= 0f) 1f else -1f
                            val projectedTurn = currentTurn
                            val settledTarget = if (direction > 0f) {
                                val next = ceil(projectedTurn / 360f) * 360f
                                if (next == currentTurn) currentTurn + 360f else next
                            } else {
                                val next = floor(projectedTurn / 360f) * 360f
                                if (next == currentTurn) currentTurn - 360f else next
                            }
                            targetTurn = settledTarget
                            dragTurn = 0f
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragCancel = { dragTurn = 0f },
                    )
                } else Modifier
            )
            .then(
                if (interactive && accessibilityLabel != null) {
                    Modifier
                        .semantics { contentDescription = accessibilityLabel }
                        .bookclubPress(
                            enabled = enabled,
                            onClickLabel = spinActionLabel,
                            role = Role.Button,
                            shape = CircleShape,
                            showIndication = false,
                            onClick = ::spinOnce,
                        )
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        BadgeMedallionArt(item.id, resourceID, size, displayState)
        if (displayState == BadgeDisplayState.Earned) BadgeMedallionShine(size)
    }
}
