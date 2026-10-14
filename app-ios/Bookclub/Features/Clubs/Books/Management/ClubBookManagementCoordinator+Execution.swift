import Foundation
import Observation
import SwiftUI

extension ClubBookManagementCoordinator {
    func retryRefresh() async {
        guard retryTarget == .refresh else { return }
        let requestGeneration = beginGeneration()
        phase = .refreshing
        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            let merged = mergeRefreshed(
                refreshed,
                accepted: acceptedBook,
                deleted: intent == .delete && resolutionFailure == nil
            )
            snapshot = merged

            let acceptedOperation: ClubBookManagementIntent? = {
                guard resolutionFailure == nil,
                      acceptedBook != nil else { return nil }
                switch intent {
                case .archive: return .archive
                case .unarchive: return .unarchive
                case .delete, nil: return nil
                }
            }()

            if intent == .delete, resolutionFailure == nil {
                // DELETE has already been accepted, but the vault must remain
                // present until both the authoritative club refresh and the
                // personal library reload have converged.
                guard await reloadLibrary(),
                      requestGeneration == generation,
                      !Task.isCancelled else {
                    guard requestGeneration == generation, !Task.isCancelled else { return }
                    phase = .retryableFailure
                    failure = .refresh
                    retryTarget = .refresh
                    announce(.refreshFailed)
                    return
                }

                installSnapshot(merged)
                completionEvent = .deleted
                phase = .succeeded
                failure = nil
                retryTarget = .none
                intent = nil
                pendingOperation = nil
                announce(.deleted)
                removeBook()
                return
            }

            installSnapshot(merged)

            if let acceptedOperation {
                let event: ClubBookManagementEvent =
                    acceptedOperation == .archive ? .archived : .unarchived
                completionEvent = event
                phase = .succeeded
                failure = nil
                retryTarget = .none
                intent = nil
                pendingOperation = nil
                announce(event)
                return
            }

            failure = resolutionFailure ?? failure
            if resolutionFailure == .notFound && currentBook == nil {
                removeBook()
            }
            phase = .deterministicFailure
            retryTarget = .none
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        } catch {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        }
    }

    func execute(_ operation: ClubBookManagementIntent) async {
        guard let currentBook,
              currentBook.id == clubBookID,
              ClubBookManagementCapability.canManage(snapshot: snapshot) else {
            return
        }

        let mutationID = pendingMutationID ?? mutationIDProvider()
        pendingMutationID = mutationID
        let requestGeneration = beginGeneration()
        phase = phaseFor(operation)
        failure = nil
        retryTarget = .none

        do {
            switch operation {
            case .archive, .unarchive:
                let returned: APIClubBook
                switch operation {
                case .archive:
                    returned = try await archiveOperation(
                        snapshot.club.id,
                        clubBookID,
                        mutationID
                    )
                case .unarchive:
                    returned = try await unarchiveOperation(
                        snapshot.club.id,
                        clubBookID,
                        mutationID
                    )
                case .delete:
                    // Exhaustiveness is kept explicit even though delete is handled
                    // by the following switch branch.
                    return
                }
                guard requestGeneration == generation, !Task.isCancelled else { return }
                try validate(returned)
                guard let replaced = snapshot.replacingClubBook(returned, matching: clubBookID) else {
                    throw ClubBookManagementError.responseIdentityMismatch
                }
                snapshot = replaced
                acceptedBook = returned
                installReturnedBook(returned)
                lastMutationID = mutationID
                pendingMutationID = nil
                await refreshAfterAccepted(returned, generation: requestGeneration, operation: operation)

            case .delete:
                try await deleteOperation(snapshot.club.id, clubBookID, mutationID)
                guard requestGeneration == generation, !Task.isCancelled else { return }
                let removed = snapshot.removingClubBook(id: clubBookID)
                snapshot = removed
                // Keep the vault mounted until the post-204 refresh and library
                // reload converge. A transport success alone is not enough to
                // safely dismantle the route or lose the retry surface.
                lastMutationID = mutationID
                pendingMutationID = nil
                await refreshAfterDelete(generation: requestGeneration)
            }
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .connectivity
            retryTarget = .mutation
        } catch {
            guard requestGeneration == generation else { return }
            await handleMutationFailure(error, operation: operation, generation: requestGeneration)
        }
    }

    func phaseFor(_ operation: ClubBookManagementIntent) -> ClubBookManagementPhase {
        switch operation {
        case .archive: return .archiving
        case .unarchive: return .unarchiving
        case .delete: return .deleting
        }
    }

    func validate(_ returned: APIClubBook) throws {
        guard returned.id == clubBookID,
              returned.clubId == snapshot.club.id else {
            throw ClubBookManagementError.responseIdentityMismatch
        }
    }

    func refreshAfterAccepted(
        _ returned: APIClubBook,
        generation requestGeneration: UInt64,
        operation: ClubBookManagementIntent
    ) async {
        phase = .refreshing
        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            let merged = mergeRefreshed(refreshed, accepted: returned, deleted: false)
            snapshot = merged
            installSnapshot(merged)
            completionEvent = operation == .archive ? .archived : .unarchived
            phase = .succeeded
            failure = nil
            retryTarget = .none
            intent = nil
            pendingOperation = nil
            announce(completionEvent ?? .refreshFailed)
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        } catch {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        }
    }

    func refreshAfterDelete(generation requestGeneration: UInt64) async {
        phase = .refreshing
        do {
            let refreshed = try await refreshOperation()
            guard requestGeneration == generation, !Task.isCancelled else { return }
            let merged = refreshed.removingClubBook(id: clubBookID)
            guard await reloadLibrary(),
                  requestGeneration == generation,
                  !Task.isCancelled else {
                guard requestGeneration == generation, !Task.isCancelled else { return }
                phase = .retryableFailure
                failure = .refresh
                retryTarget = .refresh
                announce(.refreshFailed)
                return
            }

            snapshot = merged
            installSnapshot(merged)
            completionEvent = .deleted
            phase = .succeeded
            failure = nil
            retryTarget = .none
            intent = nil
            pendingOperation = nil
            announce(.deleted)
            removeBook()
        } catch is CancellationError {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        } catch {
            guard requestGeneration == generation else { return }
            phase = .retryableFailure
            failure = .refresh
            retryTarget = .refresh
            announce(.refreshFailed)
        }
    }

    /// The response or a newer refresh wins over any load that began earlier. For
    /// delete, the tombstone is retained by removing the row from every merged load.
    func mergeRefreshed(
        _ refreshed: ClubSnapshot,
        accepted: APIClubBook?,
        deleted: Bool
    ) -> ClubSnapshot {
        var merged = ClubSnapshot(
            club: refreshed.club,
            memberships: refreshed.memberships,
            membershipPolicy: refreshed.membershipPolicy,
            clubBookPolicy: refreshed.clubBookPolicy ?? snapshot.clubBookPolicy,
            clubBookLoadEpoch: refreshed.clubBookLoadEpoch,
            clubBookLoadGeneration: refreshed.clubBookLoadGeneration,
            books: refreshed.books,
            readings: refreshed.readings
        )

        if deleted {
            return merged.removingClubBook(id: clubBookID)
        }

        guard let accepted else { return merged }
        // A collection fetched after the mutation carries its request epoch and
        // is authoritative, even when another actor has already moved the book
        // to the opposite state. Test/synthetic snapshots without an epoch retain
        // the accepted response fence for compatibility.
        guard refreshed.clubBookLoadEpoch == nil else { return merged }
        if let remote = merged.books.first(where: { $0.id == clubBookID }) {
            if remote.state != accepted.state || remote.clubId != accepted.clubId {
                merged = merged.replacingClubBook(accepted, matching: clubBookID) ?? merged
            }
        } else if accepted.clubId == merged.club.id {
            var books = merged.books
            books.append(accepted)
            merged = ClubSnapshot(
                club: merged.club,
                memberships: merged.memberships,
                membershipPolicy: merged.membershipPolicy,
                clubBookPolicy: merged.clubBookPolicy,
                clubBookLoadEpoch: merged.clubBookLoadEpoch,
                clubBookLoadGeneration: merged.clubBookLoadGeneration,
                books: books,
                readings: merged.readings
            )
        }
        return merged
    }
}
