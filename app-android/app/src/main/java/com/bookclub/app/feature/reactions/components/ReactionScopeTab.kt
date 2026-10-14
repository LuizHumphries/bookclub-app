package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.ui.components.bookclubSelectable
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReactionScopeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .bookclubSelectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(BookclubRadius.pill),
        color = if (selected) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.surfaceContainerLowest,
        contentColor = if (selected) BookclubThemeValues.colors.onPrimary else BookclubThemeValues.colors.onSurface,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .padding(horizontal = BookclubSpace.s2),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label,
                style = BookclubThemeValues.type.labelBold,
            )
        }
    }
}
