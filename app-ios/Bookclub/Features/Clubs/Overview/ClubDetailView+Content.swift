import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubDetailView {
    @ViewBuilder
    func detailContent(_ club: APIClub) -> some View {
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
}
