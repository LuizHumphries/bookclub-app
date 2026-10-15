package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** "See more notes" row under the inline preview; opens the full sheet. */
@Composable
internal fun CommunityNotesSeeMoreButton(
    copy: ProductCopy,
    language: ProductLanguage,
    action: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .testTag("community-notes.see-more")
            .clickable(role = Role.Button) { action() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            copy.text("communityNotesSeeMore", language),
            modifier = Modifier.weight(1f),
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurface,
        )
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = BookclubThemeValues.colors.onSurfaceVariant,
            modifier = Modifier.size(BookclubIconSize.medium),
        )
    }
}
