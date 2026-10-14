package com.bookclub.app.feature.clubs.members

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.outlined.ArrowCircleUp
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.SafetyReportTarget
import com.bookclub.app.feature.clubs.overview.ClubDialogAction
import com.bookclub.app.feature.clubs.overview.ClubMutationNotice
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.clubCapabilities
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.displayName
import com.bookclub.app.ui.theme.BookclubIconSize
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
                            action = action,
                            language = language,
                            copy = copy,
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

@Composable
private fun ClubMemberActionRow(
    action: String,
    language: ProductLanguage,
    copy: ProductCopy,
    enabled: Boolean,
    pressInteractionSource: MutableInteractionSource,
    onClick: () -> Unit,
) {
    val titleKey = when (action) {
        "promote" -> "clubPromoteMember"
        "demote" -> "clubDemoteMember"
        "unblock" -> "clubUnblockMember"
        "block" -> "clubBlockMember"
        else -> "clubRemoveMember"
    }
    val icon = when (action) {
        "promote" -> Icons.Outlined.ArrowCircleUp
        "demote" -> Icons.Outlined.ArrowCircleDown
        "unblock" -> Icons.Outlined.LockOpen
        "block" -> Icons.Outlined.Block
        else -> Icons.Outlined.PersonRemove
    }
    val tint = when (action) {
        "promote", "unblock" -> BookclubThemeValues.colors.primary
        "block" -> BookclubThemeValues.colors.error
        "remove" -> BookclubThemeValues.colors.onErrorContainer
        else -> BookclubThemeValues.colors.onSurfaceVariant
    }
    Row(
        modifier = Modifier.fillMaxWidth()
            .bookclubPress(
                enabled = enabled,
                role = Role.Button,
                interactionSource = pressInteractionSource,
                showIndication = false,
                onClick = onClick,
            )
            .heightIn(min = BookclubSpace.controlHeight)
            .background(
                if (action == "remove") BookclubThemeValues.colors.errorContainer
                else androidx.compose.ui.graphics.Color.Transparent,
            )
            .padding(horizontal = BookclubSpace.cardPaddingLg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        Box(Modifier.size(BookclubSpace.minimumTouchTarget), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint)
        }
        Text(
            copy.text(titleKey, language),
            modifier = Modifier.weight(1f),
            style = BookclubThemeValues.type.bodyMedium,
            color = when (action) {
                "block" -> BookclubThemeValues.colors.error
                "remove" -> BookclubThemeValues.colors.onErrorContainer
                else -> BookclubThemeValues.colors.onSurface
            }
        )
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.small),
            tint = BookclubThemeValues.colors.outline,
        )
    }
}

@Composable
internal fun ClubMemberConfirmDialog(
    sheet: ProductSheet.ClubMemberConfirm,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val blocking = sheet.action == "block"
    val membership = state.product.clubs.snapshots[sheet.clubId]
        ?.memberships?.firstOrNull { it.id == sheet.membershipId }
    val memberName = membership?.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    val isMutating = state.product.clubs.isMutating
    AlertDialog(
        onDismissRequest = { if (!isMutating) actions.dismissSheet() },
        title = {
            Text(copy.text(if (blocking) "clubBlockMemberTitle" else "clubRemoveMemberTitle", language))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(memberName, style = BookclubThemeValues.type.bodyLarge)
                Text(
                    copy.text(if (blocking) "clubBlockMemberBody" else "clubRemoveMemberBody", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                ClubMutationNotice(state, copy)
            }
        },
        confirmButton = {
            ClubDialogAction(
                label = copy.text(if (blocking) "clubBlockMember" else "clubRemoveMember", language),
                onClick = {
                    if (blocking) actions.changeMembership(sheet.clubId, sheet.membershipId, MembershipMutation.Block)
                    else actions.removeMembership(sheet.clubId, sheet.membershipId)
                },
                isLoading = isMutating,
                destructive = true,
            )
        },
        dismissButton = {
            ClubDialogAction(
                copy.text("cancelAction", language),
                actions.dismissSheet,
                enabled = !isMutating,
            )
        },
    )
}
