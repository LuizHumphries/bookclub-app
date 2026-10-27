package com.bookclub.app.feature.clubs.members.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.services.contract.MembershipAction
import androidx.compose.ui.platform.LocalDensity
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.detail.components.ClubAvatarSlot
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubChevron
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One roster row: avatar, name, blocked state and role badge; selectable when it has actions or can be reported. */
@Composable
internal fun ClubMemberRow(
    membership: APIClubMembership,
    copy: BookclubCopy,
    isManageable: Boolean,
    canReport: Boolean,
    onSelect: () -> Unit,
) {
    val name = membership.user?.let { if (it.isRestricted) copy.text("clubMemberRestrictedFallback") else it.name } ?: copy.text("clubMemberFallback")
    val accessible = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    val role = copy.text("clubMemberRole", variant = when (membership.role) { "owner" -> 1; "admin" -> 2; else -> 3 })
    val hasActions = isManageable && membership.availableActions.orEmpty().any {
        it in setOf(MembershipAction.Promote, MembershipAction.Demote, MembershipAction.Block, MembershipAction.Unblock, MembershipAction.Remove)
    }
    val isSelectable = hasActions || canReport
    Row(
        modifier = Modifier.fillMaxWidth().then(
            if (isSelectable) {
                Modifier.bookclubPress(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    showIndication = false,
                    onClick = onSelect,
                )
            } else Modifier
        ).heightIn(min = BookclubSpace.s6 + BookclubSpace.stackSm).padding(
            horizontal = BookclubSpace.cardPaddingLg,
            vertical = BookclubSpace.stackSm,
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        ClubAvatarSlot(null, name, membership.user?.avatarID.orEmpty(), membership.user?.avatarPreset.takeUnless { membership.user?.isRestricted == true }, null, false)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(
                name,
                style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
            )
            if (membership.state != "active") {
                Text(
                    copy.text("clubMemberBlocked"),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            if (accessible) BookclubStatusBadge(role, tone = BookclubStatusBadgeTone.Primary)
        }
        if (!accessible) BookclubStatusBadge(role, tone = BookclubStatusBadgeTone.Primary)
        if (isSelectable) {
            BookclubChevron(size = BookclubIconSize.extraSmall, tint = BookclubThemeValues.colors.outline)
        }
    }
}
