package com.bookclub.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    allowsMultiline: Boolean = false,
    fillsWidth: Boolean = false,
    unselectedAccent: BookclubAccent? = null,
) {
    val colors = BookclubThemeValues.colors
    val unselectedForeground = unselectedAccent?.ink ?: colors.onSurfaceVariant
    val unselectedFill = unselectedAccent?.fill?.copy(alpha = colors.primaryTint16Opacity)
        ?: colors.surfaceContainerLowest
    Box(
        modifier = modifier
            .then(
                if (allowsMultiline) {
                    Modifier.heightIn(min = BookclubSpace.minimumTouchTarget)
                } else {
                    Modifier.height(BookclubSpace.minimumTouchTarget)
                }
            )
            .bookclubSelectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                shape = RoundedCornerShape(BookclubRadius.pill),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = if (allowsMultiline) {
                Modifier.fillMaxWidth().heightIn(min = BookclubSpace.chipHeight)
            } else if (fillsWidth) {
                Modifier.fillMaxWidth().height(BookclubSpace.chipHeight)
            } else {
                Modifier.height(BookclubSpace.chipHeight)
            },
            shape = RoundedCornerShape(BookclubRadius.pill),
            color = if (selected) colors.primaryFixed else unselectedFill,
            contentColor = if (selected) colors.onPrimaryFixedVariant else unselectedForeground,
            border = if (selected) null else BorderStroke(
                BookclubRadius.hairline,
                colors.outlineVariant,
            ),
        ) {
            Box(
                modifier = Modifier.padding(
                    horizontal = BookclubSpace.s2,
                    vertical = if (allowsMultiline) BookclubSpace.s1 else BookclubSpace.zero,
                ),
                contentAlignment = Alignment.Center,
            ) {
                if (allowsMultiline) {
                    Text(
                        label,
                        modifier = if (fillsWidth) Modifier.fillMaxWidth() else Modifier,
                        style = BookclubThemeValues.type.labelBold,
                        textAlign = TextAlign.Center,
                    )
                } else {
                    Text(label, style = BookclubThemeValues.type.labelBold)
                }
            }
        }
    }
}
