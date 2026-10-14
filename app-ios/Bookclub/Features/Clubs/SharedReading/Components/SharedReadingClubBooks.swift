import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct SharedReadingClubBooks: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let rounds: [APISharedReadingRound]
    let currentRound: APISharedReadingRound?
    let openPoll: APISharedReadingPoll?
    let store: LibraryStore
    let copy: BookclubCopy
    let canManage: Bool
    let canVote: Bool
    let hasLoaded: Bool
    let isLoading: Bool
    let isSubmitting: Bool
    let errorMessage: String?
    let canAddBook: Bool
    let onAddBook: () -> Void
    let onOpenBook: (String) -> Void
    let onOpenPendingParticipantSelection: (APISharedReadingRound) -> Void
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void
    let onVote: (APISharedReadingPoll, String) -> Void
    let onCancelPoll: (APISharedReadingPoll) -> Void
    let onRetry: () -> Void

    @Binding var isShowingBookDrawer: Bool
    @State private var pendingOpenBookID: String?

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
        }
    }

    private var eligibleBooks: [APIClubBook] {
        let retainedBookIDs = Set(rounds.map(\.clubBookId))
        return books.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    private var viewerStatuses: [String: ReadingStatus] {
        var byBookID: [String: ReadingStatus] = [:]
        var byExternalID: [String: ReadingStatus] = [:]
        for entry in store.books {
            guard let status = entry.status else { continue }
            byBookID[entry.book.id] = status
            if let external = entry.book.externalId, !external.isEmpty {
                byExternalID[external] = status
            }
        }

        var result: [String: ReadingStatus] = [:]
        for book in books {
            if let status = byBookID[book.book.id] {
                result[book.id] = status
            } else if let external = book.book.externalId,
                      let status = byExternalID[external] {
                result[book.id] = status
            }
        }
        return result
    }

    private var activeReaderCounts: [String: Int] {
        var counts: [String: Int] = [:]
        for reading in latestOpenClubReadingsByMembership(readings).values {
            counts[reading.clubBookId, default: 0] += 1
        }
        return counts
    }

    private var viewerHasPendingSelection: Bool {
        guard canVote, let currentRound else { return false }
        return sharedReadingRoundNeedsParticipantSelection(
            currentRound,
            viewerMembershipID: club.viewerMembership?.id
        )
    }

    private var leadingBookID: String? {
        activeReaderCounts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
        }?.key
    }

    private var presentation: SharedReadingClubBooksPresentation {
        SharedReadingClubBooksPresentation.resolve(
            rounds: rounds,
            polls: openPoll.map { [$0] } ?? [],
            canManage: canManage,
            hasLoaded: hasLoaded,
            isLoading: isLoading,
            hasError: errorMessage != nil
        )
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if let errorMessage, presentation != .unavailable {
                BookclubNotice(text: errorMessage, tone: .error)
            }

            switch presentation {
            case .loading:
                SharedReadingBooksLoadingCard(label: copy.sharedReadingLoading)

            case let .selected(roundID, clubBookID):
                if let round = currentRound, round.id == roundID {
                    SharedReadingSelectedBookCard(
                        round: round,
                        book: books.first { $0.id == clubBookID },
                        totalBookCount: orderedBooks.count,
                        copy: copy,
                        showsPendingParticipantAction: viewerHasPendingSelection,
                        onOpenBook: onOpenBook,
                        onOpenPendingParticipantSelection: {
                            onOpenPendingParticipantSelection(round)
                        },
                        onViewBooks: { isShowingBookDrawer = true }
                    )
                    if canManage,
                       (round.state == .active || round.state == .scheduled) {
                        NavigationLink(value: AppRoute.sharedReading(club.id)) {
                            Label(copy.sharedReadingManage, systemImage: "slider.horizontal.3")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                        .accessibilityHint(copy.sharedReadingManageHint)
                    }
                    if let openPoll {
                        SharedReadingPollCard(
                            poll: openPoll,
                            books: books,
                            copy: copy,
                            canManage: canManage,
                            canVote: canVote,
                            isSubmitting: isSubmitting,
                            onChooseManual: onChooseManual,
                            onVote: onVote,
                            onCancel: onCancelPoll
                        )
                    }
                } else {
                    unavailableState
                }

            case let .voting(pollID):
                if let openPoll, openPoll.id == pollID {
                    SharedReadingPollCard(
                        poll: openPoll,
                        books: books,
                        copy: copy,
                        canManage: canManage,
                        canVote: canVote,
                        isSubmitting: isSubmitting,
                        onChooseManual: onChooseManual,
                        onVote: onVote,
                        onCancel: onCancelPoll
                    )
                } else {
                    unavailableState
                }

            case .managerSelection:
                if eligibleBooks.isEmpty {
                    SharedReadingSelectBookCard(
                        copy: copy,
                        canAddBook: canAddBook,
                        isSubmitting: isSubmitting,
                        onAddBook: onAddBook
                    )
                } else {
                    SharedReadingManagerSelectionCard(
                        eligibleBookCount: eligibleBooks.count,
                        copy: copy,
                        isSubmitting: isSubmitting,
                        onChooseManual: onChooseManual,
                        onChooseRandom: onChooseRandom,
                        onStartPoll: onStartPoll
                    )
                }

            case .memberWaiting:
                SharedReadingWaitingCard(copy: copy)

            case .unavailable:
                unavailableState
            }
        }
        .onChange(of: club.id) { _, _ in
            isShowingBookDrawer = false
            pendingOpenBookID = nil
        }
        .sheet(isPresented: $isShowingBookDrawer, onDismiss: completePendingDrawerAction) {
            ClubBooksDrawer(title: copy.clubBooksTitle, closeLabel: copy.closeAction) {
                ClubBookCollectionDrawerContent(
                    club: club,
                    books: books,
                    readings: readings,
                    store: store,
                    copy: copy,
                    canStartReading: false,
                    onOpenBook: { bookID in
                        pendingOpenBookID = bookID
                        isShowingBookDrawer = false
                    },
                    onStartReading: { _ in },
                    onResumeReading: { _ in }
                )
            }
        }
    }

    @ViewBuilder
    private var unavailableState: some View {
        BookclubNotice(
            text: errorMessage ?? copy.sharedReadingStateUnavailable,
            tone: .error
        )
        Button(copy.clubRetry, action: onRetry)
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
    }

    private func completePendingDrawerAction() {
        guard let bookID = pendingOpenBookID else { return }
        pendingOpenBookID = nil
        onOpenBook(bookID)
    }

    private func bookRank(_ book: APIClubBook) -> Int {
        switch book.typedState {
        case .available: return 0
        case .archived: return 2
        case .pastRead: return 3
        case .unknown: return 1
        }
    }
}
