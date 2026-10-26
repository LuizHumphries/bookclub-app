package com.bookclub.app.feature.badges.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BadgesSessionLostState(copy: BookclubCopy) {
    BookclubEmptyState(copy.text("badgesFailedTitle"), copy.text("badgesFailedBody"), Icons.Outlined.PersonOff, accent = BookclubThemeValues.accents.cobalt)
}
