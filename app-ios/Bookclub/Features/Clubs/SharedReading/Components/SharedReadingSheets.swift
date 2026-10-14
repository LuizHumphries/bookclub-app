import Foundation
import SwiftUI

/// Setup, schedule and participant-selection sheets for the Shared Reading route.
struct SharedReadingSheets: ViewModifier {
    @Binding var showingSetup: Bool
    @Binding var editingRound: APISharedReadingRound?
    @Binding var participantSelectionRound: APISharedReadingRound?
    let eligibleBooks: [APIClubBook]
    let books: [APIClubBook]
    let defaultDuration: Int
    let isSubmitting: Bool
    let errorMessage: String?
    let canSelectPendingParticipant: Bool
    let viewerMembershipID: String?
    let records: (APISharedReadingRound, Bool) -> [APIReadingRecord]
    let preferredRecordID: (APISharedReadingRound) -> String?
    let deadlinePassed: (APISharedReadingRound) -> Bool
    let onCreate: (String, Date?, Int) async -> Bool
    let onUpdateSchedule: (APISharedReadingRound, Date, Int) async -> Bool
    let onSelect: (APIClubReading, ClubReadingSelection, String?) async -> Bool

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $showingSetup) {
                SharedReadingSetupSheet(
                    books: eligibleBooks,
                    defaultDuration: defaultDuration,
                    isSubmitting: isSubmitting
                ) { bookID, startsAt, duration in
                    await onCreate(bookID, startsAt, duration)
                }
            }
            .sheet(item: $editingRound) { round in
                SharedReadingScheduleSheet(round: round, isSubmitting: isSubmitting) { startsAt, duration in
                    await onUpdateSchedule(round, startsAt, duration)
                }
            }
            .sheet(item: $participantSelectionRound) { round in
                if canSelectPendingParticipant,
                   let reading = round.readings.first(where: {
                    $0.clubMembershipId == viewerMembershipID &&
                        $0.lifecycle == "pending" &&
                        $0.outcome == nil
                }) {
                    let book = books.first { $0.id == round.clubBookId }
                    let passed = deadlinePassed(round)
                    SharedReadingParticipantSelectionSheet(
                        book: book,
                        records: records(round, passed),
                        preferredRecordID: preferredRecordID(round),
                        deadlinePassed: passed,
                        isSubmitting: isSubmitting,
                        errorMessage: errorMessage,
                        onSelect: { selection, recordID in
                            await onSelect(reading, selection, recordID)
                        },
                        onSelectionSucceeded: {
                            participantSelectionRound = nil
                        }
                    )
                }
            }
    }
}
