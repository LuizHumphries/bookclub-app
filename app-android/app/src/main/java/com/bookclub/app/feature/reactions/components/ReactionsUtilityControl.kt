package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReactionsUtilityControl(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: BookclubAccent? = null,
    showsDisclosure: Boolean = true,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    onClick: () -> Unit,
) {
    val containerColor = accent?.fill ?: BookclubThemeValues.colors.surfaceContainerLowest
    val contentColor = accent?.ink ?: BookclubThemeValues.colors.onSurface
    val outlineColor = accent?.ink ?: BookclubThemeValues.colors.outlineVariant
    OutlinedButton(
        onClick = { if (!readOnly) onClick() },
        // Material's disabled OutlinedButton makes the entire row nearly disappear. A
        // read-only Club privacy value must remain visible for stable geometry and TalkBack.
        enabled = enabled || readOnly,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .then(if (readOnly) Modifier.semantics { disabled() } else Modifier),
        shape = RoundedCornerShape(BookclubRadius.pill),
        border = BorderStroke(BookclubRadius.hairline, outlineColor),
        contentPadding = PaddingValues(horizontal = BookclubSpace.s2),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.padding(end = BookclubSpace.stackSm).size(BookclubIconSize.medium),
        )
        Text(
            label,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Clip,
            style = BookclubThemeValues.type.labelSmall,
        )
        if (showsDisclosure) {
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
            )
        }
    }
}
