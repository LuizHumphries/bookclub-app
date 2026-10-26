package com.bookclub.app.ui.components

import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadow
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.bookclubShadow

@Composable
fun BookclubCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    containerColor: Color = BookclubThemeValues.colors.surfaceContainerLowest,
    contentPadding: Dp = BookclubSpace.cardPaddingLg,
    contentSpacing: Dp = BookclubSpace.stackSm,
    pressInteractionSource: MutableInteractionSource? = null,
    restingShadow: BookclubShadow? = BookclubShadows.level1(),
    enabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(BookclubRadius.card)
    val interactionModifier = when {
        onClick != null -> Modifier.bookclubPress(
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = Role.Button,
            shape = shape,
            restingShadow = restingShadow,
            onClick = onClick,
        )
        pressInteractionSource != null -> Modifier.indication(
            interactionSource = pressInteractionSource,
            indication = rememberBookclubPressIndication(shape, restingShadow),
        )
        else -> Modifier
    }
    Surface(
        modifier = modifier.fillMaxWidth()
            .bookclubShadow(if (onClick == null && pressInteractionSource == null) restingShadow else null, shape)
            .then(interactionModifier),
        shape = shape,
        color = containerColor.compositeOver(BookclubThemeValues.colors.surface),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(contentSpacing),
            content = content,
        )
    }
}
