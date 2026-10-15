package com.bookclub.app.feature.clubs.ownership

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubBackHeader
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
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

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
                        OwnershipTransferCandidateRow(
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
