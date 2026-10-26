package com.bookclub.app.feature.clubs.members.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.components.BookclubChevron
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One action in the member actions sheet: icon, title and a chevron on a tinted row. */
@Composable
internal fun ClubMemberActionRow(
    title: String,
    systemImage: ImageVector,
    tint: Color,
    titleColor: Color,
    fill: Color,
    action: () -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .bookclubPress(
                enabled = enabled,
                role = Role.Button,
                interactionSource = androidx.compose.runtime.remember { MutableInteractionSource() },
                showIndication = false,
                onClick = action,
            )
            .heightIn(min = BookclubSpace.controlHeight)
            .background(fill)
            .padding(horizontal = BookclubSpace.cardPaddingLg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        Box(Modifier.size(BookclubSpace.tapTarget), contentAlignment = Alignment.Center) {
            Icon(systemImage, contentDescription = null, modifier = Modifier.size(BookclubIconSize.medium), tint = tint)
        }
        Text(
            title,
            modifier = Modifier.weight(1f),
            style = BookclubThemeValues.type.bodyMedium,
            color = titleColor,
        )
        BookclubChevron(size = BookclubIconSize.small, tint = BookclubThemeValues.colors.outline)
    }
}
