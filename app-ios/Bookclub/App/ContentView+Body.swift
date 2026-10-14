import Foundation
import Observation
import SwiftUI

extension ContentView {
    var body: some View {
        Group {
            if !hasFinishedInitialRestore || authService.isRestoringSession {
                BookclubLaunchView()
            } else if let pendingAuthLink {
                NavigationStack {
                    switch pendingAuthLink {
                    case let .verifyEmail(token):
                        VerificationResultView(
                            token: token,
                            model: accountModel,
                            onDone: finishAuthLink,
                            onRecover: recoverAuthLink
                        )
                    case let .passwordReset(token):
                        ResetPasswordView(
                            token: token,
                            model: accountModel,
                            onDone: finishAuthLink,
                            onRecover: recoverAuthLink
                        )
                    }
                }
            } else if authService.restoreState == .recoverableFailure {
                SessionRestoreRecoveryView {
                    Task { try? await authService.restoreSession() }
                }
            } else if authService.isAuthenticated {
                AppShellView(
                    authService: authService,
                    appLinkCoordinator: appLinkCoordinator
                )
            } else {
                NavigationStack(path: $navigationPath) {
                    AccountLandingView(
                        model: accountModel,
                        onNavigate: navigate,
                        sessionNotice: sessionExpiredNotice
                    )
                    .navigationDestination(for: AccountRoute.self) { route in
                        destination(for: route)
                    }
                }
            }
        }
        .tint(BookclubColor.primary)
        .preferredColorScheme(settings.theme.colorScheme)
        .onChange(of: authService.isAuthenticated) { _, isAuthenticated in
            if isAuthenticated {
                sessionExpiredNotice = nil
                // A successful sign-in completes the one preservation hand-off. A later
                // explicit sign-out is cleared by AppShell before AuthService changes.
                appLinkCoordinator.sessionDidBecomeAuthenticated()
                return
            }
            if authService.consumeDetectedSessionExpiry() {
                sessionExpiredNotice = BookclubCopy(language: settings.language).sessionExpired
                appLinkCoordinator.preserveInvitationForAuthentication()
            } else {
                sessionExpiredNotice = nil
            }
            // Signing out must not drop the reader back onto a stale form.
            appLinkCoordinator.sessionDidSignOut()
            // Password confirmation intentionally clears the session. Keep the success
            // state of the link screen visible until the reader chooses to return.
            guard pendingAuthLink == nil else { return }
            resetToLanding()
        }
        .onOpenURL { url in
            handleAppLink(url)
        }
        .onChange(of: scenePhase) { _, newPhase in
            let initialRestoreFinished = hasFinishedInitialRestore
            Task {
                if newPhase == .active {
                    await FirstLaunchNotificationPermissionCoordinator.shared
                        .attemptIfNeeded(settings: settings)
                }
                await AuthSessionLifecycle(authService: authService).scenePhaseDidChange(
                    to: newPhase,
                    afterInitialRestore: initialRestoreFinished
                )
            }
        }
        .task {
            if scenePhase == .active {
                await FirstLaunchNotificationPermissionCoordinator.shared
                    .attemptIfNeeded(settings: settings)
            }
            await settings.refreshLanguage()
            do {
                try await authService.restoreSession()
            } catch is CancellationError {
                return
            } catch {
                // The view below exposes the recoverable state and its explicit retry.
            }
            hasFinishedInitialRestore = true
        }
    }
}
