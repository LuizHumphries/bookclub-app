package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
