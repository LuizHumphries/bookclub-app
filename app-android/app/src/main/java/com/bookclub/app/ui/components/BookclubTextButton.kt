package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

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
