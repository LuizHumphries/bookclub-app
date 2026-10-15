package com.bookclub.app.feature.clubs.invitations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubInvitation
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.feature.clubs.invitations.models.invitationStatusLabel
import com.bookclub.app.feature.clubs.invitations.models.localizedDate
import com.bookclub.app.feature.clubs.invitations.models.invitationStatusTone
import com.bookclub.app.feature.clubs.invitations.models.invitationStatusExplanation

@Composable
internal fun ClubInvitationRow(
    invitation: ClubInvitation,
    canRevoke: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onRevoke: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(BookclubSpace.cardPadding),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        BookclubStatusBadge(
            invitationStatusLabel(invitation.status, copy, language),
            tone = invitationStatusTone(invitation.status),
        )
        Text(
            copy.text(
                "clubInvitationCreated",
                language,
                parameters = mapOf("date" to localizedDate(invitation.createdAt, language, copy)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
        )
        if (invitation.status in setOf("open", "expired")) {
            Text(
                copy.text(
                    "clubInvitationExpires",
                    language,
                    parameters = mapOf("date" to localizedDate(invitation.expiresAt, language, copy)),
                ),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        invitationStatusExplanation(invitation.status)?.let { key ->
            Text(copy.text(key, language), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        if (canRevoke && invitation.isOpen) {
            BookclubButton(
                copy.text("clubInvitationRevokeAction", language),
                onClick = onRevoke,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Small,
                fullWidth = false,
                modifier = Modifier.heightIn(min = BookclubSpace.avatarDefault),
            )
        }
    }
}
