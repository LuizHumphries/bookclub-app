import SwiftUI

/// Composition only: every visual unit is a component in `Components/`, every sheet
/// group a modifier there, and every state change a method in `+Observers` / `+Actions`.
extension ClubDetailView {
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

    @ViewBuilder
    private func clubBooks(_ club: APIClub) -> some View {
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
                canStartReading: resumingReadingID == nil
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
