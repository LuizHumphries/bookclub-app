package com.bookclub.app.feature.clubs.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.bookclub.app.feature.clubs.state.ClubMembersHost

internal class ClubMembersController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: ClubMembersHost,
) : SessionHelpers by helpers, ClubMembersHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope

    fun changeMembership(clubId: String, membershipId: String, action: MembershipMutation) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = membershipMutationIntent(clubId, membershipId, action.name)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.changeMembership(clubId, membershipId, action, mutationId) }
                .onSuccess { membership ->
                    mutationIntents.complete(intent)
                    publishMembershipChange(clubId, membership.id, membership)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast(
                        when (action) {
                            MembershipMutation.Promote -> "clubMemberPromotedToast"
                            MembershipMutation.Demote -> "clubMemberDemotedToast"
                            MembershipMutation.Block -> "clubMemberBlockedToast"
                            MembershipMutation.Unblock -> "clubMemberUnblockedToast"
                        }
                    )
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubMemberActionFailed")
                }
        }
    }

    fun removeMembership(clubId: String, membershipId: String) {
        if (mutableState.value.product.clubs.isMutating) return
        val intent = membershipMutationIntent(clubId, membershipId, "remove")
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.removeMembership(clubId, membershipId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    publishMembershipChange(clubId, membershipId, updated = null)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                clubs = current.product.clubs.copy(isMutating = false),
                                sheet = null,
                                sheetBackStack = emptyList(),
                                toast = copy.text("clubMemberRemovedToast", current.language),
                            )
                        )
                    }
                }
                .onFailure {
                    mutationIntents.fail(intent, it)
                    setClubFailure(it, "clubMemberActionFailed")
                }
        }
    }

    fun previewOwnershipTransfer(clubId: String, candidateId: String) {
        updateClubsState {
            it.copy(
                selectedTransferCandidate = candidateId,
                transferPreviews = it.transferPreviews - clubId,
                mutationMessage = null,
                mutationErrorCode = null,
            )
        }
        viewModelScope.launch {
            sessionRunCatching { productRepository.previewOwnershipTransfer(clubId, candidateId) }
                .onSuccess { preview ->
                    updateClubsState { current ->
                        if (current.selectedTransferCandidate != candidateId) current
                        else current.copy(transferPreviews = current.transferPreviews + (clubId to preview))
                    }
                }
                .onFailure { error ->
                    if (mutableState.value.product.clubs.selectedTransferCandidate == candidateId) {
                        setClubFailure(error, "clubTransferFailure")
                    }
                }
        }
    }

    fun transferOwnership(
        clubId: String,
        candidateId: String,
    ) {
        val preview = mutableState.value.product.clubs.transferPreviews[clubId]
        if (preview?.eligible != true || preview.candidateMembershipId != candidateId ||
            mutableState.value.product.clubs.selectedTransferCandidate != candidateId
        ) return
        if (mutableState.value.product.clubs.isMutating) return
        val intent = clubTransferIntent(clubId, candidateId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setClubMutation(active = true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.transferOwnership(clubId, candidateId, mutationId) }
                .onSuccess { result ->
                    mutationIntents.complete(intent)
                    installClubProjection(result.club)
                    replaceMembership(clubId, result.newOwnerMembership)
                    replaceMembership(clubId, result.previousOwnerMembership)
                    setClubMutation(active = false)
                    closeAllSheets()
                    showToast("clubTransferSuccess")
                    refreshClubAfterAcceptedMutation(clubId)
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    setClubFailure(error, "clubTransferFailure")
                    dismissTransferConfirmationAfterFailure(clubId, candidateId)
                }
        }
    }

    private fun dismissTransferConfirmationAfterFailure(clubId: String, candidateId: String) {
        mutableState.update { current ->
            val sheet = current.product.sheet
            if (sheet !is ProductSheet.TransferConfirmation ||
                sheet.clubId != clubId || sheet.candidateMembershipId != candidateId
            ) {
                return@update current
            }
            val previous = current.product.sheetBackStack.lastOrNull()
            current.copy(
                product = current.product.copy(
                    sheet = previous,
                    sheetBackStack = if (previous == null) emptyList()
                    else current.product.sheetBackStack.dropLast(1),
                )
            )
        }
    }
}
