import SwiftUI

extension AppShellView {
    func signOutFromShell() async {
        defer { pushSettingsModel.finishSignOutAttempt() }
        await accountModel.signOut(language: settings.language) { accountID, generation in
            guard await pushSettingsModel.disableBeforeSignOut(
                accountID: accountID,
                expectedGeneration: generation
            ) else { return false }
            appLinkCoordinator.explicitSignOut()
            return true
        }
    }
}

/// Blocks the signed-in shell until the account has a birth month, and offers the store's
/// age signal once the account is complete. Sign-in does not return `age`, so the gate
/// loads it from the session when it is missing.
struct AgeGateModifier: ViewModifier {
    let authService: AuthService
    let onSignOut: @MainActor () async -> Void

    @State private var model: AgeConfirmationModel
    @State private var coordinator = AgeSignalCoordinator()

    init(authService: AuthService, onSignOut: @escaping @MainActor () async -> Void) {
        self.authService = authService
        self.onSignOut = onSignOut
        _model = State(initialValue: AgeConfirmationModel(authService: authService))
    }

    private var requiresBirthDate: Bool {
        authService.currentUser != nil && authService.age?.requiresBirthDate == true
    }

    func body(content: Content) -> some View {
        content
            .fullScreenCover(isPresented: Binding(get: { requiresBirthDate }, set: { _ in })) {
                AgeConfirmationView(model: model, onSignOut: { Task { await onSignOut() } })
            }
            .task(id: authService.currentUser?.id) {
                if authService.currentUser != nil, authService.age == nil {
                    try? await authService.refreshCurrentUser()
                }
            }
            .task(id: authService.age) {
                await coordinator.run(authService: authService)
            }
    }
}
