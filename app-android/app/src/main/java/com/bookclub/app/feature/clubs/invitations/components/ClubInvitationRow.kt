package com.bookclub.app.feature.clubs.invitations.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.invitations.models.*
import com.bookclub.app.feature.clubs.invitations.state.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun ClubInvitationRow(invitation: APIClubInvitation, copy: BookclubCopy, canRevoke: Boolean,
    isRevoking: Boolean, onRevoke: () -> Unit) {
    val status = com.bookclub.app.feature.clubs.services.contract.InvitationStatus(invitation.status)
    val presentation = ClubInvitationStatusPresentation.make(status, copy)
    Column(Modifier.fillMaxWidth().padding(BookclubSpace.cardPadding), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubStatusBadge(presentation.label, tone = presentation.tone.bookclubTone)
            Spacer(Modifier.weight(1f))
            if (isRevoking) Box(Modifier.size(BookclubSpace.tapTarget).semantics { contentDescription = copy.text("clubInvitationRevokeAction") }, contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(BookclubIconSize.medium), color = BookclubThemeValues.colors.primary)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("clubInvitationCreated", parameters = mapOf("date" to invitation.localizedCreatedDate(copy))), style = BookclubThemeValues.type.bodyMedium)
            if (invitation.status in setOf("open", "expired")) Text(copy.text("clubInvitationExpires", parameters = mapOf("date" to invitation.localizedExpiryDate(copy))),
                style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        presentation.explanation?.let { Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant) }
        if (canRevoke && invitation.status == "open") BookclubButton(copy.text("clubInvitationRevokeAction"), onRevoke,
            modifier = Modifier.heightIn(min = BookclubSpace.tapTarget), variant = BookclubButtonVariant.Text,
            size = BookclubButtonSize.Small, fullWidth = false, enabled = !isRevoking)
    }
}
