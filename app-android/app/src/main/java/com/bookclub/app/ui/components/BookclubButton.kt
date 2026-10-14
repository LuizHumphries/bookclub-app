package com.bookclub.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubChangelogMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
