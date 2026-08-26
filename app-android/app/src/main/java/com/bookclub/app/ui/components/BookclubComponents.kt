package com.bookclub.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.R
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.app.AppTab
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

enum class BookclubButtonVariant {
    Solid,
    Tonal,
    Danger,
    Text,
    Ghost,
}

enum class BookclubButtonSize(val height: Dp, val horizontalPadding: Dp) {
    Large(BookclubSpace.controlHeight, 28.dp),
    Medium(48.dp, 24.dp),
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
) {
    val colors = BookclubThemeValues.colors
    val shape = RoundedCornerShape(BookclubRadius.pill)
    val buttonModifier = modifier
        .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
        .height(size.height)
    val contentPadding = PaddingValues(horizontal = if (fullWidth) 0.dp else size.horizontalPadding)
    val foreground = when (variant) {
        BookclubButtonVariant.Solid -> colors.onPrimary
        BookclubButtonVariant.Tonal -> colors.onPrimaryFixedVariant
        BookclubButtonVariant.Danger -> colors.onErrorContainer
        BookclubButtonVariant.Text,
        BookclubButtonVariant.Ghost -> colors.primary
    }
    val content: @Composable () -> Unit = {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(BookclubIconSize.large),
                strokeWidth = BookclubRadius.ghostBorder,
                color = foreground,
            )
        } else {
            Row(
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
            }
        }
    }

    when (variant) {
        BookclubButtonVariant.Solid -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled && !isLoading,
            shape = shape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ),
            content = { content() },
        )
        BookclubButtonVariant.Tonal -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled && !isLoading,
            shape = shape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryFixed,
                contentColor = colors.onPrimaryFixedVariant,
            ),
            content = { content() },
        )
        BookclubButtonVariant.Danger -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled && !isLoading,
            shape = shape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.errorContainer,
                contentColor = colors.onErrorContainer,
            ),
            content = { content() },
        )
        BookclubButtonVariant.Text -> TextButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled && !isLoading,
            shape = shape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.primary),
            content = { content() },
        )
        BookclubButtonVariant.Ghost -> Button(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled && !isLoading,
            shape = shape,
            contentPadding = contentPadding,
            border = BorderStroke(BookclubRadius.ghostBorder, colors.primary),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = colors.primary,
            ),
            content = { content() },
        )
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
) {
    val colors = BookclubThemeValues.colors
    Column(
        modifier = modifier.fillMaxWidth(),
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
            modifier = Modifier
                .fillMaxWidth()
                .height(BookclubSpace.controlHeight),
            placeholder = if (placeholder.isEmpty()) null else {
                { Text(placeholder, style = BookclubThemeValues.type.bodyMedium) }
            },
            textStyle = BookclubThemeValues.type.bodyMedium,
            enabled = enabled,
            isError = errorMessage != null,
            singleLine = true,
            shape = RoundedCornerShape(BookclubRadius.input),
            visualTransformation = if (secure && !revealed) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            trailingIcon = if (secure && onToggleVisibility != null) {
                {
                    IconButton(onClick = onToggleVisibility, enabled = enabled) {
                        Icon(
                            imageVector = if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (revealed) hideLabel else revealLabel,
                            modifier = Modifier.size(BookclubIconSize.medium),
                        )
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
                focusedContainerColor = colors.surfaceContainerLowest,
                unfocusedContainerColor = colors.surfaceContainerLowest,
                errorContainerColor = colors.surfaceContainerLowest,
                disabledContainerColor = colors.surfaceContainerLow,
            ),
        )
        Row(
            modifier = Modifier.heightIn(min = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (errorMessage != null) {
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
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    topPadding: Dp = BookclubSpace.stackMd,
    bottomPadding: Dp = BookclubSpace.s6,
    showsPattern: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    @Composable
    fun PageColumn() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(top = topPadding, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
            content = content,
        )
    }

    @Composable
    fun PageBackground() {
        Box(Modifier.fillMaxSize().background(BookclubThemeValues.colors.surface)) {
            if (showsPattern) {
                BookclubPatternBackground()
            }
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
                                    1f to surface,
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
    onClick: () -> Unit,
) {
    Text(
        text = label,
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = BookclubSpace.stackSm),
        color = BookclubThemeValues.colors.primary,
        style = BookclubThemeValues.type.labelBold,
    )
}

@Composable
fun BookclubChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BookclubThemeValues.colors
    Box(
        modifier = modifier
            .height(BookclubSpace.minimumTouchTarget)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.height(BookclubSpace.chipHeight),
            shape = RoundedCornerShape(BookclubRadius.pill),
            color = if (selected) colors.primary else colors.surfaceContainerLowest,
            contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
            border = if (selected) null else BorderStroke(
                BookclubRadius.hairline,
                colors.outlineVariant,
            ),
        ) {
            Box(
                modifier = Modifier.padding(horizontal = BookclubSpace.s2),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = BookclubThemeValues.type.labelBold)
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
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Outlined.Clear, contentDescription = clearLabel)
                }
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

@Composable
fun BookclubEmptyState(
    title: String,
    body: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accent: BookclubAccent? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val resolvedAccent = accent ?: BookclubThemeValues.accents.cobalt
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.card),
        color = BookclubThemeValues.colors.surfaceContainerLowest,
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(BookclubSpace.cardPaddingLg),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Box(
                modifier = Modifier
                    .size(BookclubSpace.emptyArtwork)
                    .background(resolvedAccent.fill, RoundedCornerShape(BookclubRadius.small)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubSpace.emptyIcon),
                    tint = resolvedAccent.ink,
                )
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
                    size = BookclubButtonSize.Medium,
                    fullWidth = false,
                )
            }
        }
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
        shadowElevation = BookclubShadows.level2().elevation,
    ) {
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
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1f else BookclubMotion.pressScale,
                    animationSpec = tween(BookclubMotion.baseMillis),
                    label = "tab-scale",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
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
                                .scale(scale),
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
