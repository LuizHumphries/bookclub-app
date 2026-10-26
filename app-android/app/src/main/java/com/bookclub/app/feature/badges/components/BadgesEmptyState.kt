package com.bookclub.app.feature.badges.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun BadgesEmptyState(copy: BookclubCopy) {
    BookclubEmptyState(copy.text("badgesEmptyTitle"), copy.text("badgesEmptyBody"), Icons.Outlined.WorkspacePremium, accent = BookclubThemeValues.accents.cobalt)
}
