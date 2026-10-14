import Foundation
import Observation
import SwiftUI

@MainActor
struct AuthSessionLifecycle {
    let authService: AuthService

    func scenePhaseDidChange(
        to phase: ScenePhase,
        afterInitialRestore: Bool
    ) async {
        guard phase == .active, afterInitialRestore else { return }

        if authService.restoreState == .recoverableFailure {
            // A launch failure is recoverable without throwing away the saved bearer.
            // One foreground transition gets one retry; restoreSession coalesces it
            // with any explicit Retry already in progress.
            try? await authService.restoreSession()
            return
        }

        guard authService.isAuthenticated else { return }

        // Verification may have completed in Safari, so the sign-in response is no
        // longer authoritative when the app returns. Connectivity failures preserve
        // the current shell; the next foreground transition makes another attempt.
        try? await authService.refreshCurrentUser()
    }
}
