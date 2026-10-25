package com.bookclub.app.feature.reactions.models

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.ui.theme.BookclubAccent
import com.bookclub.app.ui.theme.BookclubThemeValues

internal fun pageReactionAudienceIcon(visibility: PageReactionVisibility): ImageVector = when (visibility) {
    PageReactionVisibility.AllClubs -> Icons.Outlined.Public
    PageReactionVisibility.Private -> Icons.Outlined.Lock
    PageReactionVisibility.Club -> Icons.Outlined.Groups
}

@Composable
internal fun pageReactionAudienceAccent(visibility: PageReactionVisibility): BookclubAccent = when (visibility) {
    PageReactionVisibility.AllClubs -> BookclubThemeValues.accents.moss
    PageReactionVisibility.Private -> BookclubThemeValues.accents.cobalt
    PageReactionVisibility.Club -> BookclubThemeValues.accents.amber
}
