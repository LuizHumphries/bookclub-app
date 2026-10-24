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
    let onConfirmed: @MainActor () async -> Void

    @State private var model: AgeConfirmationModel
    @State private var coordinator = AgeSignalCoordinator()
    @State private var loadFailed = false
    @State private var isRetrying = false

    init(
        authService: AuthService,
        onSignOut: @escaping @MainActor () async -> Void,
        onConfirmed: @escaping @MainActor () async -> Void
    ) {
        self.authService = authService
        self.onSignOut = onSignOut
        self.onConfirmed = onConfirmed
        _model = State(initialValue: AgeConfirmationModel(authService: authService, onConfirmed: onConfirmed))
    }

    private var requiresBirthDate: Bool {
        authService.currentUser != nil && authService.age?.requiresBirthDate == true
    }

    /// The age is unknown (the `/me` fetch is pending or failed), so the shell stays blocked
    /// until it loads; otherwise an age-required account could reach it ungated.
    private var isBlockedOnLoad: Bool {
        authService.currentUser != nil && authService.age == nil
    }

    private func loadAge() async {
        guard authService.currentUser != nil, authService.age == nil else {
            loadFailed = false
            return
        }
        do {
            try await authService.refreshCurrentUser()
            loadFailed = authService.age == nil
        } catch is CancellationError {
            return
        } catch {
            loadFailed = true
        }
    }

    func body(content: Content) -> some View {
        content
            .fullScreenCover(isPresented: Binding(get: { requiresBirthDate || isBlockedOnLoad }, set: { _ in })) {
                if requiresBirthDate {
                    AgeConfirmationView(model: model, onSignOut: { Task { await onSignOut() } })
                } else {
                    AgeLoadFailedView(
                        hasFailed: loadFailed,
                        isRetrying: isRetrying,
                        onRetry: {
                            Task {
                                isRetrying = true
                                await loadAge()
                                isRetrying = false
                            }
                        },
                        onSignOut: { Task { await onSignOut() } }
                    )
                }
            }
            .task(id: authService.currentUser?.id) {
                loadFailed = false
                await loadAge()
            }
            .task(id: authService.age) {
                await coordinator.run(authService: authService)
            }
    }
}

/// Blocking retry shown when the account's age could not be loaded.
struct AgeLoadFailedView: View {
    let hasFailed: Bool
    let isRetrying: Bool
    let onRetry: () -> Void
    let onSignOut: () -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, decoration: .none, topPadding: BookclubSpace.s2) {
            if !hasFailed {
                ProgressView()
                    .frame(maxWidth: .infinity)
                    .accessibilityIdentifier("account.age-load.loading")
            } else {
                BookclubNotice(text: copy.apiErrorMessage(code: "UNKNOWN"), isError: true)
                    .accessibilityIdentifier("account.age-load.error")
            }
            Button(action: onRetry) { Text(copy.retryAction) }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isRetrying))
                .accessibilityIdentifier("account.age-load.retry")
            Button(action: onSignOut) { Text(copy.signOutAction) }
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .lg))
                .accessibilityIdentifier("account.age-load.sign-out")
        }
        .accessibilityIdentifier("account.age-load")
        .interactiveDismissDisabled()
    }
}
