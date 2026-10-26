package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state

import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models.*
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.contract.*

import androidx.compose.runtime.*
import java.util.UUID

class ClubOwnershipTransferCoordinator(
    snapshot: ClubSnapshot,
    preview: suspend (String, String) -> OwnershipTransferPreview,
    commit: suspend (String, String, String) -> OwnershipTransferResult = { _, _, _ -> throw OwnershipTransferCoordinatorError.MissingCommitOperation },
    fullRefresh: suspend () -> ClubSnapshot = { throw OwnershipTransferCoordinatorError.MissingFullRefreshOperation },
    internal val atomicInstall: (ClubSnapshot) -> Unit = {}, internal val acceptedCommit: () -> Unit = {},
    internal val dismissFlow: () -> Unit = {}, internal val announce: () -> Unit = {},
    idProvider: () -> String = { UUID.randomUUID().toString() },
) {
    internal val previewOperation = preview
    internal val commitOperation = commit
    internal val fullRefreshOperation = fullRefresh
    internal val mutationIDProvider = idProvider
    internal enum class RecoveryOutcome { FreshPreview, ClearSelection, DismissIfNoLongerOwner, Terminal }
    internal var generation = 0L
    internal var serverBackedCandidates = OwnershipTransferCandidateResolver.resolve(snapshot.club, snapshot.memberships)
    internal var selectedCandidateID by mutableStateOf<String?>(null)
    internal var returnedCommitInstalled = false
    internal var postCommitFailure: OwnershipTransferFailure? = null
    internal var pendingRecoveryOutcome: RecoveryOutcome? = null
    internal var idempotencyKeyReuseLocked by mutableStateOf(false)
    var snapshot by mutableStateOf(snapshot); internal set
    var club by mutableStateOf(snapshot.club); internal set
    var memberships by mutableStateOf(snapshot.memberships); internal set
    var candidates by mutableStateOf(serverBackedCandidates); internal set
    var state by mutableStateOf<OwnershipTransferState>(OwnershipTransferState.Selecting); internal set
    var isRefreshing by mutableStateOf(false); internal set
    var pendingMutationID by mutableStateOf<String?>(null); internal set
    var failure by mutableStateOf<OwnershipTransferFailure?>(null); internal set
    var retryTarget by mutableStateOf(OwnershipTransferRetryTarget.None); internal set
    val phase get() = state
    val currentSnapshot get() = snapshot
    val mutationID get() = pendingMutationID
    val pendingClientMutationID get() = pendingMutationID
    val selectedCandidate get() = candidates.firstOrNull { it.id == selectedCandidateID }
    val selectedMembershipID get() = selectedCandidateID
    val canSelectCandidates get() = !isRefreshing && !isCommitInFlight && !hasAmbiguousMutationFailure && !idempotencyKeyReuseLocked
    val isSelectionDisabled get() = !canSelectCandidates
    val canDismiss get() = !isRefreshing && !isCommitInFlight && !hasAmbiguousMutationFailure
    val canEnter get() = candidates.isNotEmpty() && !isRefreshing
    val canConfirm get() = state is OwnershipTransferState.Eligible
    val isCommitInFlight get() = state is OwnershipTransferState.Committing
    val hasAmbiguousMutationFailure get() = (state as? OwnershipTransferState.CommitFailed)?.let {
        it.failure == OwnershipTransferFailure.Connectivity && it.retryTarget == OwnershipTransferRetryTarget.Mutation
    } == true
}
typealias OwnershipTransferCoordinator = ClubOwnershipTransferCoordinator
