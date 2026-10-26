package com.bookclub.app.feature.badges.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.*
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Dp
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.badges.*
import com.bookclub.app.feature.badges.models.*
import com.bookclub.app.feature.streak.components.StreakBadgeArt
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

@Composable
internal fun BookclubAchievementMedallion(
    item: BadgeDefinition,
    copy: BookclubCopy,
    size: Dp,
    familyProgress: BadgeFamilyProgress? = null,
    animatesOnAppear: Boolean = false,
    continuouslyRotates: Boolean = false,
    isInteractive: Boolean = false,
) {
    val reduced = !ValueAnimator.areAnimatorsEnabled()
    val active = rememberBadgeSceneActive()
    val scope = rememberCoroutineScope()
    val turn = remember(item.id) { Animatable(0f) }
    var dragTurn by remember(item.id) { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    val catalog = LocalProductCopy.current
    val density = LocalDensity.current.density
    val decay = rememberSplineBasedDecay<Float>()
    val displayState = item.displayState(familyProgress)
    val resourceID = remember(item.id) { badgeArtworkResourceId(item.id) }
    val label = badgeAccessibilityLabel(catalog, copy.language, item, familyProgress)

    fun spinOnce() {
        if (!isInteractive) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            val target = turn.value + 360f
            if (reduced) turn.snapTo(target)
            else turn.animateTo(target, tween(BookclubMotion.badgeTurnMillis, easing = BookclubMotion.badgeTurnEasing))
        }
    }
    LaunchedEffect(item.id, animatesOnAppear) {
        if (animatesOnAppear && !continuouslyRotates) {
            turn.snapTo(0f)
            if (!reduced) turn.animateTo(360f, tween(BookclubMotion.badgeTurnMillis, easing = BookclubMotion.badgeTurnEasing))
        }
    }
    LaunchedEffect(item.id, continuouslyRotates, active, reduced) {
        if (continuouslyRotates) {
            turn.snapTo(0f)
            dragTurn = 0f
            if (active && !reduced) {
                while (true) turn.animateTo(turn.value + 360f,
                    tween(BookclubMotion.badgeContinuousTurnMillis, easing = LinearEasing))
            }
        } else if (reduced) {
            turn.snapTo(0f)
            dragTurn = 0f
        }
    }
    val gesture = if (isInteractive) Modifier.pointerInput(item.id, reduced) {
        val velocity = VelocityTracker()
        detectDragGestures(
            onDragStart = { velocity.resetTracking() },
            onDrag = { change, amount ->
                if (!reduced) {
                    velocity.addPosition(change.uptimeMillis, change.position)
                    dragTurn += amount.x / density / BookclubMotion.badgeDragSensitivity
                    change.consume()
                }
            },
            onDragEnd = {
                if (!reduced) {
                    val currentTurn = turn.value + dragTurn
                    val predictedDelta = decay.calculateTargetValue(dragTurn,
                        velocity.calculateVelocity().x / density / BookclubMotion.badgeDragSensitivity)
                    val projectedTurn = currentTurn + predictedDelta
                    val direction = if (predictedDelta == 0f) {
                        if (dragTurn >= 0f) 1f else -1f
                    } else if (predictedDelta > 0f) 1f else -1f
                    val turns = if (direction > 0f) ceil(projectedTurn / 360f) else floor(projectedTurn / 360f)
                    val target = turns * 360f
                    val settledTarget = if (target == currentTurn) currentTurn + direction * 360f else target
                    if (abs(settledTarget - currentTurn) > BookclubMotion.badgeHapticThreshold)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        turn.snapTo(currentTurn)
                        dragTurn = 0f
                        turn.animateTo(settledTarget, tween(BookclubMotion.badgeTurnMillis, easing = BookclubMotion.badgeTurnEasing))
                    }
                }
            },
            onDragCancel = { dragTurn = 0f },
        )
    } else Modifier
    Box(Modifier.size(size).graphicsLayer {
        rotationY = turn.value + dragTurn
        cameraDistance = BookclubMotion.badgeCameraDistance * density
    }.then(gesture).then(if (isInteractive) Modifier
        .semantics {
            contentDescription = label
            customActions = listOf(CustomAccessibilityAction(copy.text("badgeSpin")) { spinOnce(); true })
        }.bookclubPress(onClickLabel = copy.text("badgeSpin"), role = Role.Button,
            shape = CircleShape, showIndication = false, onClick = ::spinOnce)
        else Modifier.clearAndSetSemantics { }), contentAlignment = Alignment.Center) {
        BadgeMedallionArt(item.id, resourceID, size, displayState)
        if (displayState == BadgeDisplayState.Earned) BadgeMedallionShine(size)
    }
}

/** Raster or vector coin art for a badge, with the locked / in-progress treatment applied. */
@Composable
private fun BadgeMedallionArt(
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
                StreakBadgeArt("streak_days_$streakDays", Modifier.size(size))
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
