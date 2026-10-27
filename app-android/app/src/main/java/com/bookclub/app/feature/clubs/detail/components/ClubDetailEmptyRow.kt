package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubDetailEmptyRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Box(
                modifier = Modifier
                    .size(BookclubSpace.avatarDefault)
                    .clip(RoundedCornerShape(BookclubRadius.small))
                    .background(BookclubThemeValues.colors.primaryTint10),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                    tint = BookclubThemeValues.colors.primary,
                )
            }
            Text(text, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}
