import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


struct ClubDetailView: View {
    let clubID: String
    let store: LibraryStore
    let service: ClubService
    let bookSearchService: BookSearchService
    let onOpenClubBook: (String) -> Void
    let onOpenMembers: () -> Void
    let onDeparted: () -> Void

    @Environment(AppSettings.self) private var settings
    /// Held by the shell, so a toast outlives the sheet that earned it — and it is fired
    /// from here, on the screen that stays, rather than from inside a sheet where the
    /// toast layer sits underneath the presentation and never appears.
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(AuthService.self) private var authService
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var projection: ClubDetailProjection
    @State private var lifecycle: ClubLifecycleCoordinator
    @State private var isShowingBookPicker = false
    @State private var isShowingInvite = false
    @State private var isShowingSettings = false
    @State private var isShowingDelete = false
    @State private var isShowingClose = false
    @State private var closeSheetPresentationPolicy = ClubCloseSheetPresentationPolicy()
    @State private var hasAppeared = false
    @State private var readingSetupBook: APIClubBook?
    @State private var resumingReadingID: String?
    @State private var selectedMembership: APIClubMembership?
    @State private var isShowingOwnershipTransfer = false
    @State private var ownershipTransferCoordinator: ClubOwnershipTransferCoordinator?
    @State private var leaveCoordinator: ClubLeaveCoordinator?
    @State private var isShowingLeave = false
    @State private var didExplicitlyCancelLeave = false
    @State private var sharedReadingRounds: [APISharedReadingRound] = []
    @State private var sharedReadingPolls: [APISharedReadingPoll] = []
    @State private var participantSelectionRound: APISharedReadingRound?
    @State private var pendingSelectionMutationIDs: [String: String] = [:]
    @State private var hasLoadedSharedReading = false
    @State private var isLoadingSharedReading = false
    @State private var isSubmittingSharedReading = false
    @State private var sharedReadingErrorMessage: String?
    @State private var sharedReadingLoadGeneration: UInt64 = 0
    @State private var sharedReadingSetupEntryMode: SharedReadingSetupEntryMode?
    @State private var isShowingSharedReadingPollSetup = false
    @State private var isShowingAllClubBooks = false
    @State private var isShowingSafetyReport = false
    @State private var safetyReportTarget: SafetyReportTarget?
    /// A member report is queued while the member actions sheet dismisses. SwiftUI
    /// cannot present a second sheet from the first sheet's action callback reliably.
    @State private var pendingSafetyReportTarget: SafetyReportTarget?
    @State private var lastClubDataRefreshRevision: UInt64 = 0
    @State private var pastReadReviews: [APIPastReadReview] = []
    @State private var isLoadingPastReadReviews = false
    @State private var pastReadReviewErrorMessage: String?
    @State private var pastReadReviewLoadGeneration: UInt64 = 0
    @State private var isShowingPastReadReview = false
    @State private var resolvingPastReadReviewID: String?
    @State private var pastReadReviewMutationIDs: [String: String] = [:]

    init(
        clubID: String,
        store: LibraryStore,
        service: ClubService,
        bookSearchService: BookSearchService,
        onOpenClubBook: @escaping (String) -> Void,
        onOpenMembers: @escaping () -> Void = {},
        onDeparted: @escaping () -> Void = {}
    ) {
        self.clubID = clubID
        self.onOpenMembers = onOpenMembers
        self.store = store
        self.service = service
        self.bookSearchService = bookSearchService
        self.onOpenClubBook = onOpenClubBook
        self.onDeparted = onDeparted

        let initialProjection = ClubDetailProjection(snapshot: service.snapshot(for: clubID))
        _projection = State(initialValue: initialProjection)
        _lifecycle = State(
            initialValue: ClubLifecycleCoordinator(
                club: initialProjection.club,
                close: { mutationID in
                    try await service.closeClub(id: clubID, mutationID: mutationID)
                },
                reopen: { mutationID in
                    try await service.reopenClub(id: clubID, mutationID: mutationID)
                },
                fetch: {
                    try await service.club(id: clubID)
                },
                refreshProjection: {
                    try await service.fetchSnapshot(for: clubID)
                },
                reloadLibrary: {
                    guard await store.reload() else {
                        throw ClubLifecycleCoordinatorError.libraryRefreshFailed
                    }
                },
                installReturnedClub: { returned in
                    initialProjection.applyReturnedClub(returned)
                    store.applyUpdatedClub(returned)
                },
                installRefreshedSnapshot: { snapshot in
                    let reconciled = service.store(snapshot)
                    initialProjection.apply(reconciled)
                },
                forgetAndDismiss: {
                    service.forgetSnapshot(for: clubID)
                    store.removeClub(id: clubID)
                },
                announce: { event in
                    initialProjection.recordLifecycleEvent(event)
                },
                returnedClubInstalled: { operation in
                    initialProjection.recordLifecycleEvent(.returnedClubInstalled(operation))
                }
            )
        )
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var club: APIClub? {
        projection.club
    }

    private var memberships: [APIClubMembership] {
        projection.memberships
    }

    private var membershipPolicy: ClubMembershipPolicy? {
        projection.membershipPolicy
    }

    private var books: [APIClubBook] {
        projection.books
    }

    private var readings: [APIClubReading] {
        projection.readings
    }

    private var isSharedReadingMode: Bool {
        club?.readingMode == ClubReadingMode.sharedReading.rawValue
    }

    private func canReportMembership(_ membership: APIClubMembership) -> Bool {
        guard let viewerMembershipID = club?.viewerMembership?.id,
              membership.id != viewerMembershipID else {
            return false
        }
        if let viewerUserID = authService.currentUser?.id,
           membership.user?.id == viewerUserID {
            return false
        }
        return true
    }

    private func queueSafetyReport(_ target: SafetyReportTarget) {
        pendingSafetyReportTarget = target
        selectedMembership = nil
    }

    private var canManageSharedReading: Bool {
        surfaceCapabilities.allowsMutation(surfaceCapabilities.canManageSharedReading)
    }

    private var canVoteInSharedReadingPoll: Bool {
        surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading)
    }

    private var currentSharedReadingRound: APISharedReadingRound? {
        sharedReadingRounds.first { $0.state == .active }
            ?? sharedReadingRounds.first { $0.state == .scheduled }
            ?? sharedReadingRounds.first {
                if case .unknown = $0.state { return true }
                return false
            }
    }

    private var openSharedReadingPoll: APISharedReadingPoll? {
        sharedReadingPolls.first { $0.state == .open }
    }

    private var hasInlineClubBookCollection: Bool {
        isSharedReadingMode
            ? currentSharedReadingRound != nil
            : books.filter { $0.typedState != .pastRead }.count > 1
    }

    private var eligibleSharedReadingBooks: [APIClubBook] {
        let retainedBookIDs = Set(sharedReadingRounds.map(\.clubBookId))
        return books.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    private var sharedReadingTaskID: String {
        "\(clubID):\(club?.readingMode ?? "loading")"
    }

    private var pendingPastReadReviews: [APIPastReadReview] {
        pastReadReviews.filter(\.pendingReview)
    }

    private var errorMessage: String? {
        guard club == nil else { return nil }
        switch lifecycle.phase {
        case .retryableFailure, .deterministicFailure, .accessChanged, .notFound:
            return copy.clubLoadFailed
        default:
            return nil
        }
    }

    @ViewBuilder
    private var clubSettingsSheet: some View {
        if let club {
            ClubSettingsView(
            club: club,
            service: service,
            onSaved: { updated in
                projection.applyReturnedClub(updated)
                store.applyUpdatedClub(updated)
                lifecycle.adopt(updated)
                toasts.show(copy.clubSettingsSaved)
            },
            onInvitationsClubUpdated: { updated in
                projection.applyReturnedClub(updated)
                store.updateClubProjection(updated)
                lifecycle.adopt(updated)
            },
            onDeleted: {
                handleDeletedClub()
            }
            )
        }
    }

    private var surfaceCapabilities: ClubDetailSurfaceCapabilities {
        ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: memberships,
            clubBookPolicy: projection.clubBookPolicy,
            isRefreshing: lifecycle.phase == .refreshing
                || ownershipTransferCoordinator?.isRefreshing == true
        )
    }

    private var ownershipTransferSnapshot: ClubSnapshot? {
        guard let club else { return nil }
        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: projection.clubBookPolicy,
            books: books,
            readings: readings
        )
    }

    private func handleDeletedClub() {
        service.forgetSnapshot(for: clubID)
        store.removeClub(id: clubID)
        onDeparted()
        dismiss()
    }

    /// Builds the ownership flow from the current projection. The coordinator owns
    /// preview/commit intent, while this shell remains responsible for installing one
    /// coherent snapshot into every local projection and for announcing success.
    private func beginOwnershipTransfer() {
        guard surfaceCapabilities.canTransferOwnership,
              let snapshot = ownershipTransferSnapshot,
              !isShowingOwnershipTransfer,
              lifecycle.phase != .refreshing,
              ownershipTransferCoordinator?.isRefreshing != true else {
            return
        }

        let detailProjection = projection
        let detailService = service
        let detailStore = store
        let detailLifecycle = lifecycle
        let detailClubID = clubID
        let detailToasts = toasts
        let detailCopy = copy

        ownershipTransferCoordinator = ClubOwnershipTransferCoordinator(
            snapshot: snapshot,
            preview: { clubID, candidateMembershipID in
                try await detailService.previewOwnershipTransfer(
                    clubID: clubID,
                    candidateMembershipID: candidateMembershipID
                )
            },
            commit: { clubID, candidateMembershipID, mutationID in
                try await detailService.transferOwnership(
                    clubID: clubID,
                    candidateMembershipID: candidateMembershipID,
                    mutationID: mutationID
                )
            },
            fullRefresh: {
                let clubBookLoadEpoch = detailService.clubBookLoadEpoch(for: detailClubID)
                let clubBookLoadGeneration = detailService.beginClubBookCollectionLoad(for: detailClubID)
                async let clubRequest = detailService.club(id: detailClubID)
                async let membershipsRequest = detailService.memberships(clubID: detailClubID)
                async let booksRequest = detailService.clubBooksResult(
                    clubID: detailClubID,
                    loadGeneration: clubBookLoadGeneration
                )
                async let readingsRequest = detailService.readings(clubID: detailClubID)

                let membershipResult = try await membershipsRequest
                let booksResult = try await booksRequest
                return ClubSnapshot(
                    club: try await clubRequest,
                    memberships: membershipResult.memberships,
                    membershipPolicy: membershipResult.policy,
                    clubBookPolicy: booksResult.policy,
                    clubBookLoadEpoch: clubBookLoadEpoch,
                    clubBookLoadGeneration: clubBookLoadGeneration,
                    books: booksResult.clubBooks,
                    readings: try await readingsRequest
                )
            },
            atomicInstall: { newSnapshot in
                let reconciled = detailService.store(newSnapshot)
                detailProjection.apply(reconciled)
                detailStore.applyUpdatedClub(reconciled.club)
                detailLifecycle.adopt(reconciled.club)
            },
            acceptedCommit: {},
            dismissFlow: {},
            announce: {
                detailToasts.show(detailCopy.clubTransferSuccess)
            }
        )
        isShowingOwnershipTransfer = true
    }

    private var canStartLeave: Bool {
        guard let club else { return false }
        let viewerMembership = memberships.first { $0.id == club.viewerMembership?.id }
            ?? club.viewerMembership
        return surfaceCapabilities.canLeaveClub && viewerMembership?.role != "owner"
    }

    /// Creates one departure coordinator for the current Club projection. The coordinator
    /// owns the request ID and semantic retries; this view only wires cache/store,
    /// navigation, and the shell toast center.
    private func beginLeaveConfirmation() {
        guard canStartLeave,
              let currentClub = club,
              leaveCoordinator == nil,
              lifecycle.phase != .refreshing else {
            return
        }

        let detailProjection = projection
        let detailService = service
        let detailStore = store
        let detailLifecycle = lifecycle
        let detailClubID = clubID
        let detailToasts = toasts
        let detailCopy = copy
        let departureRouteCleanup = onDeparted
        let detailDismiss = dismiss

        let coordinator = ClubLeaveCoordinator(
            club: currentClub,
            memberships: memberships,
            leave: { id, mutationID in
                try await detailService.leaveClub(id: id, mutationID: mutationID)
            },
            clubList: {
                try await detailService.listClubs()
            },
            fullRefresh: {
                let clubBookLoadEpoch = detailService.clubBookLoadEpoch(for: detailClubID)
                let clubBookLoadGeneration = detailService.beginClubBookCollectionLoad(for: detailClubID)
                async let clubRequest = detailService.club(id: detailClubID)
                async let membershipsRequest = detailService.memberships(clubID: detailClubID)
                async let booksRequest = detailService.clubBooksResult(
                    clubID: detailClubID,
                    loadGeneration: clubBookLoadGeneration
                )
                async let readingsRequest = detailService.readings(clubID: detailClubID)

                let membershipResult = try await membershipsRequest
                let booksResult = try await booksRequest
                return ClubSnapshot(
                    club: try await clubRequest,
                    memberships: membershipResult.memberships,
                    membershipPolicy: membershipResult.policy,
                    clubBookPolicy: booksResult.policy,
                    clubBookLoadEpoch: clubBookLoadEpoch,
                    clubBookLoadGeneration: clubBookLoadGeneration,
                    books: booksResult.clubBooks,
                    readings: try await readingsRequest
                )
            },
            installSnapshot: { snapshot in
                let reconciled = detailService.store(snapshot)
                detailProjection.apply(reconciled)
                detailStore.updateClubProjection(reconciled.club)
                detailLifecycle.adopt(reconciled.club)
            },
            forgetSnapshot: {
                detailService.forgetSnapshot(for: detailClubID)
            },
            removeClub: {
                detailStore.removeClub(id: detailClubID)
            },
            clearClubPresentation: {
                // Invalidate the route before dismissing it. This also drops any stale
                // ClubBook/invitation route that SwiftUI queued behind the detail.
                departureRouteCleanup()
            },
            dismissDetail: {
                detailDismiss()
            },
            reloadClubs: {
                await detailStore.reloadClubs()
            },
            routeOwnershipTransfer: {},
            announce: { event in
                switch event {
                case .accepted:
                    detailToasts.show(detailCopy.clubLeaveSuccess)
                case .converged:
                    detailToasts.show(detailCopy.clubLeaveConverged)
                case .refreshFailed:
                    detailToasts.show(detailCopy.clubLeaveRefreshFailed)
                case .accessChanged, .ownershipTransferRequired, .failure:
                    break
                }
            }
        )

        guard coordinator.requestConfirmation() else { return }
        didExplicitlyCancelLeave = false
        leaveCoordinator = coordinator
        isShowingLeave = true
    }

    private var canViewReadingHistory: Bool {
        ClubAccess.canViewReadingHistory(role: club?.viewerMembership?.role)
    }

    /// Issuing an invitation does not reserve a membership seat. Both visible
    /// issue entry points use this one capability; acceptance remains
    /// server-authoritative for capacity and policy errors.
    private var canIssueInvitation: Bool {
        surfaceCapabilities.canInvite
    }

    private func decrementMembershipCapacity() {
        guard let policy = membershipPolicy,
              let totalMemberships = policy.totalMemberships else {
            return
        }
        projection.membershipPolicy = ClubMembershipPolicy(
            maxMembershipsPerClub: policy.maxMembershipsPerClub,
            totalMemberships: max(0, totalMemberships - 1)
        )
    }

    private func resetSharedReadingOverview() {
        sharedReadingLoadGeneration &+= 1
        sharedReadingRounds = []
        sharedReadingPolls = []
        participantSelectionRound = nil
        hasLoadedSharedReading = false
        isLoadingSharedReading = false
        isSubmittingSharedReading = false
        sharedReadingErrorMessage = nil
        sharedReadingSetupEntryMode = nil
        isShowingSharedReadingPollSetup = false
    }

    private func loadSharedReadingOverview() async {
        guard isSharedReadingMode else {
            resetSharedReadingOverview()
            return
        }

        sharedReadingLoadGeneration &+= 1
        let generation = sharedReadingLoadGeneration
        isLoadingSharedReading = true
        defer {
            if sharedReadingLoadGeneration == generation {
                isLoadingSharedReading = false
            }
        }

        do {
            async let roundsRequest = service.contractService.listSharedReadingRounds(
                clubID: clubID
            )
            async let pollsRequest = service.contractService.listSharedReadingPolls(
                clubID: clubID
            )
            let (rounds, polls) = try await (roundsRequest, pollsRequest)
            guard sharedReadingLoadGeneration == generation, isSharedReadingMode else {
                return
            }
            sharedReadingRounds = rounds
            sharedReadingPolls = polls
            hasLoadedSharedReading = true
            sharedReadingErrorMessage = nil
        } catch is CancellationError {
            return
        } catch {
            guard sharedReadingLoadGeneration == generation, isSharedReadingMode else {
                return
            }
            hasLoadedSharedReading = true
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingLoadFailed)
        }
    }

    private func presentPendingParticipantSelection(_ round: APISharedReadingRound) {
        guard isSharedReadingMode,
              surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
              sharedReadingRoundNeedsParticipantSelection(
                  round,
                  viewerMembershipID: club?.viewerMembership?.id
              ) else {
            return
        }
        participantSelectionRound = round
    }

    private func selectPendingClubReading(
        _ reading: APIClubReading,
        in round: APISharedReadingRound,
        selection: ClubReadingSelection,
        recordID: String?
    ) async -> Bool {
        guard !isSubmittingSharedReading,
              surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
              sharedReadingRoundNeedsParticipantSelection(
                  round,
                  viewerMembershipID: club?.viewerMembership?.id
              ),
              reading.sharedReadingRoundId == round.id,
              reading.clubBookId == round.clubBookId else {
            return false
        }

        // Fence every in-flight round request before the mutation starts. The
        // accepted response is the next local source of truth until reconciliation.
        sharedReadingLoadGeneration &+= 1
        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }

        let mutationKey = sharedReadingSelectionMutationKey(
            readingID: reading.id,
            selection: selection,
            recordID: recordID
        )
        let mutationID = pendingSelectionMutationIDs[mutationKey] ?? UUID().uuidString
        pendingSelectionMutationIDs[mutationKey] = mutationID

        do {
            let updated = try await service.command(
                "selectPendingClubReading:\(clubID):\(reading.id)"
            ) {
                try await service.contractService.selectPendingClubReading(
                    clubID: clubID,
                    readingID: reading.id,
                    selection: selection,
                    readingRecordID: recordID,
                    clientMutationID: mutationID
                )
            }
            guard updated.id == reading.id,
                  updated.clubMembershipId == reading.clubMembershipId,
                  updated.clubBookId == reading.clubBookId,
                  updated.sharedReadingRoundId == round.id else {
                throw ClubServiceError.unavailable
            }

            // A round load may have completed while the POST was in flight. Fence it
            // before publishing the accepted response so it cannot restore pending.
            sharedReadingLoadGeneration &+= 1
            sharedReadingRounds = sharedReadingRounds.map { $0.replacing(updated) }
            if let snapshot = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            ) {
                projection.apply(snapshot)
            }
            sharedReadingErrorMessage = nil
            _ = await store.reload()

            // The accepted mutation remains installed even when this eventual-
            // consistency refresh fails or briefly returns the old pending row.
            do {
                if let snapshot = try await service.refreshSnapshot(for: clubID, force: true) {
                    projection.apply(snapshot)
                }
            } catch {
                // The accepted response and round projection above remain valid.
            }
            _ = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            )
            if let snapshot = service.snapshot(for: clubID) {
                projection.apply(snapshot)
            }
            pendingSelectionMutationIDs.removeValue(forKey: mutationKey)
            return true
        } catch is CancellationError {
            return false
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
            return false
        }
    }

    private func loadPastReadReviews() async {
        pastReadReviewLoadGeneration &+= 1
        let generation = pastReadReviewLoadGeneration
        isLoadingPastReadReviews = true
        defer {
            if pastReadReviewLoadGeneration == generation {
                isLoadingPastReadReviews = false
            }
        }

        do {
            let reviews = try await service.listPastReadReviews(clubID: clubID)
            guard pastReadReviewLoadGeneration == generation else { return }
            pastReadReviews = reviews
            pastReadReviewErrorMessage = nil
        } catch is CancellationError {
            return
        } catch {
            guard pastReadReviewLoadGeneration == generation else { return }
            if (error as? APIClientError)?.errorCode?.rawValue == "NOT_FOUND" {
                // A missing Club is an access/lifecycle outcome, not a review-load
                // failure. Remove the stale detail route instead of showing the
                // generic "item unavailable" copy with a retry that can never work.
                handleDeletedClub()
                return
            }
            pastReadReviewErrorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubPastReadReviewError
            )
        }
    }

    private func resolvePastReadReview(
        _ review: APIPastReadReview,
        outcome: String
    ) async {
        guard resolvingPastReadReviewID == nil else { return }
        let key = "\(clubID):\(review.clubBookId):\(review.membershipId):\(outcome)"
        let mutationID = pastReadReviewMutationIDs[key] ?? UUID().uuidString
        pastReadReviewMutationIDs[key] = mutationID
        resolvingPastReadReviewID = review.id
        defer { resolvingPastReadReviewID = nil }

        do {
            let updated = try await service.resolvePastReadReview(
                clubID: clubID,
                clubBookID: review.clubBookId,
                outcome: outcome,
                mutationID: mutationID
            )
            pastReadReviewMutationIDs[key] = nil
            if let index = pastReadReviews.firstIndex(where: { $0.id == updated.id }) {
                pastReadReviews[index] = updated
            } else {
                pastReadReviews.append(updated)
            }
            _ = await store.reload()
            await loadPastReadReviews()
            toasts.show(copy.clubPastReadReviewResolved)
        } catch is CancellationError {
            return
        } catch {
            if !isRetryableShelfMutationError(error) {
                pastReadReviewMutationIDs[key] = nil
            }
            pastReadReviewErrorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubPastReadReviewDecisionFailed
            )
        }
    }

    private func showSharedReadingSetup(_ mode: SharedReadingSetupEntryMode) {
        guard canManageSharedReading, !isSubmittingSharedReading else { return }
        sharedReadingSetupEntryMode = mode
    }

    private func createSharedReadingRound(
        bookID: String,
        startsAt: Date?,
        duration: Int
    ) async -> Bool {
        guard canManageSharedReading,
              !isSubmittingSharedReading,
              eligibleSharedReadingBooks.contains(where: { $0.id == bookID }) else {
            return false
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            let round = try await service.command("createSharedReadingRound:\(clubID)") {
                try await service.contractService.createSharedReadingRound(
                    clubID: clubID,
                    clubBookID: bookID,
                    startsAt: startsAt.map { ISO8601DateFormatter().string(from: $0) },
                    durationDays: duration,
                    clientMutationID: mutationID
                )
            }
            guard round.clubId == clubID, round.clubBookId == bookID else {
                throw ClubServiceError.unavailable
            }

            sharedReadingRounds.removeAll { $0.id == round.id }
            sharedReadingRounds.insert(round, at: 0)
            sharedReadingPolls.removeAll { $0.state == .open }
            sharedReadingErrorMessage = nil
            _ = await store.reload()
            toasts.show(copy.sharedReadingBookSelected)
            return true
        } catch is CancellationError {
            return false
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingSelectFailed)
            return false
        }
    }

    private func createSharedReadingPoll(bookIDs: [String]) async -> Bool {
        let eligibleIDs = Set(eligibleSharedReadingBooks.map(\.id))
        guard canManageSharedReading,
              !isSubmittingSharedReading,
              (2...4).contains(bookIDs.count),
              Set(bookIDs).count == bookIDs.count,
              bookIDs.allSatisfy(eligibleIDs.contains) else {
            return false
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            let poll = try await service.command("createSharedReadingPoll:\(clubID)") {
                try await service.contractService.createSharedReadingPoll(
                    clubID: clubID,
                    clubBookIDs: bookIDs,
                    clientMutationID: mutationID
                )
            }
            guard poll.clubId == clubID, poll.state == .open else {
                throw ClubServiceError.unavailable
            }

            sharedReadingPolls.removeAll { $0.id == poll.id || $0.state == .open }
            sharedReadingPolls.insert(poll, at: 0)
            sharedReadingErrorMessage = nil
            toasts.show(copy.sharedReadingPollStarted)
            return true
        } catch is CancellationError {
            return false
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingPollCreateFailed)
            return false
        }
    }

    private func castSharedReadingPollVote(
        poll: APISharedReadingPoll,
        bookID: String
    ) async {
        guard canVoteInSharedReadingPoll,
              poll.state == .open,
              poll.options.contains(where: { $0.clubBookId == bookID }),
              !isSubmittingSharedReading else {
            return
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "castSharedReadingPollVote:\(clubID):\(poll.id)"
            ) {
                try await service.contractService.castSharedReadingPollVote(
                    clubID: clubID,
                    pollID: poll.id,
                    clubBookID: bookID,
                    clientMutationID: mutationID
                )
            }
            guard updated.id == poll.id, updated.clubId == clubID else {
                throw ClubServiceError.unavailable
            }
            replaceSharedReadingPoll(updated)
            sharedReadingErrorMessage = nil
            toasts.show(copy.sharedReadingVoteSaved)
        } catch is CancellationError {
            return
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingPollVoteFailed)
        }
    }

    private func cancelSharedReadingPoll(_ poll: APISharedReadingPoll) async {
        guard canManageSharedReading,
              poll.state == .open,
              !isSubmittingSharedReading else {
            return
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            try await service.command("cancelSharedReadingPoll:\(clubID):\(poll.id)") {
                try await service.contractService.cancelSharedReadingPoll(
                    clubID: clubID,
                    pollID: poll.id,
                    clientMutationID: mutationID
                )
            }
            sharedReadingPolls.removeAll { $0.id == poll.id }
            sharedReadingErrorMessage = nil
            toasts.show(copy.sharedReadingPollCanceled)
        } catch is CancellationError {
            return
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingPollCancelFailed)
        }
    }

    private func replaceSharedReadingPoll(_ updated: APISharedReadingPoll) {
        if let index = sharedReadingPolls.firstIndex(where: { $0.id == updated.id }) {
            sharedReadingPolls[index] = updated
        } else {
            sharedReadingPolls.insert(updated, at: 0)
        }
    }

    private func refreshClubDetail() async {
        async let reviewRefresh: Void = loadPastReadReviews()
        if isSharedReadingMode {
            async let detailRefresh: Void = lifecycle.refresh()
            async let sharedReadingRefresh: Void = loadSharedReadingOverview()
            _ = await (detailRefresh, sharedReadingRefresh, reviewRefresh)
        } else {
            async let detailRefresh: Void = lifecycle.refresh()
            _ = await (detailRefresh, reviewRefresh)
        }
    }

    var body: some View {
        BookclubPage(
            flow: .page,
            backdrop: .clubDetail,
            topPadding: BookclubSpace.zero,
            bottomPadding: BookclubSpace.s1,
        ) {
            Group {
                if club == nil && errorMessage == nil {
                    ClubDetailLoadingState(label: copy.clubLoading)
                        .transition(.opacity)
                } else if let club {
                    detailContent(club)
                        .transition(.opacity)
                } else if let errorMessage {
                    BookclubEmptyState(
                        title: copy.clubLoadFailedTitle,
                        message: errorMessage,
                        glyph: "person.2",
                        accent: .lagoon
                    ) {
                        Button(copy.clubRetry) { Task { await lifecycle.refresh() } }
                            .buttonStyle(
                                BookclubButtonStyle(
                                    variant: .solid,
                                    size: .md,
                                    isLoading: lifecycle.phase == .refreshing
                                )
                            )
                    }
                    .transition(.opacity)
                }
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: club?.id)
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: errorMessage)
        }
        // The club's name is the screen title and it is set in the content, at
        // `headline-lg`, where `foundations.md` puts a screen title. Repeating it in the
        // navigation bar was the same words twice, 60pt apart. The back button still
        // carries the way out.
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar { clubToolbar }
        // The Clubs list has already paid for this complete snapshot. A direct deep link
        // has no cache, so it still performs the authoritative detail refresh.
        .task(id: clubID) {
            guard service.snapshot(for: clubID) == nil else { return }
            await lifecycle.refresh()
        }
        .task(id: sharedReadingTaskID) {
            if isSharedReadingMode {
                await loadSharedReadingOverview()
            } else {
                resetSharedReadingOverview()
            }
        }
        .task(id: clubID + ":past-read-reviews") {
            await loadPastReadReviews()
        }
        .refreshable { await refreshClubDetail() }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            HStack(alignment: .bottom, spacing: BookclubSpace.stackSm) {
                Spacer(minLength: 0)

                VStack(alignment: .trailing, spacing: BookclubSpace.stackSm) {
                    if canIssueInvitation {
                        BookclubFloatingAction(
                            systemImage: "person.badge.plus",
                            label: copy.clubInviteAction,
                            size: .compact,
                            tone: .tonal
                        ) {
                            isShowingInvite = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canInvite))
                        .accessibilityIdentifier("club.invite.open")
                        .accessibilityValue(
                            surfaceCapabilities.isRefreshing
                                ? copy.clubLifecycleRefreshing
                                : ""
                        )
                    }

                    if surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead {
                        BookclubFloatingAction(
                            systemImage: "plus",
                            label: copy.clubAddBookAction
                        ) {
                            isShowingBookPicker = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead))
                        .accessibilityValue(
                            surfaceCapabilities.isRefreshing
                                ? copy.clubLifecycleRefreshing
                                : ""
                        )
                    }
                }
                .zIndex(1)
            }
            .padding(.trailing, BookclubSpace.containerMargin)
            .padding(.top, BookclubSpace.gutter)
            .padding(.bottom, BookclubSpace.stackSm)
        }
        .onAppear {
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
        .onChange(of: isShowingPastReadReview) { wasPresented, isPresented in
            guard wasPresented, !isPresented else { return }
            Task { await loadPastReadReviews() }
        }
        .onChange(of: projection.lifecycleEventRevision) { _, _ in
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
        .onChange(of: lifecycle.phase) { _, phase in
            if phase == .notFound {
                dismiss()
            } else if phase == .accessChanged {
                isShowingClose = false
            }
        }
        .onChange(of: store.clubDataRevision) { _, _ in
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
        .onChange(of: sharedReadingRounds) { _, updatedRounds in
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
        .onChange(of: isShowingClose) { _, isPresented in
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
        .onChange(of: leaveCoordinator?.phase) { _, phase in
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
        .onChange(of: isShowingLeave) { _, isPresented in
            guard !isPresented else { return }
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
        .sheet(isPresented: $isShowingLeave, onDismiss: {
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
        }) {
            if let coordinator = leaveCoordinator, let currentClub = club {
                ClubLeaveSheet(
                    clubName: currentClub.name,
                    copy: copy,
                    phase: coordinator.phase,
                    failure: coordinator.failure,
                    requiresExplicitResolution: coordinator.requiresExplicitResolution,
                    onConfirm: {
                        await coordinator.confirm()
                    },
                    onRetry: {
                        await coordinator.retry()
                    },
                    onCancel: {
                        didExplicitlyCancelLeave = true
                        coordinator.cancel()
                        isShowingLeave = false
                        leaveCoordinator = nil
                    }
                )
            }
        }
    }

    /// The header used to carry three 44pt circles in its top-trailing corner, filled
    /// with `surface` on a `surface-container-lowest` card — depth pointing the wrong
    /// way — competing with the club's name for the same corner. Screen-level actions
    /// belong in the navigation bar.
    @ToolbarContentBuilder
    private var clubToolbar: some ToolbarContent {
        ToolbarItem(placement: .topBarTrailing) {
            if club != nil && (!hasInlineClubBookCollection
                || surfaceCapabilities.hasActionMenuEntry
                || surfaceCapabilities.canAddClubBook
                || surfaceCapabilities.canAddPastRead
                || surfaceCapabilities.canViewSharedReadingDetails) {
                Menu {
                    if !hasInlineClubBookCollection {
                        Button(copy.sharedReadingViewAllBooks, systemImage: "books.vertical") {
                            isShowingAllClubBooks = true
                        }
                    }

                    if isSharedReadingMode && surfaceCapabilities.canViewSharedReadingDetails {
                        NavigationLink(value: AppRoute.sharedReading(clubID)) {
                            Label(copy.sharedReadingDetails, systemImage: "book.pages")
                        }
                    }

                    if lifecycle.phase == .refreshing {
                        Label(copy.clubLifecycleRefreshing, systemImage: "arrow.triangle.2.circlepath")
                    }

                    if surfaceCapabilities.canInvite {
                        Button(copy.clubInviteAction, systemImage: "person.badge.plus") {
                            isShowingInvite = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canInvite))
                    }

                    if club != nil {
                        Button(copy.safetyReportClubAction, systemImage: "flag") {
                            safetyReportTarget = .clubDetails(clubID: clubID)
                            isShowingSafetyReport = true
                        }
                    }

                    if surfaceCapabilities.canManageInvitations {
                        NavigationLink(
                            value: AppRoute.clubInvitations(clubID)
                        ) {
                            Label(copy.clubInvitationsAction, systemImage: "envelope.badge")
                        }
                    }

                    if surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead {
                        Button(copy.clubAddBookAction, systemImage: "plus") {
                            isShowingBookPicker = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead))
                    }

                    if surfaceCapabilities.canTransferOwnership {
                        Button(copy.clubTransferOwnershipAction, systemImage: "person.2") {
                            beginOwnershipTransfer()
                        }
                        .disabled(
                            !surfaceCapabilities.allowsMutation(surfaceCapabilities.canTransferOwnership)
                                || ownershipTransferCoordinator?.isRefreshing == true
                        )
                    }

                    if canStartLeave {
                        Button(
                            copy.clubLeaveAction,
                            systemImage: "rectangle.portrait.and.arrow.right",
                            role: .destructive
                        ) {
                            beginLeaveConfirmation()
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canLeaveClub))
                    }

                    if surfaceCapabilities.canManageClubSettings {
                        Button(copy.clubSettingsAction, systemImage: "gearshape") {
                            isShowingSettings = true
                        }
                        .disabled(
                            !surfaceCapabilities.allowsMutation(surfaceCapabilities.canManageClubSettings)
                        )
                    }

                    if surfaceCapabilities.canReopenClub {
                        Button(copy.clubReopenAction, systemImage: "lock.open") {
                            Task { await lifecycle.reopen() }
                        }
                        .disabled(
                            lifecycle.isWorking
                                || !surfaceCapabilities.allowsMutation(surfaceCapabilities.canReopenClub)
                        )
                    }

                    if surfaceCapabilities.canCloseClub {
                        Button(copy.clubCloseAction, systemImage: "lock", role: .destructive) {
                            lifecycle.requestCloseConfirmation()
                            isShowingClose = lifecycle.phase == .confirmingClose
                        }
                        .disabled(
                            lifecycle.isWorking
                                || !surfaceCapabilities.allowsMutation(surfaceCapabilities.canCloseClub)
                        )
                    }

                    if surfaceCapabilities.canDeleteClub {
                        Button(copy.clubDeleteAction, systemImage: "trash", role: .destructive) {
                            isShowingDelete = true
                        }
                        .disabled(!surfaceCapabilities.allowsMutation(surfaceCapabilities.canDeleteClub))
                    }

                } label: {
                    Image(systemName: "ellipsis")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .menuOrder(.fixed)
                .disabled(
                    leaveCoordinator?.isBlockingClubMutations == true
                        || ownershipTransferCoordinator?.isRefreshing == true
                )
                .accessibilityLabel(copy.clubMoreActions)
                .accessibilityValue(
                    lifecycle.phase == .refreshing
                        ? copy.clubLifecycleRefreshing
                        : ""
                )
            }
        }
    }

    /// Every page the club has read together, across all its books and members.
    ///
    /// The leaderboard counts open readings only, because a standing is about who is
    /// ahead right now. A stats card is the opposite: it is the club's record, so a
    /// finished book keeps its pages. Only `withdrawn` is dropped — withdrawing "ends
    /// only the Club context", so those pages leave the club's ledger and stay in the
    /// member's own.
    private var clubPages: Int {
        readings.reduce(into: 0) { total, reading in
            guard reading.outcome != "withdrawn" else { return }
            total += reading.trackedPages ?? 0
        }
    }

    /// How long the club has existed, in calendar days.
    ///
    /// Calendar days rather than 24-hour blocks: a club started last night is on its
    /// second day this morning, which is how a reader counts. A club is on day one the
    /// moment it exists, so this floors at 1 — "0 days" next to three members and a
    /// book reads as a broken number, not a new club.
    private func clubDays(since createdAt: String?) -> Int {
        guard let created = APITimestamp.parse(createdAt) else { return 1 }
        let calendar = Calendar.current
        let elapsed = calendar.dateComponents(
            [.day],
            from: calendar.startOfDay(for: created),
            to: calendar.startOfDay(for: Date())
        ).day ?? 0
        return max(1, elapsed + 1)
    }

    /// Suspended contexts are resumable only in Free Choice. Shared Reading controls
    /// activation at the round boundary, so exposing this command there would always
    /// produce the contract's mode-conflict response.
    private func resumeClubReading(_ reading: APIClubReading) async {
        guard club?.readingMode != ClubReadingMode.sharedReading.rawValue,
              surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
              reading.lifecycle == "suspended",
              reading.outcome == nil,
              resumingReadingID == nil else {
            return
        }

        resumingReadingID = reading.id
        defer { resumingReadingID = nil }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "activateClubReading:\(clubID):\(reading.id)"
            ) {
                try await service.contractService.activateClubReading(
                    clubID: clubID,
                    readingID: reading.id,
                    clientMutationID: mutationID
                )
            }
            guard updated.id == reading.id,
                  updated.clubMembershipId == reading.clubMembershipId,
                  updated.clubBookId == reading.clubBookId else {
                throw ClubServiceError.unavailable
            }

            projection.readings.removeAll { $0.id == updated.id }
            projection.readings.insert(updated, at: 0)
            _ = await store.reload()
            toasts.show(copy.clubReadingResumed)
        } catch is CancellationError {
            return
        } catch {
            toasts.show(localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubReadingResumeFailed), isError: true)
        }
    }

    @ViewBuilder
    private func detailContent(_ club: APIClub) -> some View {
        let activeMembers = memberships.lazy.filter { $0.state == "active" }.count

        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                ClubIdentityHeader(club: club, copy: copy, memberCount: activeMembers)

                if club.isReadOnly {
                    BookclubNotice(
                        text: club.state == .closed
                            ? copy.clubClosedNotice
                            : copy.clubUnknownStateNotice,
                        tone: .info
                    )
                    .accessibilityLabel(
                        club.state == .closed
                            ? copy.clubClosedNotice
                            : copy.clubUnknownStateNotice
                    )
                }

                lifecycleStatus

                if !pendingPastReadReviews.isEmpty {
                    BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
                        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                            Label(copy.clubPastReadReviewNotice, systemImage: "checklist")
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurface)
                                .frame(maxWidth: .infinity, alignment: .leading)

                            Button(copy.clubPastReadReviewAction) {
                                isShowingPastReadReview = true
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .sm))
                        }
                    }
                    .accessibilityElement(children: .contain)
                }

                if let pastReadReviewErrorMessage {
                    BookclubNotice(text: pastReadReviewErrorMessage, isError: true)
                    Button(copy.clubPastReadReviewRetry) {
                        Task { await loadPastReadReviews() }
                    }
                    .buttonStyle(
                        BookclubButtonStyle(
                            variant: .text,
                            size: .md,
                            isLoading: isLoadingPastReadReviews
                        )
                    )
                    .disabled(isLoadingPastReadReviews)
                }

                ClubStatsStrip(
                    memberCount: activeMembers,
                    bookCount: books.count,
                    pageCount: clubPages,
                    dayCount: clubDays(since: club.createdAt),
                    copy: copy,
                    onOpenMembers: onOpenMembers,
                    onOpenBooks: { isShowingAllClubBooks = true }
                )
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.clubBooksTitle)

                if club.readingMode == ClubReadingMode.sharedReading.rawValue {
                    SharedReadingClubBooks(
                        club: club,
                        books: books,
                        readings: readings,
                        rounds: sharedReadingRounds,
                        currentRound: currentSharedReadingRound,
                        openPoll: openSharedReadingPoll,
                        store: store,
                        copy: copy,
                        canManage: canManageSharedReading,
                        canVote: canVoteInSharedReadingPoll,
                        hasLoaded: hasLoadedSharedReading,
                        isLoading: isLoadingSharedReading,
                        isSubmitting: isSubmittingSharedReading,
                        errorMessage: sharedReadingErrorMessage,
                        canAddBook: surfaceCapabilities.allowsMutation(
                            surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead
                        ),
                        onAddBook: { isShowingBookPicker = true },
                        onOpenBook: onOpenClubBook,
                        onOpenPendingParticipantSelection: { round in
                            presentPendingParticipantSelection(round)
                        },
                        onChooseManual: { showSharedReadingSetup(.manual) },
                        onChooseRandom: { showSharedReadingSetup(.random) },
                        onStartPoll: { isShowingSharedReadingPollSetup = true },
                        onVote: { poll, bookID in
                            Task { await castSharedReadingPollVote(poll: poll, bookID: bookID) }
                        },
                        onCancelPoll: { poll in
                            Task { await cancelSharedReadingPoll(poll) }
                        },
                        onRetry: { Task { await loadSharedReadingOverview() } },
                        isShowingBookDrawer: $isShowingAllClubBooks
                    )
                } else {
                    ClubBooks(
                        club: club,
                        books: books,
                        readings: readings,
                        store: store,
                        copy: copy,
                        canStartReading: club.readingMode != ClubReadingMode.sharedReading.rawValue
                            && resumingReadingID == nil
                            && surfaceCapabilities.allowsMutation(
                                surfaceCapabilities.canStartClubReading
                            ),
                        canAddBook: surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead,
                        onOpenBook: onOpenClubBook,
                        onAddBook: { isShowingBookPicker = true },
                        onStartReading: { readingSetupBook = $0 },
                        onResumeReading: { reading in
                            Task { await resumeClubReading(reading) }
                        },
                        isShowingBookDrawer: $isShowingAllClubBooks
                    )
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.clubCompetitionTitle)

                ClubCompetition(
                    books: books,
                    readings: readings,
                    memberships: memberships,
                    copy: copy
                )
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.clubMembersTitle)

                if memberships.isEmpty {
                    ClubDetailEmptyRow(glyph: "person.2", text: copy.clubNoMembers)
                } else {
                    BookclubCard(padding: 0) {
                        ForEach(Array(memberships.enumerated()), id: \.element.id) { index, membership in
                            ClubMemberRow(
                                membership: membership,
                                copy: copy,
                                isManageable: surfaceCapabilities.allowsMutation(
                                    surfaceCapabilities.canManageMembers
                                ),
                                canReport: canReportMembership(membership),
                                onSelect: { selectedMembership = membership }
                            )
                            if index < memberships.count - 1 { BookclubRowDivider() }
                        }
                    }
                }
            }

            if canViewReadingHistory {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubReadingsTitle, count: readings.count)

                    if readings.isEmpty {
                        ClubDetailEmptyRow(glyph: "book.pages", text: copy.clubNoReadings)
                    } else {
                        // One pass over the roster and the shelf, rather than a linear
                        // scan of each per row.
                        let booksByID = Dictionary(
                            books.map { ($0.id, $0) },
                            uniquingKeysWith: { first, _ in first }
                        )
                        let membersByID = Dictionary(
                            memberships.map { ($0.id, $0) },
                            uniquingKeysWith: { first, _ in first }
                        )

                        // One card with dividers, the same idiom as Members above. This
                        // was a `spacing: s1` stack of individually-backgrounded rows —
                        // near-touching mini-cards that read as neither a list nor cards.
                        BookclubCard(padding: 0) {
                            ForEach(Array(readings.enumerated()), id: \.element.id) { index, reading in
                                ClubReadingRow(
                                    reading: reading,
                                    book: booksByID[reading.clubBookId],
                                    memberName: membersByID[reading.clubMembershipId]?.user.map { user in
                                        user.isRestricted
                                            ? copy.clubMemberRestrictedFallback
                                            : user.name
                                    } ?? nil,
                                    copy: copy
                                )
                                if index < readings.count - 1 { BookclubRowDivider() }
                            }
                        }
                    }
                }
            }
        }
        .sheet(isPresented: $isShowingBookPicker) {
            ClubBookPickerView(
                clubID: clubID,
                service: service,
                searchService: bookSearchService,
                existingBookIDs: Set(books.map { $0.book.id }),
                clubBookPolicy: projection.clubBookPolicy,
                canAddClubBook: surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddClubBook),
                canAddPastRead: surfaceCapabilities.allowsMutation(surfaceCapabilities.canAddPastRead),
                onCapacityReached: {
                    await lifecycle.refresh()
                }
            ) { book in
                if let snapshot = service.adoptCreatedClubBook(book, clubID: clubID) {
                    projection.apply(snapshot)
                } else if !projection.books.contains(where: { $0.id == book.id }) {
                    projection.books.insert(book, at: 0)
                }
                toasts.show(book.typedState == .pastRead ? copy.clubBookFinishedToast : copy.clubBookAddedToast)
            }
        }
        .sheet(isPresented: $isShowingPastReadReview) {
            PastReadReviewSheet(
                reviews: pendingPastReadReviews,
                copy: copy,
                isLoading: isLoadingPastReadReviews,
                errorMessage: pastReadReviewErrorMessage,
                resolvingReviewID: resolvingPastReadReviewID,
                onRetry: { Task { await loadPastReadReviews() } },
                onResolve: { review, outcome in
                    await resolvePastReadReview(review, outcome: outcome)
                }
            )
        }
        .sheet(item: $sharedReadingSetupEntryMode) { entryMode in
            SharedReadingSetupSheet(
                books: eligibleSharedReadingBooks,
                defaultDuration: club.sharedReadingDurationDays ?? 30,
                entryMode: entryMode,
                isSubmitting: isSubmittingSharedReading
            ) { bookID, startsAt, duration in
                await createSharedReadingRound(
                    bookID: bookID,
                    startsAt: startsAt,
                    duration: duration
                )
            }
        }
        .sheet(item: $participantSelectionRound) { round in
            let viewerMembershipID = club.viewerMembership?.id
            let pendingReading = round.readings.first {
                $0.clubMembershipId == viewerMembershipID &&
                    $0.lifecycle == "pending" &&
                    $0.outcome == nil
            }
            let needsParticipantSelection = sharedReadingRoundNeedsParticipantSelection(
                round,
                viewerMembershipID: viewerMembershipID
            )
            if let reading = pendingReading, needsParticipantSelection {
                let book = books.first { $0.id == round.clubBookId }
                let deadlinePassed = sharedReadingDeadlinePassed(round)
                SharedReadingParticipantSelectionSheet(
                    book: book,
                    records: sharedReadingEligibleImportRecords(
                        round: round,
                        clubBook: book,
                        club: club,
                        store: store,
                        deadlinePassed: deadlinePassed
                    ),
                    preferredRecordID: sharedReadingPreferredImportRecordID(
                        clubBook: book,
                        store: store
                    ),
                    deadlinePassed: deadlinePassed,
                    isSubmitting: isSubmittingSharedReading,
                    errorMessage: sharedReadingErrorMessage,
                    onSelect: { selection, recordID in
                        await selectPendingClubReading(
                            reading,
                            in: round,
                            selection: selection,
                            recordID: recordID
                        )
                    },
                    onSelectionSucceeded: {
                        participantSelectionRound = nil
                    }
                )
            } else {
                EmptyView()
            }
        }
        .sheet(isPresented: $isShowingSharedReadingPollSetup) {
            SharedReadingPollSetupSheet(
                books: eligibleSharedReadingBooks,
                isSubmitting: isSubmittingSharedReading
            ) { bookIDs in
                await createSharedReadingPoll(bookIDs: bookIDs)
            }
        }
        .sheet(isPresented: $isShowingInvite) {
            ClubInviteSheet(
                clubID: clubID,
                clubName: club.name,
                service: service,
                canIssueInvitation: surfaceCapabilities.allowsMutation(surfaceCapabilities.canInvite)
            )
        }
        .sheet(isPresented: $isShowingSettings) {
            clubSettingsSheet
        }
        .sheet(isPresented: $isShowingSafetyReport, onDismiss: {
            safetyReportTarget = nil
        }) {
            if let target = safetyReportTarget {
                SafetyReportSheet(target: target, service: service.contractService)
            }
        }
        .sheet(item: $readingSetupBook) { book in
            ClubReadingSetupSheet(
                clubID: clubID,
                book: book,
                service: service,
                bookSearchService: bookSearchService,
                store: store,
                copy: copy,
                canStartReading: surfaceCapabilities.allowsMutation(
                    surfaceCapabilities.canStartClubReading
                ),
                allowsReadingImport: club.allowsReadingImport == true
            ) { reading in
                projection.readings.removeAll { $0.id == reading.id }
                projection.readings.insert(reading, at: 0)
                toasts.show(copy.clubReadingStartedToast)
                // Starting this reading changed records the club endpoint never mentions:
                // it opened one for this book and **paused** the ones behind every other
                // open club reading of the reader's. Without a reload the shelf still
                // reports them as being read, and so does every other row in this list.
                Task { await store.reload() }
            }
        }
        .sheet(item: $selectedMembership, onDismiss: {
            guard let target = pendingSafetyReportTarget else { return }
            pendingSafetyReportTarget = nil
            // Give SwiftUI one run-loop turn to finish removing the member sheet
            // before asking it to present the report sheet.
            DispatchQueue.main.async {
                safetyReportTarget = target
                isShowingSafetyReport = true
            }
        }) { membership in
            ClubMemberActionsSheet(
                clubID: clubID,
                membership: membership,
                service: service,
                copy: copy,
                isClubWritable: surfaceCapabilities.allowsMutation(
                    surfaceCapabilities.canManageMembers
                ),
                canReport: canReportMembership(membership),
                onReport: {
                    queueSafetyReport(.memberProfile(
                        clubID: clubID,
                        membershipID: membership.id
                    ))
                }
            ) { updatedMembership in
                if let updatedMembership {
                    if let index = self.memberships.firstIndex(where: { $0.id == updatedMembership.id }) {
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
        }
        .sheet(isPresented: $isShowingClose) {
            ClubCloseSheet(
                clubName: club.name,
                copy: copy,
                phase: lifecycle.phase,
                failure: lifecycle.failure,
                onConfirm: {
                    await lifecycle.confirmClose()
                },
                onRetry: {
                    await lifecycle.retry()
                },
                onCancel: {
                    lifecycle.cancel()
                    isShowingClose = false
                }
            )
        }
        .sheet(isPresented: $isShowingDelete) {
            ClubDeleteSheet(
                clubID: club.id,
                clubName: club.name,
                service: service,
                copy: copy,
                canDelete: surfaceCapabilities.allowsMutation(surfaceCapabilities.canDeleteClub),
                onDeleted: handleDeletedClub
            )
        }
        .sheet(
            isPresented: $isShowingOwnershipTransfer,
            onDismiss: { ownershipTransferCoordinator = nil }
        ) {
            if let ownershipTransferCoordinator {
                ClubOwnershipTransferView(
                    coordinator: ownershipTransferCoordinator,
                    copy: copy
                )
            } else {
                EmptyView()
            }
        }
    }

    @ViewBuilder
    private var lifecycleStatus: some View {
        if let loadError = projection.loadError, club != nil {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: loadError, tone: .error)
                    .accessibilityLabel(loadError)
                Button(copy.clubLifecycleRefresh) {
                    Task { await refreshClubDetail() }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
        }

        switch lifecycle.phase {
        case .reopening:
            BookclubNotice(
                text: copy.clubLifecycleReopening,
                tone: .info,
                leading: .progress
            )
                .accessibilityLabel(copy.clubLifecycleReopening)
        case .refreshing:
            BookclubNotice(
                text: copy.clubLifecycleRefreshing,
                tone: .info,
                leading: .progress
            )
                .accessibilityLabel(copy.clubLifecycleRefreshing)
        case .retryableFailure where lifecycle.failure == .connectivity:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubLifecycleConnectivityFailed, tone: .error)
                    .accessibilityLabel(copy.clubLifecycleConnectivityFailed)
                Button(copy.clubLifecycleRetry) {
                    Task { await lifecycle.retry() }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .md,
                        isLoading: lifecycle.isWorking
                    )
                )
            }
        case .retryableFailure where lifecycle.failure == .refresh:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubLifecycleRefreshFailed, tone: .error)
                    .accessibilityLabel(copy.clubLifecycleRefreshFailed)
                Button(copy.clubLifecycleRefresh) {
                    Task { await lifecycle.retry() }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .md,
                        isLoading: lifecycle.isWorking
                    )
                )
            }
        case .accessChanged:
            BookclubNotice(text: copy.clubLifecycleAccessChanged, tone: .error)
                .accessibilityLabel(copy.clubLifecycleAccessChanged)
        case .deterministicFailure:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.clubLifecycleFailed, tone: .error)
                    .accessibilityLabel(copy.clubLifecycleFailed)
                Button(copy.clubLifecycleRetry) {
                    Task { await lifecycle.retry() }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .text,
                        size: .md,
                        isLoading: lifecycle.isWorking
                    )
                )
            }
        default:
            EmptyView()
        }
    }
}
