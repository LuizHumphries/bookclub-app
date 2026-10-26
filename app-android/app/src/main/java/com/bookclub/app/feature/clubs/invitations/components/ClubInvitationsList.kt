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
internal fun ClubInvitationsList(rows: List<APIClubInvitation>, copy: BookclubCopy, showsRefreshFailure: Boolean,
    canRevoke: Boolean, isRevoking: (String) -> Boolean, onRevoke: (APIClubInvitation) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        if (showsRefreshFailure) BookclubNotice(copy.text("clubInvitationsRefreshFailed"), true)
        BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
            rows.forEachIndexed { index, invitation ->
                ClubInvitationRow(invitation, copy, canRevoke, isRevoking(invitation.id)) { onRevoke(invitation) }
                if (index != rows.lastIndex) BookclubDivider()
            }
        }
    }
}
