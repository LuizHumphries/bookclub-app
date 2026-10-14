import SwiftUI

/// State-holder side of the club detail: how the screen reacts to appearing, to
/// lifecycle events and to the library's data revisions, and how it adopts what the
/// sheets return. Kept as an extension because it only mutates the screen's own state.
extension ClubDetailView {
    func handleAppear() {
        guard hasAppeared else {
            hasAppeared = true
            return
        }
        if let cached = service.snapshot(for: clubID) {
            projection.memberships = cached.memberships
            projection.membershipPolicy = cached.membershipPolicy
        }
        Task {
            await refreshClubDetail()
            await loadPastReadReviews()
        }
    }

    func handleLifecycleEvent() {
        guard let event = projection.lastLifecycleEvent else { return }
        switch event {
        case .returnedClubInstalled(.close):
            closeSheetPresentationPolicy.markAcceptedMutationDismissal()
            isShowingClose = false
        case .returnedClubInstalled(.reopen):
            break
        case .mutationSucceeded(.close):
            isShowingClose = false
            toasts.show(copy.clubCloseSuccess)
        case .mutationSucceeded(.reopen):
            toasts.show(copy.clubReopenSuccess)
        case .accessChanged:
            toasts.show(copy.clubLifecycleAccessChanged)
        case .notFound:
            dismiss()
        case .refreshFailed:
            break
        }
    }

    func handleLifecyclePhase(_ phase: ClubLifecyclePhase) {
        if phase == .notFound {
            dismiss()
        } else if phase == .accessChanged {
            isShowingClose = false
        }
    }

    func handleClubDataRevisionChange() {
        let revision = store.clubDataRefreshRevision(for: clubID)
        guard revision != lastClubDataRefreshRevision else { return }
        lastClubDataRefreshRevision = revision
        let refreshFailed = store.clubDataRefreshFailed(for: clubID)

        // LibraryStore has already applied the personal response and stored any
        // successful post-mutation snapshot. Reconcile this local projection from
        // that cache without starting a second detail fan-out. A detail GET failure
        // leaves the previous valid snapshot in place, which is still safe to draw.
        if let snapshot = service.snapshot(for: clubID) {
            projection.apply(snapshot)
        }
        projection.loadError = refreshFailed ? copy.clubLifecycleRefreshFailed : nil

        // Shared Reading rounds have their own projection and are not part of
        // ClubSnapshot, so the same targeted signal must refresh them as well.
        if isSharedReadingMode {
            Task { await loadSharedReadingOverview() }
        }
    }

    func handleSharedReadingRoundsChange(_ updatedRounds: [APISharedReadingRound]) {
        guard !isSubmittingSharedReading,
              let selectedRound = participantSelectionRound,
              let currentRound = updatedRounds.first(where: { $0.id == selectedRound.id }) else {
            return
        }
        if !sharedReadingRoundNeedsParticipantSelection(
            currentRound,
            viewerMembershipID: club?.viewerMembership?.id
        ) {
            participantSelectionRound = nil
        }
    }

    func handleCloseSheetPresentation(_ isPresented: Bool) {
        guard !isPresented else { return }

        if closeSheetPresentationPolicy.consumeDismissal() == .acceptedMutation {
            return
        }

        guard lifecycle.operation == .close,
              lifecycle.phase == .confirmingClose
                || lifecycle.phase == .retryableFailure
                || lifecycle.phase == .deterministicFailure else {
            return
        }
        lifecycle.cancel()
    }

    func handleLeavePhase(_ phase: ClubLeavePhase?) {
        switch phase {
        case .succeeded:
            isShowingLeave = false
            leaveCoordinator = nil
        case .ownershipTransferRequired:
            // The leave coordinator refreshed and installed the authoritative
            // projection first. Only now may the existing Plan04 transfer flow
            // be entered; no preview or commit is started here.
            isShowingLeave = false
            leaveCoordinator = nil
            beginOwnershipTransfer()
        default:
            break
        }
    }

    func handleLeaveSheetDismissed() {
        if didExplicitlyCancelLeave {
            didExplicitlyCancelLeave = false
            return
        }
        guard let coordinator = leaveCoordinator else { return }
        guard coordinator.canDismiss else {
            isShowingLeave = true
            return
        }
        coordinator.cancel()
        leaveCoordinator = nil
    }

    func adoptCreatedBook(_ book: APIClubBook) {
        if let snapshot = service.adoptCreatedClubBook(book, clubID: clubID) {
            projection.apply(snapshot)
        } else if !projection.books.contains(where: { $0.id == book.id }) {
            projection.books.insert(book, at: 0)
        }
        toasts.show(book.typedState == .pastRead ? copy.clubBookFinishedToast : copy.clubBookAddedToast)
    }

    func adoptStartedReading(_ reading: APIClubReading) {
        projection.readings.removeAll { $0.id == reading.id }
        projection.readings.insert(reading, at: 0)
        toasts.show(copy.clubReadingStartedToast)
        // Starting this reading changed records the club endpoint never mentions:
        // it opened one for this book and **paused** the ones behind every other
        // open club reading of the reader's. Without a reload the shelf still
        // reports them as being read, and so does every other row in this list.
        Task { await store.reload() }
    }

    func applyMemberChange(from membership: APIClubMembership, to updatedMembership: APIClubMembership?) {
        if let updatedMembership {
            if let index = memberships.firstIndex(where: { $0.id == updatedMembership.id }) {
                projection.memberships[index] = updatedMembership
            }
        } else {
            projection.memberships.removeAll { $0.id == membership.id }
            decrementMembershipCapacity()
        }
        if let published = service.applyMemberChange(
            clubID: clubID,
            membershipID: membership.id,
            updated: updatedMembership
        ) {
            store.updateClubMemberCount(id: clubID, count: published.activeMemberCount)
        }
        if let message = ClubMemberChange.toast(from: membership, to: updatedMembership, copy: copy) {
            toasts.show(message)
        }
    }

    func applySavedSettings(_ updated: APIClub) {
        projection.applyReturnedClub(updated)
        store.applyUpdatedClub(updated)
        lifecycle.adopt(updated)
        toasts.show(copy.clubSettingsSaved)
    }

    func applyInvitationsClubUpdate(_ updated: APIClub) {
        projection.applyReturnedClub(updated)
        store.updateClubProjection(updated)
        lifecycle.adopt(updated)
    }
}
