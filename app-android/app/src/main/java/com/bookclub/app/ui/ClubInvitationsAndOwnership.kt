package com.bookclub.app.ui

import com.bookclub.app.ui.components.BookclubSkeletonLine
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubInvitation
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubStatusBadge
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubNoticeLeading
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun ClubInvitationsScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val rows = state.product.clubs.invitationRows[clubId]
    val snapshot = state.product.clubs.snapshots[clubId]
    val canRevoke = snapshot?.let(::clubCapabilities)?.canManageInvitations == true
    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadInvitations(clubId)
    }
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
        isRefreshing = clubId in state.product.clubs.invitationLoadingClubIds && rows != null,
        onRefresh = { actions.loadInvitations(clubId) },
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Text(copy.text("clubInvitationsTitle", language), style = BookclubThemeValues.type.headlineLarge)
        val isLoading = clubId in state.product.clubs.invitationLoadingClubIds
        val loadNotice = state.product.clubs.invitationNotices[clubId]
        if (!rows.isNullOrEmpty() && loadNotice != null) {
            BookclubNotice(loadNotice, true)
        }
        when {
            rows == null && isLoading -> ClubInvitationsLoadingState(copy.text("clubInvitationsLoading", language))
            rows == null && loadNotice != null -> BookclubEmptyState(
                copy.text("clubInvitationsInitialFailed", language),
                copy.text("clubInvitationsInitialFailureBody", language),
                Icons.Outlined.Email,
                accent = BookclubThemeValues.accents.lagoon,
                action = copy.text("clubRetry", language),
                onAction = { actions.loadInvitations(clubId) },
            )
            rows == null -> ClubInvitationsLoadingState(copy.text("clubInvitationsLoading", language))
            rows.isEmpty() && loadNotice != null -> BookclubEmptyState(
                copy.text("clubInvitationsRefreshFailedTitle", language),
                loadNotice,
                Icons.Outlined.Email,
                accent = BookclubThemeValues.accents.lagoon,
                action = copy.text("clubRetry", language),
                onAction = { actions.loadInvitations(clubId) },
            )
            rows.isEmpty() -> BookclubEmptyState(
                // intentionally no CTA: invitation creation stays in the Club detail Invite action; this screen only lists and revokes invitations.
                copy.text("clubInvitationsEmptyTitle", language),
                copy.text("clubInvitationsEmptyBody", language),
                Icons.Outlined.Email,
                accent = BookclubThemeValues.accents.lagoon,
            )
            else -> BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                rows.forEachIndexed { index, invitation ->
                    ClubInvitationRow(invitation, canRevoke, copy, language) {
                        actions.showSheet(ProductSheet.InvitationRevoke(clubId, invitation.id))
                    }
                    if (index != rows.lastIndex) BookclubDivider()
                }
            }
        }
    }
}

@Composable
internal fun ClubInvitationsLoadingState(label: String) {
    val type = BookclubThemeValues.type
    BookclubCard(
        modifier = Modifier.clearAndSetSemantics { contentDescription = label },
        contentPadding = BookclubSpace.zero,
        contentSpacing = BookclubSpace.zero,
    ) {
        repeat(3) { index ->
            Column(Modifier.fillMaxWidth().padding(BookclubSpace.cardPadding), verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Box(Modifier.size(width = BookclubSpace.s6 * 2, height = BookclubSpace.badgeHeight).background(BookclubThemeValues.colors.surfaceContainerHigh, RoundedCornerShape(BookclubRadius.pill)))
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    BookclubSkeletonLine(type.bodyMedium)
                    BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 3)
                }
                Box(Modifier.height(BookclubSpace.minimumTouchTarget), contentAlignment = Alignment.CenterStart) {
                    BookclubSkeletonLine(type.labelBold, width = BookclubSpace.s6 * 2)
                }
            }
            if (index < 2) BookclubDivider()
        }
    }
}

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
                size = BookclubButtonSize.Medium,
                fullWidth = false,
            )
        }
    }
}

@Composable
fun OwnershipTransferScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    LaunchedEffect(clubId) { actions.loadClub(clubId, false) }
    if (snapshot == null) {
        BookclubPage(
            flow = BookclubPageFlow.Form,
            backdrop = PageBackdrop.None,
        ) {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(copy.text("clubTransferOwnershipTitle", language), style = BookclubThemeValues.type.headlineLarge)
                Text(copy.text("clubTransferOwnershipSubtitle", language), style = BookclubThemeValues.type.bodyLarge, color = BookclubThemeValues.colors.onSurfaceVariant)
            }
            val error = state.product.clubs.detailErrors[clubId]
            if (error != null && clubId !in state.product.clubs.loadingClubIds) {
                BookclubEmptyState(
                    copy.text("clubLoadFailedTitle", language), error, Icons.Outlined.Groups,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadClub(clubId, true) },
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubSectionTitle(copy.text("clubTransferCandidatesTitle", language))
                    OwnershipTransferLoadingState(copy.text("clubLoading", language))
                }
            }
        }
        return
    }
    val viewer = snapshot.club.viewerMembership
    val candidates = if (viewer?.role == "owner" && viewer.state == "active") snapshot.memberships.filter {
        it.id != viewer.id && it.availableActions?.contains("transfer_ownership") == true
    } else emptyList()
    val selected = state.product.clubs.selectedTransferCandidate
    val preview = state.product.clubs.transferPreviews[clubId]
    val pressInteractionSource = remember { MutableInteractionSource() }
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(copy.text("clubTransferOwnershipTitle", language), style = BookclubThemeValues.type.headlineLarge)
            Text(
                copy.text("clubTransferOwnershipSubtitle", language),
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(copy.text("clubTransferCandidatesTitle", language))
            if (candidates.isEmpty()) {
                BookclubNotice(copy.text("clubTransferNoCandidates", language), false)
            } else {
                BookclubCard(
                    contentPadding = BookclubSpace.zero,
                    contentSpacing = BookclubSpace.zero,
                    pressInteractionSource = pressInteractionSource,
                ) {
                    candidates.forEachIndexed { index, membership ->
                        OwnershipCandidateRow(
                            membership,
                            membership.id == selected,
                            selected == membership.id && preview == null && !state.product.clubs.mutationFailed,
                            copy,
                            language,
                            pressInteractionSource,
                        ) { actions.previewOwnershipTransfer(clubId, membership.id) }
                        if (index != candidates.lastIndex) BookclubDivider()
                    }
                }
            }
        }
        when {
            state.product.clubs.mutationMessage != null && state.product.clubs.mutationFailed -> {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubNotice(state.product.clubs.mutationMessage, true)
                    if (selected != null) {
                        BookclubButton(
                            copy.text("clubTransferRetry", language),
                            onClick = {
                                if (preview?.eligible == true) actions.transferOwnership(clubId, selected)
                                else actions.previewOwnershipTransfer(clubId, selected)
                            },
                            variant = if (preview?.eligible == true) {
                                BookclubButtonVariant.Solid
                            } else {
                                BookclubButtonVariant.Text
                            },
                            size = if (preview?.eligible == true) {
                                BookclubButtonSize.Medium
                            } else {
                                BookclubButtonSize.Small
                            },
                            fullWidth = preview?.eligible == true,
                        )
                    }
                }
            }
            selected == null -> BookclubNotice(copy.text("clubTransferSelectHint", language), false)
            preview == null -> BookclubNotice(
                copy.text("clubTransferPreviewing", language),
                leading = BookclubNoticeLeading.Progress,
            )
            !preview.eligible -> {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    BookclubNotice(
                        copy.text(
                            when (preview.rejectionReason) {
                                "MEMBERSHIP_NOT_FOUND" -> "clubTransferMembershipNotFound"
                                "MEMBERSHIP_NOT_ACTIVE" -> "clubTransferMembershipNotActive"
                                "MEMBERSHIP_ROLE_CONFLICT" -> "clubTransferMembershipRoleConflict"
                                "USER_CLUB_LIMIT_REACHED" -> "clubTransferRejection"
                                else -> "clubTransferUnknownReason"
                            },
                            language,
                        ),
                        true,
                    )
                    if (preview.rejectionReason == "USER_CLUB_LIMIT_REACHED") {
                        preview.policy?.let { OwnershipPolicyLine(it, copy, language) }
                    }
                    BookclubButton(
                        copy.text("clubTransferRefresh", language),
                        onClick = { actions.previewOwnershipTransfer(clubId, selected) },
                        variant = BookclubButtonVariant.Text,
                        size = BookclubButtonSize.Medium,
                    )
                }
            }
            else -> {
                BookclubNotice(copy.text("clubTransferEligible", language), false)
                preview.policy?.let { OwnershipPolicyLine(it, copy, language) }
                BookclubButton(
                    copy.text("clubTransferConfirm", language),
                    onClick = { actions.showSheet(ProductSheet.TransferConfirmation(clubId, selected)) },
                )
            }
        }
    }
}

@Composable
internal fun OwnershipCandidateRow(
    membership: ClubMembership,
    selected: Boolean,
    previewing: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    pressInteractionSource: MutableInteractionSource,
    onSelect: () -> Unit,
) {
    val name = membership.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    Row(
        modifier = Modifier.fillMaxWidth().bookclubPress(
            role = Role.Button,
            interactionSource = pressInteractionSource,
            showIndication = false,
            onClick = onSelect,
        )
            .padding(horizontal = BookclubSpace.cardPadding, vertical = BookclubSpace.stackSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        BookclubAvatar(name, null, membership.user?.visibleImage, size = BookclubSpace.avatarDefault)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(name, style = BookclubThemeValues.type.bodyLarge)
            Text(
                "${transferRole(copy, language, membership.role)} · ${transferState(copy, language, membership.state)}",
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        if (previewing) CircularProgressIndicator(Modifier.size(BookclubIconSize.extraLarge), color = BookclubThemeValues.colors.primary)
        else Icon(
            if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (selected) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
internal fun OwnershipPolicyLine(
    policy: com.bookclub.app.core.product.OwnershipTransferPolicy,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    Text(
        copy.text(
            "clubTransferPolicy",
            language,
            parameters = mapOf(
                "current" to policy.openOwnedClubs.toString(),
                "after" to policy.openOwnedClubsAfterTransfer.toString(),
                "max" to policy.maxOpenOwnedClubs.toString(),
            ),
        ),
        style = BookclubThemeValues.type.bodyMedium,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
}

internal fun invitationStatusLabel(status: String, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (status) {
        "open" -> "clubInvitationStatusOpen"
        "accepted" -> "clubInvitationStatusAccepted"
        "revoked" -> "clubInvitationStatusRevoked"
        "capacity_rejected" -> "clubInvitationStatusCapacityRejected"
        "creator_blocked" -> "clubInvitationStatusCreatorBlocked"
        "expired" -> "clubInvitationStatusExpired"
        else -> "clubInvitationStatusUnavailable"
    },
    language,
)

internal fun invitationStatusTone(status: String): BookclubStatusBadgeTone = when (status) {
    "open" -> BookclubStatusBadgeTone.Primary
    "revoked", "capacity_rejected", "creator_blocked", "expired" -> BookclubStatusBadgeTone.Error
    else -> BookclubStatusBadgeTone.Neutral
}

internal fun invitationStatusExplanation(status: String): String? = when (status) {
    "accepted" -> "clubInvitationStatusAcceptedExplanation"
    "revoked" -> "clubInvitationStatusRevokedExplanation"
    "capacity_rejected" -> "clubInvitationStatusCapacityRejectedExplanation"
    "creator_blocked" -> "clubInvitationStatusCreatorBlockedExplanation"
    "expired" -> "clubInvitationStatusExpiredExplanation"
    else -> null
}

internal fun localizedDate(value: String, language: ProductLanguage, copy: ProductCopy): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull()
        ?: return copy.text("clubInvitationDateUnavailable", language)
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        .format(instant.atZone(ZoneId.systemDefault()))
}

internal fun transferRole(copy: ProductCopy, language: ProductLanguage, role: String): String = copy.text(
    "clubTransferRole",
    language,
    variant = when (role) { "owner" -> 1; "admin" -> 2; "member" -> 3; else -> 4 },
)

internal fun transferState(copy: ProductCopy, language: ProductLanguage, state: String): String = copy.text(
    "clubTransferState",
    language,
    variant = when (state) { "active" -> 1; "blocked" -> 2; else -> 3 },
)

internal fun memberCount(copy: ProductCopy, language: ProductLanguage, count: Int): String = copy.text(
    "clubMemberCount",
    language,
    variant = if (count == 1) 1 else 2,
    parameters = mapOf("count" to count.toString()),
)

internal fun formatClubRating(value: Double): String = if (value % 1.0 == 0.0) {
    value.toInt().toString()
} else String.format("%.1f", value)
