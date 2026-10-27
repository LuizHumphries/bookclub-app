package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import com.bookclub.app.core.copy.*
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models.*
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state.*
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.components.*
import com.bookclub.app.feature.clubs.services.contract.OwnershipTransferRejectionReason
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubOwnershipTransferView(coordinator: ClubOwnershipTransferCoordinator, copy: BookclubCopy) {
    val dismiss = LocalDismiss.current
    val scope = com.bookclub.app.ui.LocalBookclubTaskScope.current
    var isShowingConfirmation by remember { mutableStateOf(false) }
    LaunchedEffect(coordinator.state) {
        when (coordinator.state) {
            is OwnershipTransferState.CommitFailed, OwnershipTransferState.RefreshingAfterCommit -> isShowingConfirmation = false
            OwnershipTransferState.Succeeded, OwnershipTransferState.Dismissed -> { isShowingConfirmation = false; dismiss() }
            else -> Unit
        }
    }
    DisposableEffect(coordinator) { onDispose { if (coordinator.state !in setOf(OwnershipTransferState.Succeeded, OwnershipTransferState.Dismissed)) coordinator.dismiss() } }
    val sheetDismissAllowed = com.bookclub.app.ui.LocalBookclubSheetDismissAllowed.current
    SideEffect { sheetDismissAllowed?.value = coordinator.canDismiss }
    DisposableEffect(sheetDismissAllowed) { onDispose { sheetDismissAllowed?.value = true } }
    BackHandler(enabled = !coordinator.canDismiss) {}
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Text(copy.text("clubTransferOwnershipTitle"), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
            Text(copy.text("clubTransferOwnershipSubtitle"), style = BookclubThemeValues.type.bodyLarge, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubSectionTitle(copy.text("clubTransferCandidatesTitle"))
            if (coordinator.candidates.isEmpty()) BookclubNotice(copy.text("clubTransferNoCandidates"), false)
            else BookclubCard(contentPadding = BookclubSpace.zero, contentSpacing = BookclubSpace.zero) {
                coordinator.candidates.forEachIndexed { index, candidate ->
                    val eligibility = when (val state = coordinator.state) {
                        is OwnershipTransferState.Eligible -> true.takeIf { state.candidate.id == candidate.id }
                        is OwnershipTransferState.Ineligible -> false.takeIf { state.candidate.id == candidate.id }
                        else -> null
                    }
                    OwnershipTransferCandidateRow(candidate, copy, coordinator.selectedCandidate?.id == candidate.id, eligibility,
                        (coordinator.state as? OwnershipTransferState.Previewing)?.candidate?.id == candidate.id, coordinator.canSelectCandidates) {
                        scope.launch { coordinator.select(candidate.id) }
                    }
                    if (index != coordinator.candidates.lastIndex) BookclubDivider()
                }
            }
        }
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            when (val state = coordinator.state) {
                OwnershipTransferState.Selecting, is OwnershipTransferState.Confirming -> BookclubNotice(copy.text("clubTransferSelectHint"), false)
                is OwnershipTransferState.Previewing -> BookclubNotice(copy.text("clubTransferPreviewing"), tone = BookclubNoticeTone.Info, leading = BookclubNoticeLeading.Progress)
                is OwnershipTransferState.Ineligible -> {
                    BookclubNotice(copy.clubTransferRejection(state.reason), true)
                    if (state.reason == OwnershipTransferRejectionReason.UserClubLimitReached) OwnershipPolicyLine(state.policy, copy)
                    BookclubButton(copy.text("clubTransferRefresh"), { scope.launch { coordinator.refresh() } }, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
                }
                is OwnershipTransferState.Eligible -> {
                    BookclubNotice(copy.text("clubTransferEligible"), false)
                    OwnershipPolicyLine(state.policy, copy)
                    BookclubButton(copy.text("clubTransferConfirm"), { if (coordinator.requestConfirmation()) isShowingConfirmation = true }, size = BookclubButtonSize.Large)
                }
                is OwnershipTransferState.Committing -> BookclubNotice(copy.text("clubTransferCommitProgress"), tone = BookclubNoticeTone.Info, leading = BookclubNoticeLeading.Progress)
                OwnershipTransferState.RefreshingAfterCommit -> BookclubNotice(copy.text("clubTransferRefreshing"), tone = BookclubNoticeTone.Info, leading = BookclubNoticeLeading.Progress)
                OwnershipTransferState.Succeeded -> BookclubNotice(copy.text("clubTransferSuccess"), false)
                OwnershipTransferState.Dismissed -> Unit
                is OwnershipTransferState.CommitFailed -> {
                    BookclubNotice(copy.clubTransferFailure(state.failure), true)
                    val retry = state.retryTarget == OwnershipTransferRetryTarget.Mutation || state.retryTarget == OwnershipTransferRetryTarget.FreshPreview
                    BookclubButton(copy.text(if (retry) "clubTransferRetry" else "clubTransferRefresh"), { scope.launch {
                        if (state.retryTarget == OwnershipTransferRetryTarget.None || (state.retryTarget == OwnershipTransferRetryTarget.FullRefresh && state.mutationID == null)) coordinator.refresh() else coordinator.retry()
                    } }, variant = if (state.retryTarget == OwnershipTransferRetryTarget.Mutation) BookclubButtonVariant.Solid else BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
                }
            }
        }
        BookclubButton(copy.text("clubTransferCancel"), { coordinator.dismiss() }, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = coordinator.canDismiss)
    }
    if (isShowingConfirmation) (coordinator.state as? OwnershipTransferState.Confirming)?.let { state ->
        ModalBottomSheet(onDismissRequest = { if (coordinator.cancelConfirmation()) isShowingConfirmation = false }) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            ClubOwnershipTransferConfirmationSheet(coordinator.club.visibleName(copy.text("clubRestrictedFallback")), state.candidate, state.policy, copy, coordinator.pendingMutationID != null,
                confirm = { scope.launch { coordinator.confirm() } }, cancel = { coordinator.cancelConfirmation(); isShowingConfirmation = false })
        }
    }
}
