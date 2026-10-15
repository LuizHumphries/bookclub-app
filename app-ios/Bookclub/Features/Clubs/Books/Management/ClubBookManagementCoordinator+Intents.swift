import Foundation
import Observation
import SwiftUI

extension ClubBookManagementCoordinator {
    /// Presentation only: no ID and no request are created while the sheet is
    /// merely being opened.
    @discardableResult
    func requestArchiveConfirmation() -> Bool {
        guard phase == .idle, canArchive else { return false }
        beginIntent(.archive)
        phase = .confirmingArchive
        return true
    }

    @discardableResult
    func requestDeleteConfirmation() -> Bool {
        guard phase == .idle, canDelete else { return false }
        beginIntent(.delete)
        phase = .confirmingDelete
        return true
    }

    /// The alternative offered after CLUB_BOOK_IN_USE is a fresh intent and therefore
    /// receives a fresh mutation ID only after the reader confirms it.
    @discardableResult
    func requestArchiveAlternative() -> Bool {
        guard failure == .inUse,
              phase == .deterministicFailure,
              canArchive else { return false }
        beginIntent(.archive)
        phase = .confirmingArchive
        return true
    }

    /// Unarchive is intentionally direct and does not open a destructive sheet.
    /// Reserve the intent and its mutation ID synchronously so presenting the
    /// progress surface cannot lose the retry identity if the view is dismissed.
    @discardableResult
    func requestMakeAvailable() -> Bool {
        guard phase == .idle, canUnarchive else { return false }
        beginIntent(.unarchive)
        pendingMutationID = mutationIDProvider()
        phase = .unarchiving
        return true
    }

    func makeAvailable() async {
        guard requestMakeAvailable() else { return }
        await executePending()
    }

    /// Starts the already-presented direct unarchive intent. The method is
    /// separate from `requestMakeAvailable()` so the sheet can be installed
    /// before the request starts and retain the mutation ID through ambiguity.
    func executePending() async {
        guard pendingOperation == .unarchive,
              phase == .unarchiving,
              pendingMutationID != nil else { return }
        await execute(.unarchive)
    }

    /// Confirms archive/delete, or retries an ambiguous identical mutation with
    /// the same caller-owned ID.
    func confirm() async {
        guard let pendingOperation,
              phase == .confirmingArchive
                || phase == .confirmingDelete
                || (phase == .retryableFailure && retryTarget == .mutation) else {
            return
        }
        await execute(pendingOperation)
    }

    func retry() async {
        switch retryTarget {
        case .mutation:
            await confirm()
        case .refresh:
            await retryRefresh()
        case .none:
            return
        }
    }

    @discardableResult
    func cancel() -> Bool {
        guard canDismiss else { return false }
        generation &+= 1
        intent = nil
        pendingOperation = nil
        pendingMutationID = nil
        acceptedBook = nil
        failure = nil
        resolutionFailure = nil
        retryTarget = .none
        completionEvent = nil
        phase = .idle
        return true
    }

    func beginIntent(_ newIntent: ClubBookManagementIntent) {
        generation &+= 1
        intent = newIntent
        pendingOperation = newIntent
        pendingMutationID = nil
        acceptedBook = nil
        failure = nil
        resolutionFailure = nil
        retryTarget = .none
        completionEvent = nil
    }

    func beginGeneration() -> UInt64 {
        generation &+= 1
        return generation
    }
}
