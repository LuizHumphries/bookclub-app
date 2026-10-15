package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
@Composable
internal fun PersonalBookAudienceChip(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A quiet text control in the note's own ink: the audience is a fact about the note, so the
    // note text (not this control) carries the eye. No fill or outline.
    Row(
        modifier = modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { this.contentDescription = contentDescription },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(BookclubIconSize.small))
        Text(label, style = BookclubThemeValues.type.labelSmall, color = tint, modifier = Modifier.weight(1f, fill = false))
        Icon(
            Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(BookclubIconSize.small),
        )
    }
}
