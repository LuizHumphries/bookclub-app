package com.bookclub.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.bookclubShadow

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
        modifier = modifier.fillMaxWidth().bookclubShadow(BookclubShadows.level1(), RoundedCornerShape(BookclubRadius.card)),
        shape = RoundedCornerShape(BookclubRadius.card),
        color = colors.surfaceContainerLowest,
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
