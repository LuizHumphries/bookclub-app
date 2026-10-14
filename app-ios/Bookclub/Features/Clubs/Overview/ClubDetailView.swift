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

    @Environment(AppSettings.self) var settings
    /// Held by the shell, so a toast outlives the sheet that earned it — and it is fired
    /// from here, on the screen that stays, rather than from inside a sheet where the
    /// toast layer sits underneath the presentation and never appears.
    @Environment(BookclubToastCenter.self) var toasts
    @Environment(AuthService.self) var authService
    @Environment(\.dismiss) var dismiss
    @Environment(\.accessibilityReduceMotion) var reduceMotion
    @State var projection: ClubDetailProjection
    @State var lifecycle: ClubLifecycleCoordinator
    @State var isShowingBookPicker = false
    @State var isShowingInvite = false
    @State var isShowingSettings = false
    @State var isShowingDelete = false
    @State var isShowingClose = false
    @State var closeSheetPresentationPolicy = ClubCloseSheetPresentationPolicy()
    @State var hasAppeared = false
    @State var readingSetupBook: APIClubBook?
    @State var resumingReadingID: String?
    @State var selectedMembership: APIClubMembership?
    @State var isShowingOwnershipTransfer = false
    @State var ownershipTransferCoordinator: ClubOwnershipTransferCoordinator?
    @State var leaveCoordinator: ClubLeaveCoordinator?
    @State var isShowingLeave = false
    @State var didExplicitlyCancelLeave = false
    @State var sharedReadingRounds: [APISharedReadingRound] = []
    @State var sharedReadingPolls: [APISharedReadingPoll] = []
    @State var participantSelectionRound: APISharedReadingRound?
    @State var pendingSelectionMutationIDs: [String: String] = [:]
    @State var hasLoadedSharedReading = false
    @State var isLoadingSharedReading = false
    @State var isSubmittingSharedReading = false
    @State var sharedReadingErrorMessage: String?
    @State var sharedReadingLoadGeneration: UInt64 = 0
    @State var sharedReadingSetupEntryMode: SharedReadingSetupEntryMode?
    @State var isShowingSharedReadingPollSetup = false
    @State var isShowingAllClubBooks = false
    @State var isShowingSafetyReport = false
    @State var safetyReportTarget: SafetyReportTarget?
    /// A member report is queued while the member actions sheet dismisses. SwiftUI
    /// cannot present a second sheet from the first sheet's action callback reliably.
    @State var pendingSafetyReportTarget: SafetyReportTarget?
    @State var lastClubDataRefreshRevision: UInt64 = 0
    @State var pastReadReviews: [APIPastReadReview] = []
    @State var isLoadingPastReadReviews = false
    @State var pastReadReviewErrorMessage: String?
    @State var pastReadReviewLoadGeneration: UInt64 = 0
    @State var isShowingPastReadReview = false
    @State var resolvingPastReadReviewID: String?
    @State var pastReadReviewMutationIDs: [String: String] = [:]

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

    var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var club: APIClub? {
        projection.club
    }

    var memberships: [APIClubMembership] {
        projection.memberships
    }

    var membershipPolicy: ClubMembershipPolicy? {
        projection.membershipPolicy
    }

    var books: [APIClubBook] {
        projection.books
    }

    var readings: [APIClubReading] {
        projection.readings
    }

    var isSharedReadingMode: Bool {
        club?.readingMode == ClubReadingMode.sharedReading.rawValue
    }

    var canManageSharedReading: Bool {
        surfaceCapabilities.allowsMutation(surfaceCapabilities.canManageSharedReading)
    }

    var canVoteInSharedReadingPoll: Bool {
        surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading)
    }

    var currentSharedReadingRound: APISharedReadingRound? {
        sharedReadingRounds.first { $0.state == .active }
            ?? sharedReadingRounds.first { $0.state == .scheduled }
            ?? sharedReadingRounds.first {
                if case .unknown = $0.state { return true }
                return false
            }
    }

    var openSharedReadingPoll: APISharedReadingPoll? {
        sharedReadingPolls.first { $0.state == .open }
    }

    var hasInlineClubBookCollection: Bool {
        isSharedReadingMode
            ? currentSharedReadingRound != nil
            : books.filter { $0.typedState != .pastRead }.count > 1
    }

    var eligibleSharedReadingBooks: [APIClubBook] {
        let retainedBookIDs = Set(sharedReadingRounds.map(\.clubBookId))
        return books.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    var sharedReadingTaskID: String {
        "\(clubID):\(club?.readingMode ?? "loading")"
    }

    var pendingPastReadReviews: [APIPastReadReview] {
        pastReadReviews.filter(\.pendingReview)
    }

    var errorMessage: String? {
        guard club == nil else { return nil }
        switch lifecycle.phase {
        case .retryableFailure, .deterministicFailure, .accessChanged, .notFound:
            return copy.clubLoadFailed
        default:
            return nil
        }
    }

    @ViewBuilder
    var clubSettingsSheet: some View {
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

    var surfaceCapabilities: ClubDetailSurfaceCapabilities {
        ClubDetailSurfaceCapabilities.resolve(
            club: club,
            memberships: memberships,
            clubBookPolicy: projection.clubBookPolicy,
            isRefreshing: lifecycle.phase == .refreshing
                || ownershipTransferCoordinator?.isRefreshing == true
        )
    }

    var ownershipTransferSnapshot: ClubSnapshot? {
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

    var canViewReadingHistory: Bool {
        ClubAccess.canViewReadingHistory(role: club?.viewerMembership?.role)
    }

    /// Issuing an invitation does not reserve a membership seat. Both visible
    /// issue entry points use this one capability; acceptance remains
    /// server-authoritative for capacity and policy errors.
    var canIssueInvitation: Bool {
        surfaceCapabilities.canInvite
    }

}
