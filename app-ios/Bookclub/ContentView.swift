import SwiftUI

struct ContentView: View {
    let configuration: AppConfiguration
    let authService: AuthService

    @Environment(AppSettings.self) private var settings
    @State private var navigationPath = NavigationPath()
    @State private var accountModel: AccountViewModel

    init(configuration: AppConfiguration, authService: AuthService) {
        self.configuration = configuration
        self.authService = authService
        _accountModel = State(initialValue: AccountViewModel(authService: authService))
    }

    var body: some View {
        Group {
            if authService.isAuthenticated {
                AppShellView(authService: authService)
            } else {
                NavigationStack(path: $navigationPath) {
                    AccountLandingView(
                        model: accountModel,
                        onNavigate: navigate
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
            // Signing out must not drop the reader back onto a stale form.
            guard !isAuthenticated else { return }
            resetToLanding()
        }
        .task {
            await settings.refreshLanguage()
            try? await authService.restoreSession()
        }
    }

    @ViewBuilder
    private func destination(for route: AccountRoute) -> some View {
        switch route {
        case .signIn:
            SignInView(
                model: accountModel,
                onNavigate: navigate,
                onReturnToLanding: resetToLanding
            )
        case .createAccount:
            CreateAccountView(
                model: accountModel,
                onNavigate: navigate
            )
        case .forgotPassword:
            PasswordResetView(model: accountModel)
        case .verifyEmail:
            EmailVerificationView(
                model: accountModel,
                onReturnToSignIn: showSignIn
            )
        }
    }

    private func navigate(to route: AccountRoute) {
        accountModel.resetFeedback()
        navigationPath.append(route)
    }

    private func showSignIn() {
        navigationPath = NavigationPath()
        navigationPath.append(AccountRoute.signIn)
    }

    private func resetToLanding() {
        navigationPath = NavigationPath()
        accountModel.reset()
    }
}
