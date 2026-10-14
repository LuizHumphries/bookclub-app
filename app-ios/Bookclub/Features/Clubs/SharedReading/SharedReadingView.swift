import Foundation
import SwiftUI

/// Round setup and lifecycle live on their own route so the Club detail remains a
/// scannable overview. Random suggestions are local previews; only confirmation writes.
struct SharedReadingView: View {
    let clubID: String
    let club: APIClub?
    let books: [APIClubBook]
    let store: LibraryStore
    let service: ClubService

    @State var rounds: [APISharedReadingRound] = []
    @State var isLoading = true
    @State var hasLoaded = false
    @State var hasObservedRoundResponse = false
    @State var loadGeneration: UInt64 = 0
    @State var isSubmitting = false
    @State var errorMessage: String?
    @State var showingSetup = false
    @State var editingRound: APISharedReadingRound?
    @State var participantSelectionRound: APISharedReadingRound?
    @State var immediateRoundToSelectID: String?
    @State var pendingSelectionMutationIDs: [String: String] = [:]
    @State var lastClubDataRefreshRevision: UInt64 = 0
    @State var locallyFinalizedBookDates: [String: String] = [:]
    @State var sharedReadingCompletion: SharedReadingCompletion?
    @State var celebratedRoundIDs: Set<String> = []

    @Environment(AppSettings.self) var settings
    @Environment(\.accessibilityReduceMotion) var reduceMotion

    var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var canManage: Bool {
        guard club?.state == .open,
              let membership = club?.viewerMembership,
              membership.state == "active" else {
            return false
        }
        return ClubAccess.canManage(role: membership.role)
    }

    var canSelectPendingParticipant: Bool {
        club?.state == .open && club?.viewerMembership?.state == "active"
    }

    var currentRound: APISharedReadingRound? {
        rounds.first { $0.state == .active }
            ?? rounds.first { $0.state == .scheduled }
            ?? rounds.first {
                if case .unknown = $0.state { return true }
                return false
            }
    }

    var linkedLibraryBookForCurrentRound: LibraryBook? {
        guard let round = currentRound,
              let book = displayedBooks.first(where: { $0.id == round.clubBookId }) else {
            return nil
        }

        let viewerReading = round.readings.first {
            $0.clubMembershipId == club?.viewerMembership?.id && $0.outcome == nil
        }
        guard viewerReading?.lifecycle != "pending",
              viewerReading?.lifecycle != "suspended" else {
            return nil
        }

        return store.books.first {
            ($0.book.source == book.book.source && $0.book.id == book.book.id) ||
                ($0.book.source == book.book.source &&
                    $0.book.externalId != nil &&
                    $0.book.externalId == book.book.externalId)
        }
    }

    var eligibleBooks: [APIClubBook] {
        let retainedBookIDs = Set(rounds.map(\.clubBookId))
        return displayedBooks.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    var displayedBooks: [APIClubBook] {
        books.map { book in
            guard let finalizedAt = locallyFinalizedBookDates[book.id] else { return book }
            return book.asPastRead(at: finalizedAt)
        }
    }

    var finalizedRounds: [APISharedReadingRound] {
        rounds.filter { $0.state == .finalized }
    }

    var body: some View {
        BookclubPage(
            flow: .page,
            backdrop: .literary,
            topPadding: BookclubSpace.zero,
            bottomPadding: BookclubSpace.s1
        ) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                SharedReadingHeader(title: copy.sharedReadingTitle, subtitle: copy.sharedReadingSubtitle)

                if !hasLoaded, rounds.isEmpty {
                    SharedReadingLoadingState(label: copy.sharedReadingLoading, canManage: canManage)
                } else {
                    if let errorMessage {
                        BookclubNotice(text: errorMessage, tone: .error)
                    }

                    if let currentRound {
                        roundCard(currentRound)
                    } else if errorMessage == nil {
                        SharedReadingNoRoundCard(label: copy.sharedReadingNoRound)
                    }

                    if canManage, currentRound == nil {
                        if eligibleBooks.isEmpty {
                            BookclubNotice(text: copy.sharedReadingNoEligibleBooks, tone: .info)
                        } else {
                            SharedReadingChooseAction(
                                label: copy.sharedReadingChoose,
                                isSubmitting: isSubmitting,
                                onChoose: { showingSetup = true }
                            )
                        }
                    }

                    if !finalizedRounds.isEmpty {
                        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                            BookclubSectionHeader(title: copy.sharedReadingHistory)
                            ForEach(finalizedRounds) { round in
                                historyRow(round)
                            }
                        }
                    }
                }
            }
        }
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            SharedReadingToolbar(libraryBookID: linkedLibraryBookForCurrentRound?.id, copy: copy)
        }
        .task { await load() }
        .refreshable { await load() }
        .onChange(of: store.clubDataRevision) { _, _ in
            let revision = store.clubDataRefreshRevision(for: clubID)
            guard revision != lastClubDataRefreshRevision else { return }
            lastClubDataRefreshRevision = revision

            // Club detail and the personal library have already reconciled through the
            // shared store signal. Rounds are a separate projection, so reload them
            // here while preserving the last valid rows if this follow-up fails.
            Task { @MainActor in await load() }
        }
        .onChange(of: showingSetup) { _, isPresented in
            guard !isPresented else { return }
            presentParticipantSelectionIfNeeded()
        }
        .onChange(of: rounds) { _, _ in
            presentParticipantSelectionIfNeeded()
        }
        .modifier(
            SharedReadingCompletionOverlay(
                completion: $sharedReadingCompletion,
                copy: copy,
                reduceMotion: reduceMotion
            )
        )
        .modifier(sheets)
    }

    private var sheets: SharedReadingSheets {
        SharedReadingSheets(
            showingSetup: $showingSetup,
            editingRound: $editingRound,
            participantSelectionRound: $participantSelectionRound,
            eligibleBooks: eligibleBooks,
            books: displayedBooks,
            defaultDuration: club?.sharedReadingDurationDays ?? 30,
            isSubmitting: isSubmitting,
            errorMessage: errorMessage,
            canSelectPendingParticipant: canSelectPendingParticipant,
            viewerMembershipID: club?.viewerMembership?.id,
            records: { eligibleImportRecords(for: $0, deadlinePassed: $1) },
            preferredRecordID: { preferredImportRecordID(for: $0) },
            deadlinePassed: { hasDeadlinePassed($0) },
            onCreate: { await createRound(bookID: $0, startsAt: $1, duration: $2) },
            onUpdateSchedule: { await updateSchedule($0, startsAt: $1, duration: $2) },
            onSelect: { await select($0, selection: $1, recordID: $2) }
        )
    }
}
