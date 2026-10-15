import Foundation
import SwiftUI

/// Wires the current round and host actions into the stateless Shared Reading components.
struct SharedReadingCurrentRound: View {
    let model: SharedReadingModel
    let round: APISharedReadingRound
    let copy: BookclubCopy

    var body: some View {
        let book = model.displayedBooks.first { $0.id == round.clubBookId }
        let viewerReading = round.readings.first {
            $0.clubMembershipId == model.club?.viewerMembership?.id && $0.outcome == nil
        }

        SharedReadingRoundCard(
            state: round.state,
            title: book?.book.title ?? copy.sharedReadingBookFallback,
            deadlineText: copy.sharedReadingDeadline(model.formattedDate(round.deadlineAt)),
            copy: copy
        ) {
            if model.canManage {
                SharedReadingRoundActions(
                    state: round.state,
                    canStart: sharedReadingRoundCanStart(round),
                    isSubmitting: model.isSubmitting,
                    copy: copy,
                    onEditSchedule: { model.editingRound = round },
                    onStart: { Task { await model.perform(.start, on: round) } },
                    onCancel: { Task { await model.cancel(round) } },
                    onExtend: { days in Task { await model.extend(round, days: days) } },
                    onFinalize: { Task { await model.perform(.finalize, on: round) } }
                )
            }

            if model.canSelectPendingParticipant, round.state == .active, let viewerReading {
                switch viewerReading.lifecycle {
                case "pending":
                    let deadlinePassed = model.hasDeadlinePassed(round)
                    SharedReadingParticipantSelectionOptions(
                        records: model.eligibleImportRecords(for: round, deadlinePassed: deadlinePassed),
                        preferredRecordID: model.preferredImportRecordID(for: round),
                        deadlinePassed: deadlinePassed,
                        isSubmitting: model.isSubmitting,
                        errorMessage: model.errorMessage,
                        copy: copy,
                        onSelect: { selection, recordID in
                            await model.select(viewerReading, selection: selection, recordID: recordID)
                        }
                    )
                case "suspended":
                    BookclubNotice(text: copy.sharedReadingSuspended, tone: .info)
                default:
                    EmptyView()
                }
            }
        }
    }
}
