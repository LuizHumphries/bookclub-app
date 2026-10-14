package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.bookclub.app.ui.theme.BookclubEmphasis
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubSectionTitle(
    title: String,
    count: Int? = null,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leadingIconSize: Dp = BookclubIconSize.small,
    leadingIconTint: Color = BookclubThemeValues.colors.onSurfaceVariant,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        leadingIcon?.let { icon ->
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(leadingIconSize),
                tint = leadingIconTint,
            )
        }
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f).semantics { heading() },
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            count?.let {
                Text(
                    it.toString(),
                    modifier = Modifier.alignByBaseline(),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurface.copy(alpha = BookclubEmphasis.sectionHeaderCountOpacity),
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            BookclubTextButton(
                label = actionLabel,
                onClick = onAction,
                modifier = Modifier,
            )
        }
    }
}
