package com.bookclub.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.app.AppTab
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

enum class BookclubButtonVariant {
    Solid,
    Text,
    Ghost,
}

@Composable
fun BookclubButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: BookclubButtonVariant = BookclubButtonVariant.Solid,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val colors = BookclubThemeValues.colors
    val shape = RoundedCornerShape(BookclubRadius.pill)
    val content: @Composable () -> Unit = {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(BookclubIconSize.large),
                strokeWidth = BookclubRadius.ghostBorder,
                color = if (variant == BookclubButtonVariant.Solid) colors.onPrimary else colors.primary,
            )
        } else {
            Text(label, style = BookclubThemeValues.type.labelBold)
        }
    }

    when (variant) {
        BookclubButtonVariant.Solid -> Button(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .height(BookclubSpace.controlHeight),
            enabled = enabled && !isLoading,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary,
            ),
            content = { content() },
        )
        BookclubButtonVariant.Text -> TextButton(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .height(BookclubSpace.controlHeight),
            enabled = enabled && !isLoading,
            shape = shape,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.primary),
            content = { content() },
        )
        BookclubButtonVariant.Ghost -> Button(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .height(BookclubSpace.controlHeight),
            enabled = enabled && !isLoading,
            shape = shape,
            border = BorderStroke(BookclubRadius.ghostBorder, colors.outlineVariant),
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
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val colors = BookclubThemeValues.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, style = BookclubThemeValues.type.labelBold) },
        placeholder = if (placeholder.isEmpty()) null else {
            { Text(placeholder, style = BookclubThemeValues.type.bodyMedium) }
        },
        textStyle = BookclubThemeValues.type.bodyMedium,
        isError = errorMessage != null,
        supportingText = errorMessage?.let { message ->
            { Text(message, style = BookclubThemeValues.type.labelSmall) }
        },
        singleLine = true,
        shape = RoundedCornerShape(BookclubRadius.input),
        visualTransformation = if (secure && !revealed) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        trailingIcon = if (secure && onToggleVisibility != null) {
            {
                IconButton(onClick = onToggleVisibility) {
                    Icon(
                        imageVector = if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (revealed) hideLabel else revealLabel,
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
            focusedContainerColor = colors.surfaceContainerLowest,
            unfocusedContainerColor = colors.surfaceContainerLowest,
            errorContainerColor = colors.errorContainer.copy(alpha = 0.16f),
        ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookclubPage(
    modifier: Modifier = Modifier,
    isRefreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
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
                .padding(top = BookclubSpace.s2, bottom = BookclubSpace.s3),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
            content = content,
        )
    }

    if (onRefresh == null) {
        Box(modifier.fillMaxSize().background(BookclubThemeValues.colors.surface)) { PageColumn() }
    } else {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier.fillMaxSize().background(BookclubThemeValues.colors.surface),
        ) {
            PageColumn()
        }
    }
}

@Composable
fun BookclubAuthHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Text(
            text = title,
            style = BookclubThemeValues.type.headlineLarge,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            text = subtitle,
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
fun BookclubNotice(text: String, isError: Boolean, modifier: Modifier = Modifier) {
    val colors = BookclubThemeValues.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.card),
        color = if (isError) colors.errorContainer else colors.primaryFixed,
        contentColor = if (isError) colors.onErrorContainer else colors.onPrimaryFixedVariant,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(BookclubSpace.cardPadding),
            style = BookclubThemeValues.type.labelBold,
        )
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
            color = if (selected) colors.primaryFixed else colors.surfaceContainerLow,
            contentColor = if (selected) colors.onPrimaryFixedVariant else colors.onSurfaceVariant,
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
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        Box(
            modifier = Modifier
                .size(BookclubSpace.emptyArtwork)
                .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(BookclubSpace.emptyIcon),
                tint = BookclubThemeValues.colors.onPrimaryFixedVariant,
            )
        }
        Text(
            title,
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            body,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null && onAction != null) {
            BookclubButton(
                label = action,
                onClick = onAction,
                modifier = Modifier.padding(top = BookclubSpace.s1),
                variant = BookclubButtonVariant.Ghost,
            )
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
