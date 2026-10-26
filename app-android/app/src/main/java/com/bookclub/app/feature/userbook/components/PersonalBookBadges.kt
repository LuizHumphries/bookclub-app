package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.theme.BookclubSpace

/** Reading-status badge plus the optional category badge. */
@Composable
internal fun PersonalBookBadges(statusLabel: String, isProgress: Boolean, category: String?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookclubStatusBadge(
            statusLabel,
            tone = if (isProgress) {
                BookclubStatusBadgeTone.Progress
            } else {
                BookclubStatusBadgeTone.Neutral
            },
        )
        category?.let { BookclubStatusBadge(it) }
    }
}
