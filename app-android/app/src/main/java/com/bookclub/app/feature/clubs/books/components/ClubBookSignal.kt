package com.bookclub.app.feature.clubs.books.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubBookSignal(text: String, systemImage: String, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
    ) {
        Icon(
            Icons.Outlined.Groups,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.extraSmall),
            tint = tint,
        )
        Text(
            text,
            style = BookclubThemeValues.type.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}
