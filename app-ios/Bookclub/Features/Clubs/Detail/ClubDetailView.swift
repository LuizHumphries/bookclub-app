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
                    ClubDetailErrorState(
                        copy: copy,
                        message: errorMessage,
                        isRetrying: lifecycle.phase == .refreshing,
                        onRetry: { Task { await lifecycle.refresh() } }
                    )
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
        .toolbar { topBar }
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
            ClubDetailFloatingActions(
                copy: copy,
                capabilities: surfaceCapabilities,
                onInvite: { isShowingInvite = true },
                onAddBook: { isShowingBookPicker = true }
            )
        }
        .onAppear { handleAppear() }
        .onChange(of: isShowingPastReadReview) { wasPresented, isPresented in
            guard wasPresented, !isPresented else { return }
            Task { await loadPastReadReviews() }
        }
        .onChange(of: projection.lifecycleEventRevision) { _, _ in handleLifecycleEvent() }
        .onChange(of: lifecycle.phase) { _, phase in handleLifecyclePhase(phase) }
        .onChange(of: store.clubDataRevision) { _, _ in handleClubDataRevisionChange() }
        .onChange(of: sharedReadingRounds) { _, rounds in handleSharedReadingRoundsChange(rounds) }
        .onChange(of: isShowingClose) { _, isPresented in handleCloseSheetPresentation(isPresented) }
        .onChange(of: leaveCoordinator?.phase) { _, phase in handleLeavePhase(phase) }
        .onChange(of: isShowingLeave) { _, isPresented in
            guard !isPresented else { return }
            handleLeaveSheetDismissed()
        }
        .modifier(
            ClubLeaveSheetModifier(
                club: club,
                copy: copy,
                coordinator: leaveCoordinator,
                isPresented: $isShowingLeave,
                onDismiss: { handleLeaveSheetDismissed() },
                onCancel: {
                    didExplicitlyCancelLeave = true
                    leaveCoordinator?.cancel()
                    isShowingLeave = false
                    leaveCoordinator = nil
                }
            )
        )
    }

    var topBar: ClubDetailTopBar {
        ClubDetailTopBar(
            clubID: clubID,
            hasClub: club != nil,
            copy: copy,
            capabilities: surfaceCapabilities,
            hasInlineBookCollection: hasInlineClubBookCollection,
            isSharedReadingMode: isSharedReadingMode,
            isRefreshing: lifecycle.phase == .refreshing,
            isLifecycleWorking: lifecycle.isWorking,
            canStartLeave: canStartLeave,
            isOwnershipTransferRefreshing: ownershipTransferCoordinator?.isRefreshing == true,
            isLeaveBlockingClubMutations: leaveCoordinator?.isBlockingClubMutations == true,
            onViewAllBooks: { isShowingAllClubBooks = true },
            onInvite: { isShowingInvite = true },
            onReportClub: {
                safetyReportTarget = .clubDetails(clubID: clubID)
                isShowingSafetyReport = true
            },
            onAddBook: { isShowingBookPicker = true },
            onTransferOwnership: { beginOwnershipTransfer() },
            onLeave: { beginLeaveConfirmation() },
            onOpenSettings: { isShowingSettings = true },
            onReopen: { Task { await lifecycle.reopen() } },
            onClose: {
                lifecycle.requestCloseConfirmation()
                isShowingClose = lifecycle.phase == .confirmingClose
            },
            onDelete: { isShowingDelete = true }
        )
    }

    func detailContent(_ club: APIClub) -> some View {
        let activeMembers = memberships.lazy.filter { $0.state == "active" }.count

        return VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            ClubDetailHeader(
                club: club,
                copy: copy,
                memberCount: activeMembers,
                bookCount: books.count,
                pageCount: ClubStatistics.pages(in: readings),
                dayCount: ClubStatistics.days(since: club.createdAt),
                hasPendingPastReadReviews: !pendingPastReadReviews.isEmpty,
                pastReadReviewError: pastReadReviewErrorMessage,
                isLoadingPastReadReviews: isLoadingPastReadReviews,
                onReviewPastReads: { isShowingPastReadReview = true },
                onRetryPastReadReviews: { Task { await loadPastReadReviews() } },
                onOpenMembers: onOpenMembers,
                onOpenBooks: { isShowingAllClubBooks = true },
                status: {
                    ClubLifecycleStatus(
                        copy: copy,
                        loadError: club == nil ? nil : projection.loadError,
                        phase: lifecycle.phase,
                        failure: lifecycle.failure,
                        isWorking: lifecycle.isWorking,
                        onRefreshDetail: { Task { await refreshClubDetail() } },
                        onRetry: { Task { await lifecycle.retry() } }
                    )
                }
            )

            ClubDetailSection(title: copy.clubBooksTitle) {
                clubBooks(club)
            }

            ClubDetailSection(title: copy.clubCompetitionTitle) {
                ClubCompetition(
                    books: books,
                    readings: readings,
                    memberships: memberships,
                    copy: copy
                )
            }

            ClubMembersSection(
                memberships: memberships,
                copy: copy,
                isManageable: surfaceCapabilities.allowsMutation(
                    surfaceCapabilities.canManageMembers
                ),
                canReport: { canReportMembership($0) },
                onSelect: { selectedMembership = $0 }
            )

            if canViewReadingHistory {
                ClubReadingsSection(
                    readings: readings,
                    books: books,
                    memberships: memberships,
                    copy: copy
                )
            }
        }
        .modifier(bookSheets)
        .modifier(sharedReadingSheets(club))
        .modifier(memberSheets)
        .modifier(managementSheets(club))
    }

    private func clubBooks(_ club: APIClub) -> some View {
        let sharedAddBook = surfaceCapabilities.allowsMutation(
            surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead
        )
        let isShared = club.readingMode == ClubReadingMode.sharedReading.rawValue
        return ClubDetailBooksSection(
            club: club,
            books: books,
            readings: readings,
            rounds: sharedReadingRounds,
            currentRound: currentSharedReadingRound,
            openPoll: openSharedReadingPoll,
            store: store,
            copy: copy,
            canAddBook: isShared
                ? sharedAddBook
                : surfaceCapabilities.canAddClubBook || surfaceCapabilities.canAddPastRead,
            canStartReading: resumingReadingID == nil
                && surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
            canManageSharedReading: canManageSharedReading,
            canVoteInPoll: canVoteInSharedReadingPoll,
            hasLoadedSharedReading: hasLoadedSharedReading,
            isLoadingSharedReading: isLoadingSharedReading,
            isSubmittingSharedReading: isSubmittingSharedReading,
            sharedReadingErrorMessage: sharedReadingErrorMessage,
            onAddBook: { isShowingBookPicker = true },
            onOpenBook: onOpenClubBook,
            onStartReading: { readingSetupBook = $0 },
            onResumeReading: { reading in
                Task { await resumeClubReading(reading) }
            },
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
            onRetrySharedReading: { Task { await loadSharedReadingOverview() } },
            isShowingBookDrawer: $isShowingAllClubBooks
        )
    }

    private var bookSheets: ClubBookSheets {
        ClubBookSheets(
            clubID: clubID,
            service: service,
            bookSearchService: bookSearchService,
            store: store,
            copy: copy,
            books: books,
            clubBookPolicy: projection.clubBookPolicy,
            capabilities: surfaceCapabilities,
            allowsReadingImport: club?.allowsReadingImport == true,
            pendingPastReadReviews: pendingPastReadReviews,
            isLoadingPastReadReviews: isLoadingPastReadReviews,
            pastReadReviewError: pastReadReviewErrorMessage,
            resolvingPastReadReviewID: resolvingPastReadReviewID,
            isShowingBookPicker: $isShowingBookPicker,
            isShowingPastReadReview: $isShowingPastReadReview,
            readingSetupBook: $readingSetupBook,
            onCapacityReached: { await lifecycle.refresh() },
            onBookAdded: { adoptCreatedBook($0) },
            onRetryPastReadReviews: { Task { await loadPastReadReviews() } },
            onResolvePastReadReview: { review, outcome in
                await resolvePastReadReview(review, outcome: outcome)
            },
            onReadingStarted: { adoptStartedReading($0) }
        )
    }

    private func sharedReadingSheets(_ club: APIClub) -> ClubSharedReadingSheets {
        ClubSharedReadingSheets(
            club: club,
            books: books,
            eligibleBooks: eligibleSharedReadingBooks,
            store: store,
            isSubmitting: isSubmittingSharedReading,
            errorMessage: sharedReadingErrorMessage,
            setupEntryMode: $sharedReadingSetupEntryMode,
            participantSelectionRound: $participantSelectionRound,
            isShowingPollSetup: $isShowingSharedReadingPollSetup,
            onCreateRound: { bookID, startsAt, duration in
                await createSharedReadingRound(
                    bookID: bookID,
                    startsAt: startsAt,
                    duration: duration
                )
            },
            onSelectParticipation: { reading, round, selection, recordID in
                await selectPendingClubReading(
                    reading,
                    in: round,
                    selection: selection,
                    recordID: recordID
                )
            },
            onCreatePoll: { bookIDs in
                await createSharedReadingPoll(bookIDs: bookIDs)
            }
        )
    }

    private var memberSheets: ClubMemberSheets {
        ClubMemberSheets(
            clubID: clubID,
            service: service,
            copy: copy,
            isClubWritable: surfaceCapabilities.allowsMutation(
                surfaceCapabilities.canManageMembers
            ),
            selectedMembership: $selectedMembership,
            isShowingSafetyReport: $isShowingSafetyReport,
            safetyReportTarget: $safetyReportTarget,
            pendingSafetyReportTarget: $pendingSafetyReportTarget,
            canReport: { canReportMembership($0) },
            onReport: { membership in
                queueSafetyReport(.memberProfile(
                    clubID: clubID,
                    membershipID: membership.id
                ))
            },
            onMemberChanged: { membership, updated in
                applyMemberChange(from: membership, to: updated)
            }
        )
    }

    private func managementSheets(_ club: APIClub) -> ClubManagementSheets {
        ClubManagementSheets(
            club: club,
            service: service,
            copy: copy,
            capabilities: surfaceCapabilities,
            lifecycle: lifecycle,
            ownershipTransferCoordinator: ownershipTransferCoordinator,
            isShowingInvite: $isShowingInvite,
            isShowingSettings: $isShowingSettings,
            isShowingClose: $isShowingClose,
            isShowingDelete: $isShowingDelete,
            isShowingOwnershipTransfer: $isShowingOwnershipTransfer,
            onSettingsSaved: { applySavedSettings($0) },
            onInvitationsClubUpdated: { applyInvitationsClubUpdate($0) },
            onClubDeleted: { handleDeletedClub() },
            onOwnershipTransferDismissed: { ownershipTransferCoordinator = nil }
        )
    }
}
