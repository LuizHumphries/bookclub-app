package com.bookclub.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.invalidatePlacement
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import com.bookclub.app.R
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.app.AppTab
import com.bookclub.app.ui.theme.BookclubChangelogMetric
import com.bookclub.app.ui.theme.BookclubEmphasis
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubPageBackdropExtent
import com.bookclub.app.ui.theme.BookclubPageDecoration
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadow
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSideArt
import com.bookclub.app.ui.theme.BookclubSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class BookclubButtonVariant {
    Solid,
    Tonal,
    Danger,
    Text,
    Ghost,
}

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

/** A ripple-free 48dp icon action for shared shell and feature components. */
@Composable
fun BookclubIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = BookclubThemeValues.colors.onSurface,
    iconSize: Dp = BookclubIconSize.medium,
    shape: Shape = CircleShape,
) {
    Box(
        modifier = modifier
            .size(BookclubSpace.minimumTouchTarget)
            .bookclubPress(
                enabled = enabled,
                role = Role.Button,
                shape = shape,
                onClick = onClick,
            )
            .clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = tint,
        )
    }
}

/** The library's compact grid/list switch, shared by other book collections. */
@Composable
fun BookclubViewModeToggle(
    showsGrid: Boolean,
    gridLabel: String,
    listLabel: String,
    onGridSelected: () -> Unit,
    onListSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pill = RoundedCornerShape(BookclubRadius.pill)
    Surface(
        modifier = modifier,
        shape = pill,
        color = BookclubThemeValues.colors.surfaceContainerLow,
    ) {
        Row {
            BookclubIconButton(
                icon = Icons.Outlined.GridView,
                contentDescription = gridLabel,
                onClick = onGridSelected,
                modifier = Modifier.background(
                    if (showsGrid) BookclubThemeValues.colors.primaryFixed else Color.Transparent,
                    pill,
                ),
                tint = if (showsGrid) BookclubThemeValues.colors.onPrimaryFixedVariant
                else BookclubThemeValues.colors.onSurfaceVariant,
                shape = pill,
            )
            BookclubIconButton(
                icon = Icons.AutoMirrored.Outlined.ViewList,
                contentDescription = listLabel,
                onClick = onListSelected,
                modifier = Modifier.background(
                    if (!showsGrid) BookclubThemeValues.colors.primaryFixed else Color.Transparent,
                    pill,
                ),
                tint = if (!showsGrid) BookclubThemeValues.colors.onPrimaryFixedVariant
                else BookclubThemeValues.colors.onSurfaceVariant,
                shape = pill,
            )
        }
    }
}

/** A ripple-free floating action with the same resting-to-pressed shadow transition as cards. */
@Composable
fun BookclubFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = BookclubSpace.floatingAction,
    shape: Shape = RoundedCornerShape(BookclubRadius.floatingAction),
    containerColor: Color = BookclubThemeValues.colors.primary,
    contentColor: Color = BookclubThemeValues.colors.onPrimary,
    content: @Composable BoxScope.() -> Unit,
) {
    val restingShadow = BookclubShadows.level2()
    Surface(
        modifier = modifier
            .size(size)
            .bookclubPress(
                role = Role.Button,
                shape = shape,
                restingShadow = restingShadow,
                onClick = onClick,
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 0.dp,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)
    }
}

/**
 * Every group of pill buttons on a page, card or sheet: one column, every button the full width
 * of its container, `stackSm` apart, main action first (solid, then ghost or tonal, then text).
 * Mirrors iOS `BookclubActionGroup`; see "Button groups" in `design-system/components.md`.
 */
@Composable
fun BookclubActionGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        content = content,
    )
}

/** A compact semantic text action for native dialog slots and dense settings rows. */
@Composable
fun BookclubTextButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    color: Color = BookclubThemeValues.colors.primary,
) {
    val isInteractive = enabled && !isLoading
    val shape = RoundedCornerShape(BookclubRadius.pill)
    Box(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .alpha(if (enabled) BookclubLayout.fullAlpha else BookclubLayout.disabledAlpha)
            .bookclubPress(
                enabled = isInteractive,
                role = Role.Button,
                shape = shape,
                onClick = onClick,
            )
            .padding(horizontal = BookclubSpace.stackSm),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            modifier = Modifier.alpha(
                if (isLoading) BookclubLayout.transparentAlpha else BookclubLayout.fullAlpha,
            ),
            style = BookclubThemeValues.type.labelBold,
            color = color,
        )
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(BookclubIconSize.large),
                strokeWidth = BookclubRadius.ghostBorder,
                color = color,
            )
        }
    }
}

/** A native-menu row with Bookclub's no-ripple press treatment. */
@Composable
fun BookclubDropdownMenuItem(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val foreground = if (destructive) {
        BookclubThemeValues.colors.error
    } else {
        BookclubThemeValues.colors.onSurface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) BookclubLayout.fullAlpha else BookclubLayout.disabledAlpha)
            .bookclubPress(
                enabled = enabled,
                role = Role.Button,
                shape = RoundedCornerShape(BookclubRadius.small),
                onClick = onClick,
            )
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .padding(horizontal = BookclubSpace.cardPadding),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Icon(
                imageVector = it,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.medium),
                tint = foreground,
            )
        }
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = BookclubThemeValues.type.bodyMedium,
            color = foreground,
        )
    }
}

enum class BookclubButtonSize(val height: Dp, val horizontalPadding: Dp) {
    Large(BookclubSpace.controlHeight, 28.dp),
    Medium(BookclubSpace.controlHeightMd, 24.dp),
    Small(BookclubSpace.controlHeightSm, 18.dp),
}

@Composable
fun BookclubButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: BookclubButtonVariant = BookclubButtonVariant.Solid,
    size: BookclubButtonSize = BookclubButtonSize.Large,
    fullWidth: Boolean = true,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null,
    /** Rendered in a nested well flush with the button's trailing edge, never naked beside the label. */
    trailingIcon: ImageVector? = null,
    isElevated: Boolean = variant == BookclubButtonVariant.Solid,
    /** Optional semantic foreground/border tint; geometry and hit targets remain unchanged. */
    accent: Color? = null,
) {
    val colors = BookclubThemeValues.colors
    val shape = RoundedCornerShape(BookclubRadius.pill)
    val isInteractive = enabled && !isLoading
    val restingShadow = if (isElevated && isInteractive) {
        BookclubShadows.level1()
    } else {
        null
    }
    val buttonModifier = modifier
        .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
        .heightIn(min = size.height)
        .alpha(if (enabled) BookclubLayout.fullAlpha else BookclubLayout.disabledAlpha)
    val foreground = accent ?: when (variant) {
        BookclubButtonVariant.Solid -> colors.onPrimary
        BookclubButtonVariant.Tonal -> colors.onPrimaryFixedVariant
        BookclubButtonVariant.Danger -> colors.onErrorContainer
        BookclubButtonVariant.Text,
        BookclubButtonVariant.Ghost -> colors.primary
    }

    val containerColor = when (variant) {
        BookclubButtonVariant.Solid -> colors.primary
        BookclubButtonVariant.Tonal -> colors.primaryFixed
        BookclubButtonVariant.Danger -> colors.errorContainer
        BookclubButtonVariant.Text,
        BookclubButtonVariant.Ghost -> Color.Transparent
    }
    Surface(
        modifier = buttonModifier.bookclubPress(
            enabled = isInteractive,
            role = Role.Button,
            shape = shape,
            restingShadow = restingShadow,
            onClick = onClick,
        ),
        shape = shape,
        color = containerColor,
        contentColor = foreground,
        border = if (variant == BookclubButtonVariant.Ghost) {
            BorderStroke(BookclubRadius.ghostBorder, accent ?: colors.primary)
        } else {
            null
        },
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = (if (fullWidth) Modifier.fillMaxWidth() else Modifier)
                .padding(horizontal = if (fullWidth) BookclubSpace.zero else size.horizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.alpha(
                    if (isLoading) BookclubLayout.transparentAlpha else BookclubLayout.fullAlpha,
                ),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leadingIcon?.let {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        modifier = Modifier.size(BookclubIconSize.medium),
                    )
                }
                Text(
                    label,
                    style = if (size == BookclubButtonSize.Large) {
                        BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    } else {
                        BookclubThemeValues.type.labelBold
                    },
                )
                trailingIcon?.let {
                    Box(
                        modifier = Modifier
                            .size(BookclubChangelogMetric.trailingIconWell)
                            .clip(CircleShape)
                            .background(foreground.copy(alpha = BookclubChangelogMetric.trailingIconWellOpacity)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = it,
                            contentDescription = null,
                            modifier = Modifier.size(BookclubIconSize.small),
                        )
                    }
                }
            }
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(BookclubIconSize.large),
                    strokeWidth = BookclubRadius.ghostBorder,
                    color = foreground,
                )
            }
        }
    }
}

@Composable
fun BookclubField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorMessage: String? = null,
    secure: Boolean = false,
    revealed: Boolean = false,
    onToggleVisibility: (() -> Unit)? = null,
    revealLabel: String = "",
    hideLabel: String = "",
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    minLines: Int = 1,
    maxLines: Int = 1,
    onTrailingAction: (() -> Unit)? = null,
    trailingActionLabel: String = "",
    trailingActionIcon: ImageVector = Icons.Outlined.ArrowUpward,
    trailingActionEnabled: Boolean = true,
) {
    val colors = BookclubThemeValues.colors
    val resolvedMinLines = minLines.coerceIn(1, 6)
    val resolvedMaxLines = maxLines.coerceIn(resolvedMinLines, 6)
    val isSingleLine = resolvedMinLines == 1 && resolvedMaxLines == 1
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Text(
            text = label,
            style = BookclubThemeValues.type.labelBold,
            color = colors.onSurfaceVariant,
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = BookclubSpace.controlHeight)
                .semantics { contentDescription = label },
            placeholder = if (placeholder.isEmpty()) null else {
                { Text(placeholder, style = BookclubThemeValues.type.bodyMedium) }
            },
            textStyle = BookclubThemeValues.type.bodyMedium,
            enabled = enabled,
            isError = errorMessage != null,
            singleLine = isSingleLine,
            minLines = resolvedMinLines,
            maxLines = resolvedMaxLines,
            shape = RoundedCornerShape(BookclubRadius.input),
            visualTransformation = if (secure && !revealed) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            trailingIcon = if ((secure && onToggleVisibility != null) || onTrailingAction != null) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (secure && onToggleVisibility != null) {
                            BookclubIconButton(
                                icon = if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (revealed) hideLabel else revealLabel,
                                onClick = onToggleVisibility,
                                enabled = enabled,
                                tint = colors.onSurfaceVariant,
                            )
                        }
                        onTrailingAction?.let { action ->
                            BookclubIconButton(
                                icon = trailingActionIcon,
                                contentDescription = trailingActionLabel,
                                onClick = action,
                                enabled = enabled && trailingActionEnabled,
                                tint = colors.primary,
                            )
                        }
                    }
                }
            } else {
                null
            },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outlineVariant,
                errorBorderColor = colors.error,
                focusedPlaceholderColor = colors.onSurfaceVariant,
                unfocusedPlaceholderColor = colors.onSurfaceVariant,
                errorPlaceholderColor = colors.onSurfaceVariant,
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLowest,
                errorContainerColor = colors.surfaceContainerLowest,
                disabledContainerColor = colors.surfaceContainerLow,
            ),
        )
        if (errorMessage != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.extraSmall),
                    tint = colors.error,
                )
                Text(
                    text = errorMessage,
                    style = BookclubThemeValues.type.labelSmall,
                    color = colors.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookclubPage(
    flow: BookclubPageFlow,
    backdrop: PageBackdrop,
    backdropExtent: BookclubPageBackdropExtent = BookclubPageBackdropExtent.Viewport,
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    topPadding: Dp = BookclubSpace.stackMd,
    bottomPadding: Dp = BookclubSpace.pageEnd,
    decoration: BookclubPageDecoration = BookclubPageDecoration.None,
    content: @Composable ColumnScope.() -> Unit,
) {
    com.bookclub.app.ui.RecompositionProbe("BookclubPage")
    @Composable
    fun PageColumn() {
        val scrollModifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())

        if (backdropExtent == BookclubPageBackdropExtent.Content) {
            Box(scrollModifier) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = topPadding, bottom = bottomPadding),
                ) {
                    BookclubPageBackdrop(
                        mode = backdrop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = BookclubSpace.pageHorizontalInset),
                        verticalArrangement = Arrangement.spacedBy(flow.sectionSpacing),
                        content = content,
                    )
                }
            }
        } else {
            Column(
                modifier = scrollModifier
                    .padding(horizontal = BookclubSpace.pageHorizontalInset)
                    .padding(top = topPadding, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(flow.sectionSpacing),
                content = content,
            )
        }
    }

    @Composable
    fun PageBackground() {
        Box(Modifier.fillMaxSize().background(BookclubThemeValues.colors.surface)) {
            if (decoration == BookclubPageDecoration.AuthPattern) {
                BookclubPatternBackground()
            }
            BookclubPageBackdrop(backdrop)
            PageColumn()
        }
    }

    if (onRefresh == null) {
        Box(modifier.fillMaxSize()) { PageBackground() }
    } else {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier.fillMaxSize().background(BookclubThemeValues.colors.surface),
        ) {
            PageBackground()
        }
    }
}

/**
 * Lazy counterpart to [BookclubPage] for destinations whose accepted projection can
 * contain hundreds of independently expandable rows. The background and shell insets
 * stay identical; only the content surface changes from an eager Column to a LazyColumn.
 */
@Composable
fun BookclubLazyPage(
    flow: BookclubPageFlow,
    backdrop: PageBackdrop,
    modifier: Modifier = Modifier,
    topPadding: Dp = BookclubSpace.stackMd,
    bottomPadding: Dp = BookclubSpace.pageEnd,
    itemSpacing: Dp = flow.sectionSpacing,
    decoration: BookclubPageDecoration = BookclubPageDecoration.None,
    content: LazyListScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(BookclubThemeValues.colors.surface)) {
        if (decoration == BookclubPageDecoration.AuthPattern) {
            BookclubPatternBackground()
        }
        BookclubPageBackdrop(backdrop)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = BookclubSpace.pageHorizontalInset),
            contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
            content = content,
        )
    }
}

/**
 * A named decorative page layer. The generated masters are complete viewport compositions,
 * including their approved fade into the terminal page surface. Android draws each one once
 * with aspect-fill sizing, clipped and top-aligned to the viewport. No extra runtime alpha,
 * mask, or secondary fade is applied over the approved composition.
 */
@Composable
private fun BookclubPageBackdrop(
    mode: PageBackdrop,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    com.bookclub.app.ui.RecompositionProbe("BookclubPageBackdrop")
    val resource = when (mode) {
        PageBackdrop.None -> null
        PageBackdrop.Home -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_home_dark
        } else {
            R.drawable.page_backdrop_home_light
        }
        PageBackdrop.ClubDetail -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_club_detail_dark
        } else {
            R.drawable.page_backdrop_club_detail_light
        }
        PageBackdrop.Literary -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_literary_dark
        } else {
            R.drawable.page_backdrop_literary_light
        }
        PageBackdrop.Achievements -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_achievements_dark
        } else {
            R.drawable.page_backdrop_achievements_light
        }
        PageBackdrop.Reactions -> if (BookclubThemeValues.isDarkTheme) {
            R.drawable.page_backdrop_reactions_dark
        } else {
            R.drawable.page_backdrop_reactions_light
        }
    }
    resource?.let {
        Image(
            painter = painterResource(it),
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
        )
    }
}

@Composable
private fun BookclubPatternBackground() {
    val surface = BookclubThemeValues.colors.surface
    val transition = rememberInfiniteTransition(label = "Bookclub auth backdrop")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = -1f,
        animationSpec = infiniteRepeatable(
            animation = tween(BookclubMotion.authBackdropMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "Bookclub auth backdrop offset",
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val tileHeight = maxWidth / BookclubLayout.readingRoomAspectRatio
        val tileCount = (maxHeight / tileHeight).toInt() + 2
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = tileHeight * drift),
        ) {
            repeat(tileCount) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(tileHeight),
                ) {
                    Image(
                        painter = painterResource(R.drawable.reading_room),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(BookclubLayout.authPatternTint),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    0f to surface,
                                    BookclubLayout.authPatternFadeInFraction to Color.Transparent,
                                    BookclubLayout.authPatternFadeOutFraction to Color.Transparent,
                                    BookclubLayout.fullAlpha to surface,
                                )
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun BookclubAuthHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(
            text = title,
            style = BookclubThemeValues.type.headlineLarge,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            text = subtitle,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

enum class BookclubNoticeTone { Info, Error, Success }

enum class BookclubNoticeLeading { Automatic, Progress, None }

@Composable
fun BookclubNotice(text: String, isError: Boolean, modifier: Modifier = Modifier) {
    BookclubNotice(
        text = text,
        tone = if (isError) BookclubNoticeTone.Error else BookclubNoticeTone.Info,
        modifier = modifier,
    )
}

@Composable
fun BookclubNotice(
    text: String,
    tone: BookclubNoticeTone = BookclubNoticeTone.Info,
    modifier: Modifier = Modifier,
    leading: BookclubNoticeLeading = BookclubNoticeLeading.Automatic,
) {
    val colors = BookclubThemeValues.colors
    val resolvedTone = if (leading == BookclubNoticeLeading.Progress) BookclubNoticeTone.Info else tone
    val container = when (resolvedTone) {
        BookclubNoticeTone.Info -> colors.primaryFixed
        BookclubNoticeTone.Error -> colors.errorContainer
        BookclubNoticeTone.Success -> colors.tertiaryContainer
    }
    val foreground = when (resolvedTone) {
        BookclubNoticeTone.Info -> colors.onPrimaryFixedVariant
        BookclubNoticeTone.Error -> colors.onErrorContainer
        BookclubNoticeTone.Success -> colors.onTertiary
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.card),
        color = container,
        contentColor = foreground,
    ) {
        Row(
            modifier = Modifier.padding(BookclubSpace.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.Top,
        ) {
            when (leading) {
                BookclubNoticeLeading.Progress -> CircularProgressIndicator(
                    modifier = Modifier.size(BookclubIconSize.medium),
                    strokeWidth = BookclubRadius.ghostBorder,
                    color = colors.primary,
                )
                BookclubNoticeLeading.Automatic -> Icon(
                    imageVector = when (resolvedTone) {
                        BookclubNoticeTone.Info -> Icons.Outlined.Info
                        BookclubNoticeTone.Error -> Icons.Outlined.ErrorOutline
                        BookclubNoticeTone.Success -> Icons.Outlined.CheckCircle
                    },
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                )
                BookclubNoticeLeading.None -> Unit
            }
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.bodyMedium,
            )
        }
    }
}

@Composable
fun BookclubInlineLink(
    label: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        modifier = modifier
            .bookclubPress(
                role = Role.Button,
                shape = RoundedCornerShape(BookclubRadius.pill),
                onClick = onClick,
            )
            .padding(vertical = BookclubSpace.stackSm),
        color = BookclubThemeValues.colors.primary,
        style = BookclubThemeValues.type.labelBold,
        textAlign = textAlign,
    )
}

@Composable
fun BookclubChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowsMultiline: Boolean = false,
    fillsWidth: Boolean = false,
    unselectedAccent: BookclubAccent? = null,
) {
    val colors = BookclubThemeValues.colors
    val unselectedForeground = unselectedAccent?.ink ?: colors.onSurfaceVariant
    val unselectedFill = unselectedAccent?.fill?.copy(alpha = colors.primaryTint16Opacity)
        ?: colors.surfaceContainerLowest
    Box(
        modifier = modifier
            .then(
                if (allowsMultiline) {
                    Modifier.heightIn(min = BookclubSpace.minimumTouchTarget)
                } else {
                    Modifier.height(BookclubSpace.minimumTouchTarget)
                }
            )
            .bookclubSelectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                shape = RoundedCornerShape(BookclubRadius.pill),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = if (allowsMultiline) {
                Modifier.fillMaxWidth().heightIn(min = BookclubSpace.chipHeight)
            } else if (fillsWidth) {
                Modifier.fillMaxWidth().height(BookclubSpace.chipHeight)
            } else {
                Modifier.height(BookclubSpace.chipHeight)
            },
            shape = RoundedCornerShape(BookclubRadius.pill),
            color = if (selected) colors.primaryFixed else unselectedFill,
            contentColor = if (selected) colors.onPrimaryFixedVariant else unselectedForeground,
            border = if (selected) null else BorderStroke(
                BookclubRadius.hairline,
                colors.outlineVariant,
            ),
        ) {
            Box(
                modifier = Modifier.padding(
                    horizontal = BookclubSpace.s2,
                    vertical = if (allowsMultiline) BookclubSpace.s1 else BookclubSpace.zero,
                ),
                contentAlignment = Alignment.Center,
            ) {
                if (allowsMultiline) {
                    Text(
                        label,
                        modifier = if (fillsWidth) Modifier.fillMaxWidth() else Modifier,
                        style = BookclubThemeValues.type.labelBold,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(label, style = BookclubThemeValues.type.labelBold)
                }
            }
        }
    }
}

@Composable
fun BookclubSearchField(
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    clearLabel: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder) },
        leadingIcon = {
            Icon(
                Icons.Outlined.Search,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.search),
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                BookclubIconButton(
                    icon = Icons.Outlined.Clear,
                    contentDescription = clearLabel,
                    onClick = { onValueChange("") },
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(BookclubRadius.input),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = BookclubThemeValues.colors.primary,
            unfocusedBorderColor = BookclubThemeValues.colors.outlineVariant,
            focusedContainerColor = BookclubThemeValues.colors.surfaceContainerLowest,
            unfocusedContainerColor = BookclubThemeValues.colors.surfaceContainerLowest,
        ),
    )
}

@Composable
fun BookclubFooterLink(
    prompt: String,
    action: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            prompt,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Spacer(Modifier.width(BookclubSpace.s1))
        BookclubInlineLink(action, onClick = onClick)
    }
}

/** The glyph tile may describe content with an accent or remain neutral for a transport failure. */
sealed interface BookclubEmptyStateTone {
    data object Neutral : BookclubEmptyStateTone
    data class Accent(val value: BookclubAccent) : BookclubEmptyStateTone
}

@Composable
fun BookclubEmptyState(
    title: String,
    body: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: BookclubAccent? = null,
    tone: BookclubEmptyStateTone? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    isLoading: Boolean = false,
    @DrawableRes illustration: Int? = null,
    actionVariant: BookclubButtonVariant = BookclubButtonVariant.Solid,
    sideArt: BookclubEmptyStateSideArt? = null,
) {
    val colors = BookclubThemeValues.colors
    val resolvedTone = tone ?: BookclubEmptyStateTone.Accent(
        accent ?: BookclubThemeValues.accents.cobalt,
    )
    val artworkFill = when (resolvedTone) {
        BookclubEmptyStateTone.Neutral -> colors.surfaceContainerHigh
        is BookclubEmptyStateTone.Accent -> resolvedTone.value.fill
    }
    val artworkInk = when (resolvedTone) {
        BookclubEmptyStateTone.Neutral -> colors.onSurfaceVariant
        is BookclubEmptyStateTone.Accent -> resolvedTone.value.ink
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.card),
        color = colors.surfaceContainerLowest,
        shadowElevation = BookclubShadows.level1().elevation,
    ) {
        Box {
        if (sideArt != null) {
            BookclubEmptyStateSideArtBackdrop(sideArt, Modifier.matchParentSize())
        }
        Column(horizontalAlignment = Alignment.Start) {
            if (illustration != null) {
                BookclubEmptyStateBackdrop(illustration)
            }
            Column(
                modifier = Modifier
                    .padding(horizontal = BookclubSpace.cardPaddingLg)
                    .padding(
                        top = if (illustration == null) BookclubSpace.cardPaddingLg else BookclubSpace.stackSm,
                        bottom = BookclubSpace.cardPaddingLg,
                    ),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                if (illustration == null && sideArt == null) {
                    Box(
                        modifier = Modifier
                            .size(BookclubSpace.emptyArtwork)
                            .background(artworkFill, RoundedCornerShape(BookclubRadius.small)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(BookclubSpace.emptyIcon),
                            tint = artworkInk,
                        )
                    }
                }
                Text(
                    title,
                    style = BookclubThemeValues.type.headlineSmall,
                    color = BookclubThemeValues.colors.onSurface,
                )
                Text(
                    body,
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                if (action != null && onAction != null) {
                    BookclubButton(
                        label = action,
                        onClick = onAction,
                        modifier = Modifier.padding(top = BookclubSpace.micro),
                        variant = actionVariant,
                        size = BookclubButtonSize.Medium,
                        enabled = !isLoading,
                        isLoading = isLoading,
                    )
                }
            }
        }
        }
    }
}

/** Trailing-side art for an empty-state card (`components.emptyState.sideArt`). */
enum class BookclubEmptyStateSideArt(
    @DrawableRes val drawable: Int,
    val heightScale: Float,
    val verticalAnchor: Float,
    /** Leading edge of the art, or null when it is trailing-aligned. */
    val leadingOffset: Dp?,
) {
    Club(R.drawable.home_empty_club, BookclubSideArt.clubHeightScale, BookclubSideArt.clubVerticalAnchor, null),
    Reading(
        R.drawable.home_empty_reading,
        BookclubSideArt.readingHeightScale,
        BookclubSideArt.readingVerticalAnchor,
        BookclubSideArt.readingLeadingOffset,
    ),
}

@Composable
private fun BookclubEmptyStateSideArtBackdrop(art: BookclubEmptyStateSideArt, modifier: Modifier = Modifier) {
    val opacity = if (BookclubThemeValues.isDarkTheme) {
        BookclubEmphasis.emptySideArtOpacityDark
    } else {
        BookclubEmphasis.emptySideArtOpacity
    }
    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.horizontalGradient(
                        BookclubSideArt.fadeStart to Color.Transparent,
                        BookclubSideArt.fadeEnd to Color.Black,
                        startX = 0f,
                        endX = size.width,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
            .clearAndSetSemantics {},
    ) {
        // Cover semantics: tall enough for heightScale, and wide enough to reach the trailing edge.
        val height = maxOf(maxHeight * art.heightScale, (maxWidth - (art.leadingOffset ?: 0.dp)) / BookclubSideArt.aspectRatio)
        val width = height * BookclubSideArt.aspectRatio
        Image(
            painter = painterResource(art.drawable),
            contentDescription = null,
            modifier = Modifier
                .wrapContentSize(Alignment.TopStart, unbounded = true)
                .offset(
                    x = art.leadingOffset ?: (maxWidth - width),
                    y = (maxHeight - height) * art.verticalAnchor,
                )
                .size(width, height)
                .alpha(opacity),
            contentScale = ContentScale.FillBounds,
        )
    }
}

/** The empty-state illustration as the card's top-band backdrop, faded into the card surface. */
@Composable
private fun BookclubEmptyStateBackdrop(@DrawableRes illustration: Int) {
    val surface = BookclubThemeValues.colors.surfaceContainerLowest
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(BookclubSize.emptyIllustration)
            .clipToBounds()
            .clearAndSetSemantics {},
    ) {
        // The artwork is square; crop its top so the band frames the focal area.
        Image(
            painter = painterResource(illustration),
            contentDescription = null,
            modifier = Modifier
                .requiredSize(maxWidth)
                .align(Alignment.TopStart)
                .offset(y = -maxWidth * 0.10f)
                .alpha(BookclubEmphasis.emptyIllustrationOpacity),
            contentScale = ContentScale.Crop,
        )
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.5f to surface.copy(alpha = 0f),
                        1f to surface,
                    ),
                ),
        )
    }
}

data class BookclubTabItem(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon,
)

@Composable
fun BookclubTabBar(
    items: List<BookclubTabItem>,
    selection: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BookclubThemeValues.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surfaceContainerLowest,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BookclubSpace.dividerHeight)
                    .background(colors.outlineVariant),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubSpace.tabBarHeight)
                    .navigationBarsPadding()
                    .padding(horizontal = BookclubSpace.s1, vertical = BookclubSpace.micro),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val selected = item.tab == selection
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) {
                            BookclubLayout.fullAlpha
                        } else {
                            BookclubLayout.inactiveTabIconScale
                        },
                        animationSpec = tween(
                            durationMillis = BookclubMotion.baseMillis,
                            easing = BookclubMotion.pressEasing,
                        ),
                        label = "tab-icon-scale",
                    )
                    Column(
                        modifier = Modifier
                            .testTag("tab.${item.tab.name.lowercase()}")
                            .weight(1f)
                            .bookclubSelectable(
                                selected = selected,
                                role = Role.Tab,
                                shape = RoundedCornerShape(BookclubRadius.pill),
                                onClick = { onSelect(item.tab) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(BookclubSpace.tabIndicatorWidth)
                                .height(BookclubSpace.tabIndicatorHeight)
                                .background(
                                    if (selected) colors.primaryFixed else Color.Transparent,
                                    RoundedCornerShape(BookclubRadius.pill),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.icon,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(BookclubIconSize.tab)
                                    .scale(iconScale),
                                tint = if (selected) colors.onPrimaryFixedVariant else colors.onSurfaceVariant,
                            )
                        }
                        Text(
                            item.label,
                            modifier = Modifier.fillMaxWidth(),
                            style = BookclubThemeValues.type.labelSmall,
                            color = if (selected) colors.primary else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
