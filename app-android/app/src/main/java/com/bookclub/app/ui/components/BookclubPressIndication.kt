package com.bookclub.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.invalidatePlacement
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubShadow
import com.bookclub.app.ui.theme.BookclubShadows
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The shared interaction treatment for Bookclub actions: a brief 98% press scale and a tighter,
 * cobalt-tinted shadow. It intentionally has no ripple so every platform action feels consistent.
 */
private data class BookclubPressIndication(
    val shadowColor: Color,
    val pressShadowElevation: Dp,
    val restingShadowColor: Color,
    val restingShadowElevation: Dp,
    val shape: Shape,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        BookclubPressIndicationNode(
            interactionSource = interactionSource,
            shadowColor = shadowColor,
            pressShadowElevation = pressShadowElevation,
            restingShadowColor = restingShadowColor,
            restingShadowElevation = restingShadowElevation,
            shape = shape,
        )
}

private class BookclubPressIndicationNode(
    private val interactionSource: InteractionSource,
    private val shadowColor: Color,
    private val pressShadowElevation: Dp,
    private val restingShadowColor: Color,
    private val restingShadowElevation: Dp,
    private val shape: Shape,
) : Modifier.Node(), LayoutModifierNode, DrawModifierNode {
    private var pressCount = 0
    private var animationJob: Job? = null
    private var scale = Animatable(1f)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressCount += 1
                    is PressInteraction.Release,
                    is PressInteraction.Cancel -> pressCount = (pressCount - 1).coerceAtLeast(0)
                    else -> Unit
                }
                if (isAttached) invalidatePlacement()

                animationJob?.cancel()
                val targetScale = if (pressCount > 0) BookclubMotion.pressScale else 1f
                animationJob = coroutineScope.launch {
                    scale.animateTo(
                        targetValue = targetScale,
                        animationSpec = tween(
                            durationMillis = BookclubMotion.fastMillis,
                            easing = BookclubMotion.pressEasing,
                        ),
                    ) {
                        if (isAttached) invalidatePlacement()
                    }
                }
            }
        }
    }

    override fun onDetach() {
        animationJob?.cancel()
        animationJob = null
        pressCount = 0
        scale = Animatable(1f)
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val pressed = pressCount > 0
                scaleX = scale.value
                scaleY = scale.value
                shadowElevation = if (pressed) pressShadowElevation.toPx() else restingShadowElevation.toPx()
                ambientShadowColor = if (pressed) shadowColor else restingShadowColor
                spotShadowColor = if (pressed) shadowColor else restingShadowColor
                shape = this@BookclubPressIndicationNode.shape
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
    }
}

/**
 * Returns the shared press indication for custom clickables that cannot use [Modifier.bookclubPress].
 * Prefer [Modifier.bookclubPress] when the interaction is a regular click.
 */
@Composable
fun rememberBookclubPressIndication(
    shape: Shape = RectangleShape,
    restingShadow: BookclubShadow? = null,
): Indication {
    val shadow = BookclubShadows.press()
    val restingColor = restingShadow?.color ?: Color.Transparent
    val restingElevation = restingShadow?.elevation ?: 0.dp
    return remember(shape, shadow.color, shadow.elevation, restingColor, restingElevation) {
        BookclubPressIndication(
            shadowColor = shadow.color,
            pressShadowElevation = shadow.elevation,
            restingShadowColor = restingColor,
            restingShadowElevation = restingElevation,
            shape = shape,
        )
    }
}

/**
 * Applies Bookclub's press scale/shadow and click semantics to a raw clickable.
 *
 * Use this in downstream screens instead of adding [Modifier.clickable] directly. The modifier
 * owns the interaction source, indication, and button role; do not add a second clickable.
 */
@Composable
fun Modifier.bookclubPress(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = Role.Button,
    shape: Shape = RectangleShape,
    restingShadow: BookclubShadow? = null,
    interactionSource: MutableInteractionSource? = null,
    showIndication: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val pressIndication = rememberBookclubPressIndication(shape, restingShadow)
    return clickable(
        interactionSource = resolvedInteractionSource,
        indication = if (showIndication) pressIndication else null,
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = onClick,
    )
}

/** Applies the same Bookclub press treatment while preserving selectable semantics. */
@Composable
fun Modifier.bookclubSelectable(
    selected: Boolean,
    enabled: Boolean = true,
    role: Role? = null,
    shape: Shape = RectangleShape,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val indication = rememberBookclubPressIndication(shape)
    return selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = indication,
        enabled = enabled,
        role = role,
        onClick = onClick,
    )
}
