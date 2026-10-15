package com.bookclub.app.feature.auth.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun AccountFooterLink(
    prompt: String,
    action: String,
    onTap: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            prompt,
            style = BookclubThemeValues.type.labelBold.copy(fontWeight = FontWeight.Normal),
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .heightIn(min = 44.dp)
                .bookclubPress(
                    role = Role.Button,
                    shape = RoundedCornerShape(BookclubRadius.pill),
                    onClick = onTap,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                action,
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.primary,
            )
        }
    }
}
