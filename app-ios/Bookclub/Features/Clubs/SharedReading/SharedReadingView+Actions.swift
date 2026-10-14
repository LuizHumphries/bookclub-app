import Foundation
import SwiftUI

extension SharedReadingView {
    func beginLoadGeneration() -> UInt64 {
        loadGeneration &+= 1
        return loadGeneration
    }

    func load() async {
        let generation = beginLoadGeneration()
        isLoading = true
        defer {
            if generation == loadGeneration {
                isLoading = false
                if !Task.isCancelled { hasLoaded = true }
            }
        }
        do {
            let fetchedRounds = try await service.contractService.listSharedReadingRounds(clubID: clubID)
            guard generation == loadGeneration, !Task.isCancelled else { return }
            let previousRounds = rounds
            rounds = fetchedRounds
            if hasObservedRoundResponse {
                presentCompletionIfNeeded(from: previousRounds, to: fetchedRounds)
            }
            hasObservedRoundResponse = true
            errorMessage = nil
        } catch is CancellationError {
            return
        } catch {
            guard generation == loadGeneration, !Task.isCancelled else { return }
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingLoadFailed)
        }
    }

    func createRound(bookID: String, startsAt: Date?, duration: Int) async -> Bool {
        guard !isSubmitting else { return false }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            let round = try await service.command("createSharedReadingRound:\(clubID)") {
                try await service.contractService.createSharedReadingRound(
                    clubID: clubID,
                    clubBookID: bookID,
                    startsAt: startsAt.map(Self.isoString),
                    durationDays: duration,
                    clientMutationID: mutationID
                )
            }
            rounds.insert(round, at: 0)
            if startsAt == nil,
               sharedReadingRoundNeedsParticipantSelection(
                   round,
                   viewerMembershipID: club?.viewerMembership?.id
               ) {
                immediateRoundToSelectID = round.id
            }
            errorMessage = nil
            _ = await store.reload()
            return true
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingSelectFailed)
            return false
        }
    }

    func updateSchedule(
        _ round: APISharedReadingRound,
        startsAt: Date,
        duration: Int
    ) async -> Bool {
        guard !isSubmitting else { return false }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "patchSharedReadingRound:\(clubID):\(round.id)"
            ) {
                try await service.contractService.patchSharedReadingRound(
                    clubID: clubID,
                    roundID: round.id,
                    startsAt: Self.isoString(startsAt),
                    durationDays: duration,
                    clientMutationID: mutationID
                )
            }
            replaceRound(updated)
            errorMessage = nil
            _ = await store.reload()
            return true
        } catch {
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
            return false
        }
    }

    enum RoundCommand: Equatable {
        case start
        case finalize
    }

    func perform(_ command: RoundCommand, on round: APISharedReadingRound) async {
        guard !isSubmitting else { return }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            let updated: APISharedReadingRound
            switch command {
            case .start:
                updated = try await service.command(
                    "startSharedReadingRound:\(clubID):\(round.id)"
                ) {
                    try await service.contractService.startSharedReadingRound(
                        clubID: clubID,
                        roundID: round.id,
                        clientMutationID: mutationID
                    )
                }
            case .finalize:
                updated = try await service.command(
                    "finalizeSharedReadingRound:\(clubID):\(round.id)"
                ) {
                    try await service.contractService.finalizeSharedReadingRound(
                        clubID: clubID,
                        roundID: round.id,
                        clientMutationID: mutationID
                    )
                }
            }
            let previousState = round.state
            replaceRound(updated)
            if command == .finalize {
                let pastReadAt = updated.finalizedAt ?? updated.deadlineAt
                locallyFinalizedBookDates[updated.clubBookId] = pastReadAt
                if let snapshot = service.snapshot(for: clubID),
                   let currentBook = snapshot.books.first(where: { $0.id == updated.clubBookId }) {
                    let terminalBook = currentBook.asPastRead(at: pastReadAt)
                    _ = service.adoptReturnedClubBook(terminalBook, clubID: clubID)
                    for returnedReading in updated.readings {
                        guard let expectedReading = snapshot.readings.first(where: { $0.id == returnedReading.id }) else {
                            continue
                        }
                        _ = service.adoptReturnedClubReading(
                            returnedReading,
                            matching: expectedReading,
                            clubID: clubID
                        )
                    }
                }
                if sharedReadingDidFinalize(previousState: previousState, currentState: updated.state) {
                    presentCompletion(for: updated)
                }
            }
            errorMessage = nil
            _ = await store.reload()
        } catch {
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
        }
    }

    func extend(_ round: APISharedReadingRound, days: Int) async {
        guard !isSubmitting else { return }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "extendSharedReadingRound:\(clubID):\(round.id)"
            ) {
                try await service.contractService.extendSharedReadingRound(
                    clubID: clubID,
                    roundID: round.id,
                    days: days,
                    clientMutationID: mutationID
                )
            }
            replaceRound(updated)
            errorMessage = nil
        } catch {
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
        }
    }

    func cancel(_ round: APISharedReadingRound) async {
        guard !isSubmitting else { return }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            try await service.command("cancelSharedReadingRound:\(clubID):\(round.id)") {
                try await service.contractService.cancelSharedReadingRound(
                    clubID: clubID,
                    roundID: round.id,
                    clientMutationID: mutationID
                )
            }
            rounds.removeAll { $0.id == round.id }
            errorMessage = nil
            _ = await store.reload()
        } catch {
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
        }
    }

    func select(
        _ reading: APIClubReading,
        selection: ClubReadingSelection,
        recordID: String? = nil
    ) async -> Bool {
        guard !isSubmitting,
              club?.state == .open,
              club?.viewerMembership?.state == "active",
              let round = rounds.first(where: { round in
                  round.readings.contains { $0.id == reading.id }
              }),
              sharedReadingRoundNeedsParticipantSelection(
                  round,
                  viewerMembershipID: club?.viewerMembership?.id
              ),
              reading.sharedReadingRoundId == round.id,
              reading.clubBookId == round.clubBookId else {
            return false
        }
        // Invalidate any round GET that started before this selection. The accepted
        // mutation response becomes the next local source of truth.
        _ = beginLoadGeneration()
        isSubmitting = true
        defer { isSubmitting = false }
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
            // A load may have started while the mutation was in flight. Fence it
            // before publishing the accepted response so it cannot restore pending.
            _ = beginLoadGeneration()
            rounds = rounds.map { $0.replacing(updated) }
            _ = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            )
            errorMessage = nil
            _ = await store.reload()
            // The list refresh updates Home/Clubs summaries, while this detail refresh
            // reconciles the ClubReading projection. A failed GET leaves the accepted
            // selection installed above.
            do {
                _ = try await service.refreshSnapshot(for: clubID, force: true)
            } catch {
                // The accepted mutation and cached Club projection remain valid.
            }
            _ = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            )
            pendingSelectionMutationIDs.removeValue(forKey: mutationKey)
            return true
        } catch {
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
            return false
        }
    }

    func presentParticipantSelectionIfNeeded() {
        guard !showingSetup,
              participantSelectionRound == nil,
              canSelectPendingParticipant,
              let roundID = immediateRoundToSelectID,
              let round = rounds.first(where: { $0.id == roundID }) else {
            return
        }

        immediateRoundToSelectID = nil
        guard sharedReadingRoundNeedsParticipantSelection(
            round,
            viewerMembershipID: club?.viewerMembership?.id
        ) else { return }
        participantSelectionRound = round
    }

    func replaceRound(_ updated: APISharedReadingRound) {
        if let index = rounds.firstIndex(where: { $0.id == updated.id }) {
            rounds[index] = updated
        } else {
            rounds.insert(updated, at: 0)
        }
    }

    func presentCompletionIfNeeded(
        from previousRounds: [APISharedReadingRound],
        to updatedRounds: [APISharedReadingRound]
    ) {
        guard let updated = updatedRounds.first(where: { updated in
            sharedReadingDidFinalize(
                previousState: previousRounds.first(where: { $0.id == updated.id })?.state,
                currentState: updated.state
            )
        }) else {
            return
        }
        presentCompletion(for: updated)
    }

    func presentCompletion(for round: APISharedReadingRound) {
        guard round.state == .finalized, !celebratedRoundIDs.contains(round.id) else {
            return
        }
        celebratedRoundIDs.insert(round.id)

        let title = displayedBooks.first { $0.id == round.clubBookId }?.book.title
            ?? copy.sharedReadingBookFallback
        let clubName: String
        if let club {
            clubName = club.isRestricted ? copy.clubRestrictedFallback : club.name
        } else {
            clubName = copy.clubRestrictedFallback
        }
        sharedReadingCompletion = SharedReadingCompletion(
            clubName: clubName,
            bookTitle: title,
            finishedDate: formattedDate(round.finalizedAt ?? round.deadlineAt)
        )
    }

    static func isoString(_ date: Date) -> String {
        ISO8601DateFormatter().string(from: date)
    }
}
