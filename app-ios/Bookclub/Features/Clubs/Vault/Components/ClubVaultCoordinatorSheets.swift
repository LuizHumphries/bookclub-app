import SwiftUI

/// The two server-confirmed flows on a club book: withdrawing the reader's reading and
/// managing the book (archive, unarchive, delete). The coordinators own the flow; the
/// sheets only render their phase. Dismissal is refused while a request is in flight.
struct ClubVaultCoordinatorSheets: ViewModifier {
    let book: APIClubBook?
    let club: APIClub?
    let copy: BookclubCopy
    @Binding var withdrawalCoordinator: ClubReadingWithdrawalCoordinator?
    @Binding var isShowingWithdrawal: Bool
    @Binding var managementCoordinator: ClubBookManagementCoordinator?
    @Binding var isShowingBookManagement: Bool

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isShowingWithdrawal, onDismiss: {
                guard let coordinator = withdrawalCoordinator else { return }
                if coordinator.canDismiss {
                    coordinator.cancel()
                    withdrawalCoordinator = nil
                } else {
                    isShowingWithdrawal = true
                }
            }) {
                if let coordinator = withdrawalCoordinator,
                   let currentBook = book,
                   let currentClub = club {
                    ClubReadingWithdrawalSheet(
                        bookTitle: currentBook.book.title,
                        clubName: currentClub.visibleName(restrictedFallback: copy.clubRestrictedFallback),
                        copy: copy,
                        phase: coordinator.phase,
                        failure: coordinator.failure,
                        retryTarget: coordinator.retryTarget,
                        requiresExplicitResolution: coordinator.requiresExplicitResolution,
                        onConfirm: {
                            await coordinator.confirm()
                        },
                        onRetry: {
                            await coordinator.retry()
                        },
                        onCancel: {
                            coordinator.cancel()
                            isShowingWithdrawal = false
                            withdrawalCoordinator = nil
                        }
                    )
                }
            }
            .sheet(isPresented: $isShowingBookManagement, onDismiss: {
                guard let coordinator = managementCoordinator else { return }
                if coordinator.cancel() {
                    managementCoordinator = nil
                } else {
                    isShowingBookManagement = true
                }
            }) {
                if let coordinator = managementCoordinator,
                   let currentBook = book,
                   let currentClub = club {
                    ClubBookManagementSheet(
                        bookTitle: currentBook.book.title,
                        clubName: currentClub.visibleName(restrictedFallback: copy.clubRestrictedFallback),
                        copy: copy,
                        intent: coordinator.intent,
                        phase: coordinator.phase,
                        failure: coordinator.failure,
                        retryTarget: coordinator.retryTarget,
                        canDismiss: coordinator.canDismiss,
                        policy: coordinator.snapshot.clubBookPolicy,
                        isPastRead: currentBook.typedState == .pastRead,
                        canOfferArchiveAlternative: coordinator.canOfferArchiveAlternative,
                        onConfirm: {
                            await coordinator.confirm()
                        },
                        onRetry: {
                            await coordinator.retry()
                        },
                        onArchiveAlternative: {
                            _ = coordinator.requestArchiveAlternative()
                        },
                        onCancel: {
                            guard coordinator.cancel() else { return }
                            isShowingBookManagement = false
                            managementCoordinator = nil
                        }
                    )
                }
            }
    }
}
