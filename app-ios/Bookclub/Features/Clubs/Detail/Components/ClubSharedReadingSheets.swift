import SwiftUI

/// The sheets of the shared-reading flow on the club detail: choose a book for a new
/// round, pick how the viewer joins a round, and set up a poll.
struct ClubSharedReadingSheets: ViewModifier {
    let club: APIClub
    let books: [APIClubBook]
    let eligibleBooks: [APIClubBook]
    let store: LibraryStore
    let isSubmitting: Bool
    let errorMessage: String?
    @Binding var setupEntryMode: SharedReadingSetupEntryMode?
    @Binding var participantSelectionRound: APISharedReadingRound?
    @Binding var isShowingPollSetup: Bool
    let onCreateRound: (String, Date?, Int) async -> Bool
    let onSelectParticipation: (APIClubReading, APISharedReadingRound, ClubReadingSelection, String?) async -> Bool
    let onCreatePoll: ([String]) async -> Bool

    func body(content: Content) -> some View {
        content
            .sheet(item: $setupEntryMode) { entryMode in
                SharedReadingSetupSheet(
                    books: eligibleBooks,
                    defaultDuration: club.sharedReadingDurationDays ?? 30,
                    entryMode: entryMode,
                    isSubmitting: isSubmitting,
                    onConfirm: onCreateRound
                )
            }
            .sheet(item: $participantSelectionRound) { round in
                participantSelection(round)
            }
            .sheet(isPresented: $isShowingPollSetup) {
                SharedReadingPollSetupSheet(
                    books: eligibleBooks,
                    isSubmitting: isSubmitting,
                    onConfirm: onCreatePoll
                )
            }
    }

    @ViewBuilder
    private func participantSelection(_ round: APISharedReadingRound) -> some View {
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
                isSubmitting: isSubmitting,
                errorMessage: errorMessage,
                onSelect: { selection, recordID in
                    await onSelectParticipation(reading, round, selection, recordID)
                },
                onSelectionSucceeded: {
                    participantSelectionRound = nil
                }
            )
        } else {
            EmptyView()
        }
    }
}

extension View {
    func clubSharedReadingSheets(_ sheets: ClubSharedReadingSheets) -> some View {
        modifier(sheets)
    }
}
