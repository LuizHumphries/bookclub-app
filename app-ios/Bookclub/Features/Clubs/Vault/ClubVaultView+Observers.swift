import SwiftUI

/// Reactions to changes in shared state: the club data revision and the two
/// coordinators' phases. State-holder logic, so it stays with the screen.
extension ClubVaultView {
    func adoptClubDataRevision() {
        let revision = store.clubDataRefreshRevision(for: clubID)
        guard revision != lastClubDataRefreshRevision else { return }
        lastClubDataRefreshRevision = revision

        // LibraryStore has already installed the accepted personal response and
        // reconciled this Club's snapshot. Adopt that cache before refreshing the
        // separate shared-vault projection, so the page and Club-reading actions
        // move together without starting a second Club detail fan-out.
        _ = beginLoadGeneration()
        if let snapshot = service.snapshot(for: clubID) {
            clubSnapshot = snapshot
            book = snapshot.books.first { $0.id == clubBookID }
            loadError = book == nil ? copy.clubLoadFailed : nil
        }
        Task { @MainActor in
            _ = await refreshShared()
        }
    }

    func handleWithdrawalPhase(_ phase: ClubReadingWithdrawalPhase?) {
        guard phase == .succeeded,
              let coordinator = withdrawalCoordinator else { return }

        switch coordinator.completionEvent {
        case .succeeded:
            toasts.show(copy.clubRemoveReadingSuccess)
        case .converged:
            toasts.show(copy.clubRemoveReadingConverged)
        default:
            break
        }

        isShowingWithdrawal = false
        Task { @MainActor in
            await Task.yield()
            accessibilityFocus = .personalProgress
        }
    }

    func handleManagementPhase(_ phase: ClubBookManagementPhase?) {
        guard let coordinator = managementCoordinator else { return }

        switch phase {
        case .succeeded:
            switch coordinator.completionEvent {
            case .archived:
                toasts.show(copy.clubBookArchivedToast)
            case .unarchived:
                toasts.show(copy.clubBookUnarchivedToast)
            case .deleted:
                toasts.show(copy.clubBookDeletedToast)
                isShowingBookManagement = false
                dismiss()
            default:
                break
            }

            if coordinator.completionEvent != .deleted {
                isShowingBookManagement = false
                Task { @MainActor in
                    await Task.yield()
                    accessibilityFocus = .bookState
                }
            }
        case .deterministicFailure:
            // Unarchive failures and CLUB_BOOK_IN_USE are stable, focalizable
            // outcomes. Surface them in the same sheet without inventing a retry.
            isShowingBookManagement = true
        case .retryableFailure where coordinator.intent == .unarchive:
            // Unarchive starts directly from the menu, so only its failure needs
            // to present the retry surface after the request has already begun.
            isShowingBookManagement = true
        default:
            break
        }
    }
}
