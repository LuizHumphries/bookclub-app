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
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.sharedReadingTitle)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingSubtitle)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                if !hasLoaded, rounds.isEmpty {
                    SharedReadingLoadingState(label: copy.sharedReadingLoading, canManage: canManage)
                } else {
                    if let errorMessage {
                        BookclubNotice(text: errorMessage, tone: .error)
                    }

                    if let currentRound {
                        roundCard(currentRound)
                    } else if errorMessage == nil {
                        BookclubCard(padding: BookclubSpace.cardPadding) {
                            Label(copy.sharedReadingNoRound, systemImage: "books.vertical")
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                    }

                    if canManage, currentRound == nil {
                        if eligibleBooks.isEmpty {
                            BookclubNotice(text: copy.sharedReadingNoEligibleBooks, tone: .info)
                        } else {
                            Button { showingSetup = true } label: {
                                Label(copy.sharedReadingChoose, systemImage: "shuffle")
                                    .frame(maxWidth: .infinity)
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                            .disabled(isSubmitting)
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
            if let localBook = linkedLibraryBookForCurrentRound {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink(value: AppRoute.book(localBook.id)) {
                        Image(systemName: "books.vertical")
                            .bookclubIcon(BookclubIcon.md)
                    }
                    .accessibilityLabel(copy.clubVaultOpenLibrary)
                    .accessibilityHint(copy.clubOpenBookHint)
                }
            }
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
        .overlay {
            if let sharedReadingCompletion {
                SharedReadingCompletionCelebration(
                    completion: sharedReadingCompletion,
                    copy: copy,
                    onDismiss: {
                        withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                            self.sharedReadingCompletion = nil
                        }
                    }
                )
                .transition(.opacity)
            }
        }
        .animation(
            reduceMotion ? nil : BookclubMotion.standard,
            value: sharedReadingCompletion != nil
        )
        .sheet(isPresented: $showingSetup) {
            SharedReadingSetupSheet(
                books: eligibleBooks,
                defaultDuration: club?.sharedReadingDurationDays ?? 30,
                isSubmitting: isSubmitting
            ) { bookID, startsAt, duration in
                await createRound(bookID: bookID, startsAt: startsAt, duration: duration)
            }
        }
        .sheet(item: $editingRound) { round in
            SharedReadingScheduleSheet(round: round, isSubmitting: isSubmitting) { startsAt, duration in
                await updateSchedule(round, startsAt: startsAt, duration: duration)
            }
        }
        .sheet(item: $participantSelectionRound) { round in
            if canSelectPendingParticipant,
               let reading = round.readings.first(where: {
                $0.clubMembershipId == club?.viewerMembership?.id &&
                    $0.lifecycle == "pending" &&
                    $0.outcome == nil
            }) {
                let book = displayedBooks.first { $0.id == round.clubBookId }
                SharedReadingParticipantSelectionSheet(
                    book: book,
                    records: eligibleImportRecords(
                        for: round,
                        deadlinePassed: hasDeadlinePassed(round)
                    ),
                    preferredRecordID: preferredImportRecordID(for: round),
                    deadlinePassed: hasDeadlinePassed(round),
                    isSubmitting: isSubmitting,
                    errorMessage: errorMessage,
                    onSelect: { selection, recordID in
                        await select(reading, selection: selection, recordID: recordID)
                    },
                    onSelectionSucceeded: {
                        participantSelectionRound = nil
                    }
                )
            }
        }
    }
}
