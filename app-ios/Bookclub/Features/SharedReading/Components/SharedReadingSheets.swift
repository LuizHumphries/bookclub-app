import Foundation
import SwiftUI

/// Setup, schedule and participant-selection sheets for the Shared Reading route.
struct SharedReadingSheets: ViewModifier {
    @Bindable var model: SharedReadingModel

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $model.showingSetup) {
                SharedReadingSetupSheet(
                    books: model.eligibleBooks,
                    defaultDuration: model.club?.sharedReadingDurationDays ?? 30,
                    isSubmitting: model.isSubmitting
                ) { bookID, startsAt, duration in
                    await model.createRound(bookID: bookID, startsAt: startsAt, duration: duration)
                }
            }
            .sheet(item: $model.editingRound) { round in
                SharedReadingScheduleSheet(round: round, isSubmitting: model.isSubmitting) { startsAt, duration in
                    await model.updateSchedule(round, startsAt: startsAt, duration: duration)
                }
            }
            .sheet(item: $model.participantSelectionRound) { round in
                if model.canSelectPendingParticipant,
                   let reading = round.readings.first(where: {
                    $0.clubMembershipId == model.club?.viewerMembership?.id &&
                        $0.lifecycle == "pending" &&
                        $0.outcome == nil
                }) {
                    let book = model.displayedBooks.first { $0.id == round.clubBookId }
                    let passed = model.hasDeadlinePassed(round)
                    SharedReadingParticipantSelectionSheet(
                        book: book,
                        records: model.eligibleImportRecords(for: round, deadlinePassed: passed),
                        preferredRecordID: model.preferredImportRecordID(for: round),
                        deadlinePassed: passed,
                        isSubmitting: model.isSubmitting,
                        errorMessage: model.errorMessage,
                        onSelect: { selection, recordID in
                            await model.select(reading, selection: selection, recordID: recordID)
                        },
                        onSelectionSucceeded: {
                            model.participantSelectionRound = nil
                        }
                    )
                }
            }
    }
}
