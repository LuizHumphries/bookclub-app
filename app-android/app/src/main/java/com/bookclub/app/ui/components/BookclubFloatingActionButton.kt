package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** A ripple-free floating action with the same resting-to-pressed shadow transition as cards. */
@Composable
fun BookclubFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = BookclubSpace.floatingAction,
    enabled: Boolean = true,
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
                enabled = enabled,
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
