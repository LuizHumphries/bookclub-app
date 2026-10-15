package com.bookclub.app.feature.clubs.invitations

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubInvitation
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.theme.BookclubSpace

/** Invitation rows in one card, separated by dividers. */
@Composable
internal fun ClubInvitationsList(
    rows: List<ClubInvitation>,
    copy: ProductCopy,
    language: ProductLanguage,
    canRevoke: Boolean,
    onRevoke: (ClubInvitation) -> Unit,
) {
    BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
        rows.forEachIndexed { index, invitation ->
            ClubInvitationRow(invitation, canRevoke, copy, language) { onRevoke(invitation) }
            if (index != rows.lastIndex) BookclubDivider()
        }
    }
}
