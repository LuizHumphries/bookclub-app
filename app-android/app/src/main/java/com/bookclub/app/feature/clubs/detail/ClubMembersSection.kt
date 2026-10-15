package com.bookclub.app.feature.clubs.detail

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.runtime.Composable
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubSnapshot
import com.bookclub.app.feature.clubs.members.ClubMembersList
import com.bookclub.app.feature.clubs.models.ClubCapabilities
import com.bookclub.app.feature.clubs.detail.ClubDetailEmptyRow
import com.bookclub.app.app.BookclubActions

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
    ClubMembersList(
        memberships = snapshot.memberships,
        copy = copy,
        language = language,
        isManageable = capabilities.canManageMembers,
        canReport = { membership ->
            membership.id != snapshot.club.viewerMembership?.id &&
                (viewerUserId == null || membership.user?.id != viewerUserId)
        },
        onSelect = { membership ->
            actions.showSheet(ProductSheet.ClubMemberActions(snapshot.club.id, membership.id))
        },
    )
}
