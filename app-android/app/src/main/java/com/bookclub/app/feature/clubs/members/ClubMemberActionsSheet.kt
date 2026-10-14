package com.bookclub.app.feature.clubs.members

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.ArrowCircleUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.safety.SafetyReportTarget
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.overview.ClubMutationNotice
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubMemberActionsSheet(
    sheet: ProductSheet.ClubMemberActions,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val membership = snapshot.memberships.firstOrNull { it.id == sheet.membershipId } ?: return
    val name = membership.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    val isClubWritable = clubCapabilities(snapshot).canManageMembers
    val viewerUserId = (state.session as? com.bookclub.app.app.SessionState.Authenticated)?.user?.id
    val canReport = membership.id != snapshot.club.viewerMembership?.id &&
        (viewerUserId == null || membership.user?.id != viewerUserId)
    val memberActions = listOf("promote", "demote", "unblock", "block", "remove").filter {
        isClubWritable && it in membership.availableActions.orEmpty()
    }
    val pressInteractionSource = remember { MutableInteractionSource() }
    ClubSheetColumn(showOverscroll = false) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(copy.text("clubMemberActions", language), style = BookclubThemeValues.type.headlineMedium)
            Text(
                name,
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            if (membership.user?.isRestricted == true) {
                BookclubNotice(copy.text("clubMemberRestrictedNotice", language), false)
            }
            if (!isClubWritable) {
                BookclubNotice(copy.text("clubClosedNotice", language), false)
            }
            ClubMutationNotice(state, copy)
            if (memberActions.isNotEmpty()) {
                BookclubCard(
                    contentPadding = BookclubSpace.zero,
                    contentSpacing = BookclubSpace.zero,
                    pressInteractionSource = pressInteractionSource,
                ) {
                    memberActions.forEachIndexed { index, action ->
                        ClubMemberActionRow(
                            title = copy.text(
                                when (action) {
                                    "promote" -> "clubPromoteMember"
                                    "demote" -> "clubDemoteMember"
                                    "unblock" -> "clubUnblockMember"
                                    "block" -> "clubBlockMember"
                                    else -> "clubRemoveMember"
                                },
                                language,
                            ),
                            icon = when (action) {
                                "promote" -> Icons.Outlined.ArrowCircleUp
                                "demote" -> Icons.Outlined.ArrowCircleDown
                                "unblock" -> Icons.Outlined.LockOpen
                                "block" -> Icons.Outlined.Block
                                else -> Icons.Outlined.PersonRemove
                            },
                            tint = when (action) {
                                "promote", "unblock" -> BookclubThemeValues.colors.primary
                                "block" -> BookclubThemeValues.colors.error
                                "remove" -> BookclubThemeValues.colors.onErrorContainer
                                else -> BookclubThemeValues.colors.onSurfaceVariant
                            },
                            titleColor = when (action) {
                                "block" -> BookclubThemeValues.colors.error
                                "remove" -> BookclubThemeValues.colors.onErrorContainer
                                else -> BookclubThemeValues.colors.onSurface
                            },
                            fill = if (action == "remove") BookclubThemeValues.colors.errorContainer
                            else androidx.compose.ui.graphics.Color.Transparent,
                            enabled = !state.product.clubs.isMutating,
                            pressInteractionSource = pressInteractionSource,
                        ) {
                            if (action == "block" || action == "remove") {
                                actions.showSheet(ProductSheet.ClubMemberConfirm(sheet.clubId, sheet.membershipId, action))
                            } else {
                                val mutation = when (action) {
                                    "promote" -> MembershipMutation.Promote
                                    "demote" -> MembershipMutation.Demote
                                    else -> MembershipMutation.Unblock
                                }
                                actions.changeMembership(sheet.clubId, sheet.membershipId, mutation)
                            }
                        }
                        if (index != memberActions.lastIndex) BookclubDivider()
                    }
                }
            }
            if (canReport) {
                BookclubButton(
                    copy.text("safetyReportProfileAction", language),
                    onClick = {
                        actions.reportSafetyConcern(
                            SafetyReportTarget.MemberProfile(sheet.clubId, sheet.membershipId)
                        )
                    },
                    variant = BookclubButtonVariant.Text,
                    size = BookclubButtonSize.Medium,
                )
            }
            BookclubButton(
                copy.text("cancelAction", language),
                onClick = actions.dismissSheet,
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
            )
        }
    }
}
