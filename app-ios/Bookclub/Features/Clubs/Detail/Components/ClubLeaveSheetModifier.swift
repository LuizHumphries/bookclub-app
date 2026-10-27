import SwiftUI

/// Presents the leave confirmation for the club detail. Dismissal decisions (a swipe
/// that must be refused while a request is in flight) belong to the screen and arrive
/// as `onDismiss`.
struct ClubLeaveSheetModifier: ViewModifier {
    let club: APIClub?
    let copy: BookclubCopy
    let coordinator: ClubLeaveCoordinator?
    @Binding var isPresented: Bool
    let onDismiss: () -> Void
    let onCancel: () -> Void

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isPresented, onDismiss: onDismiss) {
                if let coordinator, let club {
                    ClubLeaveSheet(
                        clubName: club.visibleName(restrictedFallback: copy.clubRestrictedFallback),
                        copy: copy,
                        phase: coordinator.phase,
                        failure: coordinator.failure,
                        requiresExplicitResolution: coordinator.requiresExplicitResolution,
                        onConfirm: {
                            await coordinator.confirm()
                        },
                        onRetry: {
                            await coordinator.retry()
                        },
                        onCancel: onCancel
                    )
                }
            }
    }
}
