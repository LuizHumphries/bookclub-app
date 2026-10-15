package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubStatusBadge(
    text: String,
    positive: Boolean,
    modifier: Modifier = Modifier,
) {
    BookclubStatusBadge(
        label = text,
        modifier = modifier,
        tone = if (positive) BookclubStatusBadgeTone.Primary else BookclubStatusBadgeTone.Error,
    )
}

@Composable
fun BookclubStatusBadge(
    label: String,
    modifier: Modifier = Modifier,
    tone: BookclubStatusBadgeTone = BookclubStatusBadgeTone.Neutral,
    leadingIcon: ImageVector? = null,
) {
    val containerColor = when (tone) {
        BookclubStatusBadgeTone.Neutral -> BookclubThemeValues.colors.surfaceContainerHigh
        BookclubStatusBadgeTone.Primary -> BookclubThemeValues.colors.primaryFixed
        BookclubStatusBadgeTone.Progress -> BookclubThemeValues.colors.tertiaryTint10
        BookclubStatusBadgeTone.Error -> BookclubThemeValues.colors.errorContainer
        BookclubStatusBadgeTone.Rating -> BookclubThemeValues.accents.amber.fill
    }
    val contentColor = when (tone) {
        BookclubStatusBadgeTone.Neutral -> BookclubThemeValues.colors.onSurfaceVariant
        BookclubStatusBadgeTone.Primary -> BookclubThemeValues.colors.onPrimaryFixedVariant
        BookclubStatusBadgeTone.Progress -> BookclubThemeValues.colors.tertiary
        BookclubStatusBadgeTone.Error -> BookclubThemeValues.colors.onErrorContainer
        BookclubStatusBadgeTone.Rating -> BookclubThemeValues.accents.amber.ink
    }
    Surface(
        modifier = modifier.heightIn(min = BookclubSpace.badgeHeight),
        shape = RoundedCornerShape(BookclubRadius.pill),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = BookclubSpace.stackSm, vertical = BookclubSpace.micro),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = leadingIcon ?: if (tone == BookclubStatusBadgeTone.Rating) Icons.Filled.Star else null
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.extraSmall),
                )
            }
            Text(
                label,
                style = BookclubThemeValues.type.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
