import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

extension ClubDetailView {
    func resetSharedReadingOverview() {
        sharedReadingLoadGeneration &+= 1
        sharedReadingRounds = []
        sharedReadingPolls = []
        participantSelectionRound = nil
        hasLoadedSharedReading = false
        isLoadingSharedReading = false
        isSubmittingSharedReading = false
        sharedReadingErrorMessage = nil
        sharedReadingSetupEntryMode = nil
        isShowingSharedReadingPollSetup = false
    }

    func loadSharedReadingOverview() async {
        guard isSharedReadingMode else {
            resetSharedReadingOverview()
            return
        }

        sharedReadingLoadGeneration &+= 1
        let generation = sharedReadingLoadGeneration
        isLoadingSharedReading = true
        defer {
            if sharedReadingLoadGeneration == generation {
                isLoadingSharedReading = false
            }
        }

        do {
            async let roundsRequest = service.contractService.listSharedReadingRounds(
                clubID: clubID
            )
            async let pollsRequest = service.contractService.listSharedReadingPolls(
                clubID: clubID
            )
            let (rounds, polls) = try await (roundsRequest, pollsRequest)
            guard sharedReadingLoadGeneration == generation, isSharedReadingMode else {
                return
            }
            sharedReadingRounds = rounds
            sharedReadingPolls = polls
            hasLoadedSharedReading = true
            sharedReadingErrorMessage = nil
        } catch is CancellationError {
            return
        } catch {
            guard sharedReadingLoadGeneration == generation, isSharedReadingMode else {
                return
            }
            hasLoadedSharedReading = true
            sharedReadingErrorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingLoadFailed)
        }
    }

    func presentPendingParticipantSelection(_ round: APISharedReadingRound) {
        guard isSharedReadingMode,
              surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
              sharedReadingRoundNeedsParticipantSelection(
                  round,
                  viewerMembershipID: club?.viewerMembership?.id
              ) else {
            return
        }
        participantSelectionRound = round
    }

    func selectPendingClubReading(
        _ reading: APIClubReading,
        in round: APISharedReadingRound,
        selection: ClubReadingSelection,
        recordID: String?
    ) async -> Bool {
        guard !isSubmittingSharedReading,
              surfaceCapabilities.allowsMutation(surfaceCapabilities.canStartClubReading),
              sharedReadingRoundNeedsParticipantSelection(
                  round,
                  viewerMembershipID: club?.viewerMembership?.id
              ),
              reading.sharedReadingRoundId == round.id,
              reading.clubBookId == round.clubBookId else {
            return false
        }

        // Fence every in-flight round request before the mutation starts. The
        // accepted response is the next local source of truth until reconciliation.
        sharedReadingLoadGeneration &+= 1
        isSubmittingSharedReading = true
        defer { isSubmittingSharedReading = false }

        let mutationKey = sharedReadingSelectionMutationKey(
            readingID: reading.id,
            selection: selection,
            recordID: recordID
        )
        let mutationID = pendingSelectionMutationIDs[mutationKey] ?? UUID().uuidString
        pendingSelectionMutationIDs[mutationKey] = mutationID

        do {
            let updated = try await service.command(
                "selectPendingClubReading:\(clubID):\(reading.id)"
            ) {
                try await service.contractService.selectPendingClubReading(
                    clubID: clubID,
                    readingID: reading.id,
                    selection: selection,
                    readingRecordID: recordID,
                    clientMutationID: mutationID
                )
            }
            guard updated.id == reading.id,
                  updated.clubMembershipId == reading.clubMembershipId,
                  updated.clubBookId == reading.clubBookId,
                  updated.sharedReadingRoundId == round.id else {
                throw ClubServiceError.unavailable
            }

            // A round load may have completed while the POST was in flight. Fence it
            // before publishing the accepted response so it cannot restore pending.
            sharedReadingLoadGeneration &+= 1
            sharedReadingRounds = sharedReadingRounds.map { $0.replacing(updated) }
            if let snapshot = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            ) {
                projection.apply(snapshot)
            }
            sharedReadingErrorMessage = nil
            _ = await store.reload()

            // The accepted mutation remains installed even when this eventual-
            // consistency refresh fails or briefly returns the old pending row.
            do {
                if let snapshot = try await service.refreshSnapshot(for: clubID, force: true) {
                    projection.apply(snapshot)
                }
            } catch {
                // The accepted response and round projection above remain valid.
            }
            _ = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            )
            if let snapshot = service.snapshot(for: clubID) {
                projection.apply(snapshot)
            }
            pendingSelectionMutationIDs.removeValue(forKey: mutationKey)
            return true
        } catch is CancellationError {
            return false
        } catch {
            sharedReadingErrorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
            return false
        }
    }
}
