import Foundation
import SwiftUI

/// Wires round data and host actions into the stateless Shared Reading components.
extension SharedReadingView {
    func roundCard(_ round: APISharedReadingRound) -> some View {
        let book = displayedBooks.first { $0.id == round.clubBookId }
        let viewerReading = round.readings.first {
            $0.clubMembershipId == club?.viewerMembership?.id && $0.outcome == nil
        }

        return SharedReadingRoundCard(
            state: round.state,
            title: book?.book.title ?? copy.sharedReadingBookFallback,
            deadlineText: copy.sharedReadingDeadline(formattedDate(round.deadlineAt)),
            copy: copy
        ) {
            if canManage {
                SharedReadingRoundActions(
                    state: round.state,
                    canStart: sharedReadingRoundCanStart(round),
                    isSubmitting: isSubmitting,
                    copy: copy,
                    onEditSchedule: { editingRound = round },
                    onStart: { Task { await perform(.start, on: round) } },
                    onCancel: { Task { await cancel(round) } },
                    onExtend: { days in Task { await extend(round, days: days) } },
                    onFinalize: { Task { await perform(.finalize, on: round) } }
                )
            }

            if canSelectPendingParticipant, round.state == .active, let viewerReading {
                switch viewerReading.lifecycle {
                case "pending":
                    pendingSelection(viewerReading, round: round)
                case "suspended":
                    BookclubNotice(text: copy.sharedReadingSuspended, tone: .info)
                default:
                    EmptyView()
                }
            }
        }
    }

    @ViewBuilder
    func pendingSelection(_ reading: APIClubReading, round: APISharedReadingRound) -> some View {
        let deadlinePassed = hasDeadlinePassed(round)
        let imports = eligibleImportRecords(for: round, deadlinePassed: deadlinePassed)

        SharedReadingParticipantSelectionOptions(
            records: imports,
            preferredRecordID: preferredImportRecordID(for: round),
            deadlinePassed: deadlinePassed,
            isSubmitting: isSubmitting,
            errorMessage: errorMessage,
            copy: copy,
            onSelect: { selection, recordID in
                await select(reading, selection: selection, recordID: recordID)
            }
        )
    }

    func historyRow(_ round: APISharedReadingRound) -> some View {
        SharedReadingHistoryRow(
            title: displayedBooks.first { $0.id == round.clubBookId }?.book.title
                ?? copy.sharedReadingBookFallback,
            finishedText: copy.sharedReadingFinished(formattedDate(round.finalizedAt ?? round.deadlineAt))
        )
    }
}
