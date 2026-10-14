import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubDetailView {
    func showSharedReadingSetup(_ mode: SharedReadingSetupEntryMode) {
        guard canManageSharedReading, !isSubmittingSharedReading else { return }
        sharedReadingSetupEntryMode = mode
    }

    func createSharedReadingRound(
        bookID: String,
        startsAt: Date?,
        duration: Int
    ) async -> Bool {
        guard canManageSharedReading,
              !isSubmittingSharedReading,
              eligibleSharedReadingBooks.contains(where: { $0.id == bookID }) else {
            return false
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            let round = try await service.command("createSharedReadingRound:\(clubID)") {
                try await service.contractService.createSharedReadingRound(
                    clubID: clubID,
                    clubBookID: bookID,
                    startsAt: startsAt.map { ISO8601DateFormatter().string(from: $0) },
                    durationDays: duration,
                    clientMutationID: mutationID
                )
            }
            guard round.clubId == clubID, round.clubBookId == bookID else {
                throw ClubServiceError.unavailable
            }

            sharedReadingRounds.removeAll { $0.id == round.id }
            sharedReadingRounds.insert(round, at: 0)
            sharedReadingPolls.removeAll { $0.state == .open }
            sharedReadingErrorMessage = nil
            _ = await store.reload()
            toasts.show(copy.sharedReadingBookSelected)
            return true
        } catch is CancellationError {
            return false
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingSelectFailed)
            return false
        }
    }

    func createSharedReadingPoll(bookIDs: [String]) async -> Bool {
        let eligibleIDs = Set(eligibleSharedReadingBooks.map(\.id))
        guard canManageSharedReading,
              !isSubmittingSharedReading,
              (2...4).contains(bookIDs.count),
              Set(bookIDs).count == bookIDs.count,
              bookIDs.allSatisfy(eligibleIDs.contains) else {
            return false
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            let poll = try await service.command("createSharedReadingPoll:\(clubID)") {
                try await service.contractService.createSharedReadingPoll(
                    clubID: clubID,
                    clubBookIDs: bookIDs,
                    clientMutationID: mutationID
                )
            }
            guard poll.clubId == clubID, poll.state == .open else {
                throw ClubServiceError.unavailable
            }

            sharedReadingPolls.removeAll { $0.id == poll.id || $0.state == .open }
            sharedReadingPolls.insert(poll, at: 0)
            sharedReadingErrorMessage = nil
            toasts.show(copy.sharedReadingPollStarted)
            return true
        } catch is CancellationError {
            return false
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingPollCreateFailed)
            return false
        }
    }

    func castSharedReadingPollVote(
        poll: APISharedReadingPoll,
        bookID: String
    ) async {
        guard canVoteInSharedReadingPoll,
              poll.state == .open,
              poll.options.contains(where: { $0.clubBookId == bookID }),
              !isSubmittingSharedReading else {
            return
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "castSharedReadingPollVote:\(clubID):\(poll.id)"
            ) {
                try await service.contractService.castSharedReadingPollVote(
                    clubID: clubID,
                    pollID: poll.id,
                    clubBookID: bookID,
                    clientMutationID: mutationID
                )
            }
            guard updated.id == poll.id, updated.clubId == clubID else {
                throw ClubServiceError.unavailable
            }
            replaceSharedReadingPoll(updated)
            sharedReadingErrorMessage = nil
            toasts.show(copy.sharedReadingVoteSaved)
        } catch is CancellationError {
            return
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingPollVoteFailed)
        }
    }

    func cancelSharedReadingPoll(_ poll: APISharedReadingPoll) async {
        guard canManageSharedReading,
              poll.state == .open,
              !isSubmittingSharedReading else {
            return
        }

        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }
        let mutationID = UUID().uuidString

        do {
            try await service.command("cancelSharedReadingPoll:\(clubID):\(poll.id)") {
                try await service.contractService.cancelSharedReadingPoll(
                    clubID: clubID,
                    pollID: poll.id,
                    clientMutationID: mutationID
                )
            }
            sharedReadingPolls.removeAll { $0.id == poll.id }
            sharedReadingErrorMessage = nil
            toasts.show(copy.sharedReadingPollCanceled)
        } catch is CancellationError {
            return
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingPollCancelFailed)
        }
    }

    func replaceSharedReadingPoll(_ updated: APISharedReadingPoll) {
        if let index = sharedReadingPolls.firstIndex(where: { $0.id == updated.id }) {
            sharedReadingPolls[index] = updated
        } else {
            sharedReadingPolls.insert(updated, at: 0)
        }
    }
}
