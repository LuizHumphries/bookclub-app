package com.bookclub.app.feature.clubs.lifecycle

import com.bookclub.app.feature.clubs.models.ClubMembershipPolicy
import com.bookclub.app.feature.clubs.detail.ClubDetailViewState
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.state.ClubOwnershipTransferCoordinator
import com.bookclub.app.feature.clubs.detail.models.ClubSnapshot
import com.bookclub.app.feature.clubs.lifecycle.leave.*
import com.bookclub.app.feature.clubs.lifecycle.leave.models.*
import com.bookclub.app.feature.clubs.lifecycle.leave.state.ClubLeaveCoordinator
import com.bookclub.app.feature.clubs.lifecycle.models.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.library.store.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

internal val ClubDetailViewState.canStartLeave: Boolean
    get() {
        val currentClub = club ?: return false
        val viewerMembership = memberships.firstOrNull { it.id == currentClub.viewerMembership?.id }
            ?: currentClub.viewerMembership
        return surfaceCapabilities.canLeaveClub && viewerMembership?.role != "owner"
    }

internal fun ClubDetailViewState.beginLeaveConfirmation() {
    val currentClub = club ?: return
    if (!canStartLeave || leaveCoordinator != null || lifecycle.phase == ClubLifecyclePhase.Refreshing) return

    if (!isCurrentSession()) return

    val coordinator = ClubLeaveCoordinator(
        club = currentClub,
        memberships = memberships,
        leave = { id, mutationID ->
            ensureCurrentSession()
            service.leaveClub(id, mutationID)
            ensureCurrentSession()
        },
        clubList = {
            ensureCurrentSession()
            service.listClubs().also { ensureCurrentSession() }
        },
        fullRefresh = {
            ensureCurrentSession()
            coroutineScope {
                val epoch = service.clubBookLoadEpoch(clubID)
                val generation = service.beginClubBookCollectionLoad(clubID)
                val clubRequest = async { service.club(clubID) }
                val membershipsRequest = async { service.memberships(clubID) }
                val booksRequest = async { service.clubBooksResult(clubID, generation) }
                val readingsRequest = async { service.readings(clubID) }
                val membershipResult = membershipsRequest.await()
                val booksResult = booksRequest.await()
                val snapshot = ClubSnapshot(
                    club = clubRequest.await(),
                    memberships = membershipResult.memberships,
                    membershipPolicy = membershipResult.policy,
                    clubBookPolicy = booksResult.policy,
                    clubBookLoadEpoch = epoch,
                    clubBookLoadGeneration = generation,
                    books = booksResult.clubBooks,
                    readings = readingsRequest.await(),
                )
                ensureCurrentSession()
                snapshot
            }
        },
        installSnapshot = { snapshot ->
            ensureCurrentSession()
            val reconciled = service.store(snapshot)
            projection.apply(reconciled)
            store.updateClubProjection(reconciled.club)
            lifecycle.adopt(reconciled.club)
        },
        forgetSnapshot = { if (isCurrentSession()) service.forgetSnapshot(clubID) },
        removeClub = { if (isCurrentSession()) store.removeClub(clubID) },
        clearClubPresentation = { if (isCurrentSession()) onDeparted() },
        dismissDetail = { if (isCurrentSession()) dismiss() },
        reloadClubs = {
            ensureCurrentSession()
            store.reloadClubs().also { ensureCurrentSession() }
        },
        routeOwnershipTransfer = {},
        announce = { event ->
            if (isCurrentSession()) when (event) {
                ClubLeaveEvent.Accepted -> toasts.show(copy.text("clubLeaveSuccess"))
                ClubLeaveEvent.Converged -> toasts.show(copy.text("clubLeaveConverged"))
                ClubLeaveEvent.RefreshFailed -> toasts.show(copy.text("clubLeaveRefreshFailed"))
                ClubLeaveEvent.AccessChanged, ClubLeaveEvent.OwnershipTransferRequired, ClubLeaveEvent.Failure -> Unit
            }
        },
        scope = scope,
    )
    if (!coordinator.requestConfirmation()) return
    didExplicitlyCancelLeave = false
    leaveCoordinator = coordinator
    isShowingLeave = true
}

internal fun ClubDetailViewState.decrementMembershipCapacity() {
    val policy = membershipPolicy ?: return
    val total = policy.totalMemberships ?: return
    projection.membershipPolicy = ClubMembershipPolicy(policy.maxMembershipsPerClub, (total - 1).coerceAtLeast(0))
}






internal fun ClubDetailViewState.handleDeletedClub() {
    if (!isCurrentSession()) return
    service.forgetSnapshot(clubID); store.removeClub(clubID); onDeparted(); dismiss()
}
internal fun ClubDetailViewState.beginOwnershipTransfer() {
    val snapshot = ownershipTransferSnapshot ?: return
    if (!isCurrentSession() || !surfaceCapabilities.canTransferOwnership || isShowingOwnershipTransfer || lifecycle.phase == ClubLifecyclePhase.Refreshing || ownershipTransferCoordinator?.isRefreshing == true) return
    ownershipTransferCoordinator = ClubOwnershipTransferCoordinator(snapshot,
        preview = { id, membership -> ensureCurrentSession(); service.previewOwnershipTransfer(id, membership).also { ensureCurrentSession() } },
        commit = { id, membership, mutation -> ensureCurrentSession(); service.transferOwnership(id, membership, mutation).also { ensureCurrentSession() } },
        fullRefresh = {
            ensureCurrentSession()
            coroutineScope {
                val epoch = service.clubBookLoadEpoch(clubID)
                val generation = service.beginClubBookCollectionLoad(clubID)
                val clubRequest = async { service.club(clubID) }
                val membershipsRequest = async { service.memberships(clubID) }
                val booksRequest = async { service.clubBooksResult(clubID, generation) }
                val readingsRequest = async { service.readings(clubID) }
                val members = membershipsRequest.await(); val books = booksRequest.await()
                ClubSnapshot(clubRequest.await(), members.memberships, members.policy, books.policy, epoch, generation, books.clubBooks, readingsRequest.await()).also { ensureCurrentSession() }
            }
        },
        atomicInstall = { value -> ensureCurrentSession(); val reconciled = service.store(value); projection.apply(reconciled); store.applyUpdatedClub(reconciled.club); lifecycle.adopt(reconciled.club) },
        acceptedCommit = {}, dismissFlow = {}, announce = { if (isCurrentSession()) toasts.show(copy.text("clubTransferSuccess")) })
    isShowingOwnershipTransfer = true
}
