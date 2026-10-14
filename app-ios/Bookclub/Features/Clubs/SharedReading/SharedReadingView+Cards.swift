import Foundation
import SwiftUI

extension SharedReadingView {
    func roundCard(_ round: APISharedReadingRound) -> some View {
        let book = displayedBooks.first { $0.id == round.clubBookId }
        let viewerReading = round.readings.first {
            $0.clubMembershipId == club?.viewerMembership?.id && $0.outcome == nil
        }

        return BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                let roundStatus: (label: String, systemImage: String) = switch round.state {
                case .active: (copy.sharedReadingNow, "book.fill")
                case .scheduled: (copy.sharedReadingStartsSoon, "calendar")
                case .finalized, .unknown:
                    (copy.sharedReadingStateUnavailable, "questionmark.circle")
                }
                Label(roundStatus.label, systemImage: roundStatus.systemImage)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.primary)

                Text(book?.book.title ?? copy.sharedReadingBookFallback)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.sharedReadingDeadline(formattedDate(round.deadlineAt)))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                if canManage {
                    roundManagerActions(round)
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
        .frame(maxWidth: .infinity, alignment: .center)
    }

    @ViewBuilder
    func roundManagerActions(_ round: APISharedReadingRound) -> some View {
        if round.state == .scheduled {
            ViewThatFits(in: .horizontal) {
                HStack(spacing: BookclubSpace.stackSm) {
                    scheduledRoundActions(round)
                }
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    scheduledRoundActions(round)
                }
            }
        } else if round.state == .active {
            HStack(spacing: BookclubSpace.stackSm) {
                Menu {
                    ForEach([7, 14, 30], id: \.self) { days in
                        Button(copy.sharedReadingExtendDays(days)) {
                            Task { await extend(round, days: days) }
                        }
                    }
                } label: {
                    Label(copy.sharedReadingExtend, systemImage: "calendar.badge.plus")
                }
                .buttonStyle(.bordered)
                .disabled(isSubmitting)

                Button(copy.sharedReadingFinalize) {
                    Task { await perform(.finalize, on: round) }
                }
                .buttonStyle(.bordered)
                .disabled(isSubmitting)
            }
        }
    }

    @ViewBuilder
    func scheduledRoundActions(_ round: APISharedReadingRound) -> some View {
        Button(copy.sharedReadingEditSchedule) {
            editingRound = round
        }
        .buttonStyle(.bordered)
        .disabled(isSubmitting)

        if sharedReadingRoundCanStart(round) {
            Button(copy.sharedReadingStartNow) {
                Task { await perform(.start, on: round) }
            }
            .buttonStyle(.bordered)
            .disabled(isSubmitting)
        }

        Button(copy.sharedReadingCancelRound, role: .destructive) {
            Task { await cancel(round) }
        }
        .buttonStyle(.bordered)
        .disabled(isSubmitting)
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
        let title = displayedBooks.first { $0.id == round.clubBookId }?.book.title
            ?? copy.sharedReadingBookFallback
        let finishedAt = round.finalizedAt ?? round.deadlineAt

        return BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(spacing: BookclubSpace.stackMd) {
                Image(systemName: "checkmark.circle")
                    .foregroundStyle(BookclubColor.primary)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(title)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingFinished(formattedDate(finishedAt)))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Spacer(minLength: 0)
            }
        }
    }

    func eligibleImportRecords(
        for round: APISharedReadingRound,
        deadlinePassed: Bool
    ) -> [APIReadingRecord] {
        sharedReadingEligibleImportRecords(
            round: round,
            clubBook: displayedBooks.first { $0.id == round.clubBookId },
            club: club,
            store: store,
            deadlinePassed: deadlinePassed
        )
    }

    func preferredImportRecordID(for round: APISharedReadingRound) -> String? {
        sharedReadingPreferredImportRecordID(
            clubBook: displayedBooks.first { $0.id == round.clubBookId },
            store: store
        )
    }

    func hasDeadlinePassed(_ round: APISharedReadingRound) -> Bool {
        sharedReadingDeadlinePassed(round)
    }

    func readingStatusLabel(_ status: ReadingStatus) -> String {
        switch status {
        case .reading: copy.bookStatusReading
        case .paused: copy.bookStatusPaused
        case .completed: copy.clubReadingFinished
        case .abandoned, .unknown: copy.clubReadingUnavailable
        }
    }

    func formattedDate(_ value: String) -> String {
        guard let date = APITimestamp.parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = settings.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }
}
