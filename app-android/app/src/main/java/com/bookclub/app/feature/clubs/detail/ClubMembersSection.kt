package com.bookclub.app.feature.clubs.detail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.clubs.models.ClubCapabilities
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.detail.ClubDetailEmptyRow
import com.bookclub.app.feature.clubs.detail.models.membershipRole
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubMembersSection(
    snapshot: ClubSnapshot,
    capabilities: ClubCapabilities,
    copy: ProductCopy,
    language: ProductLanguage,
    viewerUserId: String?,
    actions: BookclubActions,
) {
    if (snapshot.memberships.isEmpty()) {
        ClubDetailEmptyRow(Icons.Outlined.Groups, copy.text("clubNoMembers", language))
        return
    }
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubCard(
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
        pressInteractionSource = pressInteractionSource,
    ) {
        snapshot.memberships.forEachIndexed { index, membership ->
            val name = membership.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
            val hasActions = capabilities.canManageMembers && membership.availableActions.orEmpty().any {
                it in setOf("promote", "demote", "block", "unblock", "remove")
            }
            val canReport = membership.id != snapshot.club.viewerMembership?.id &&
                (viewerUserId == null || membership.user?.id != viewerUserId)
            val isSelectable = hasActions || canReport
            Row(
                modifier = Modifier.fillMaxWidth().then(
                    if (isSelectable) {
                        Modifier.bookclubPress(
                            role = Role.Button,
                            interactionSource = pressInteractionSource,
                            showIndication = false,
                        ) {
                            actions.showSheet(ProductSheet.ClubMemberActions(snapshot.club.id, membership.id))
                        }
                    } else Modifier
                ).heightIn(min = BookclubSpace.s6 + BookclubSpace.stackSm).padding(
                    horizontal = BookclubSpace.cardPaddingLg,
                    vertical = BookclubSpace.stackSm,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            ) {
                BookclubAvatar(name, null, membership.user?.visibleImage, size = BookclubSpace.avatarDefault)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(
                        name,
                        style = BookclubThemeValues.type.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                    if (membership.state != "active") {
                        Text(
                            copy.text("clubMemberBlocked", language),
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    }
                }
                BookclubStatusBadge(
                    membershipRole(copy, language, membership.role),
                    tone = BookclubStatusBadgeTone.Primary,
                )
                if (isSelectable) {
                    Icon(
                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(BookclubIconSize.medium),
                    )
                }
            }
            if (index != snapshot.memberships.lastIndex) BookclubDivider()
        }
    }
}
