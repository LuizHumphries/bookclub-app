package com.bookclub.app.feature.reactions.composer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionComposerAudienceChoice(
    label: String,
    body: String,
    testTag: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    accent: BookclubAccent,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubSelectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(BookclubRadius.small),
        color = if (selected) accent.fill else BookclubThemeValues.colors.surfaceContainerLowest,
        contentColor = BookclubThemeValues.colors.onSurface,
        border = BorderStroke(
            BookclubRadius.hairline,
            if (selected) accent.ink else BookclubThemeValues.colors.outlineVariant,
        ),
        tonalElevation = if (selected) BookclubSpace.micro else BookclubSpace.zero,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BookclubSpace.s2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) accent.ink else BookclubThemeValues.colors.onSurfaceVariant,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                Text(label, style = BookclubThemeValues.type.bodyMedium, fontWeight = FontWeight.Medium)
                Text(body, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Icon(
                if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) accent.ink else BookclubThemeValues.colors.outline,
                modifier = Modifier.size(BookclubIconSize.medium),
            )
        }
    }
}
