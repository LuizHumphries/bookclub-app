import Foundation
import Observation
import SwiftUI

extension ContentView {
    @ViewBuilder
    func destination(for route: AccountRoute) -> some View {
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
        case .underAge:
            UnderAgeView(onBackToStart: resetToLanding)
        case .forgotPassword:
            PasswordResetRequestView(model: accountModel)
        case .verifyEmail:
            VerificationInstructionsView(
                model: accountModel,
                onReturnToSignIn: showSignIn
            )
        case .verificationRecovery:
            VerificationRecoveryView(
                model: accountModel,
                onReturnToSignIn: showSignIn
            )
        case .emailNotVerified:
            EmailNotVerifiedView(
                model: accountModel,
                onReturnToSignIn: showSignIn
            )
        }
    }

    func navigate(to route: AccountRoute) {
        accountModel.leaveScreen()
        navigationPath.append(route)
    }

    func showSignIn() {
        accountModel.leaveScreen()
        navigationPath = NavigationPath()
        navigationPath.append(AccountRoute.signIn)
    }

    func recoverAuthLink(_ link: AuthDeepLink) {
        let preservedEmail = accountModel.email
        pendingAuthLink = nil
        accountModel.reset()
        accountModel.email = preservedEmail
        navigationPath = NavigationPath()
        navigationPath.append(accountRecoveryRoute(for: link))
    }

    /// A public verify-email link is a signed-out handoff. Keep the successful
    /// confirmation visible on the login screen, and retain the address when it is
    /// already known from the signup/unverified-login flow. An authenticated reader
    /// stays in the existing shell path instead.
    func finishAuthLink() {
        let shouldReturnToSignIn: Bool
        if case .some(.verifyEmail(token: _)) = pendingAuthLink, !authService.isAuthenticated {
            shouldReturnToSignIn = accountModel.emailConfirmationSucceeded
        } else {
            shouldReturnToSignIn = false
        }

        guard shouldReturnToSignIn else {
            accountModel.finishAuthLinkHandoff()
            pendingAuthLink = nil
            guard !authService.isAuthenticated else { return }
            navigationPath = NavigationPath()
            navigationPath.append(authLinkBackRoute())
            return
        }

        let preservedEmail = accountModel.email
        accountModel.reset()
        accountModel.email = preservedEmail
        accountModel.stageRetainedNotice(BookclubCopy(language: settings.language).verificationSignInSuccess)
        pendingAuthLink = nil
        navigationPath = NavigationPath()
        navigationPath.append(authLinkBackRoute())
    }

    func resetToLanding() {
        navigationPath = NavigationPath()
        accountModel.reset()
    }

    func handleAppLink(_ url: URL) {
        guard let link = AppDeepLink(
            url: url,
            allowedHTTPSBaseURL: configuration.appLinkBaseURL
        ) else { return }

        switch link {
        case let .verifyEmail(token):
            if pendingAuthLink != .verifyEmail(token: token) {
                accountModel.replaceEmailVerification(token: token)
                pendingAuthLink = .verifyEmail(token: token)
            }
        case let .passwordReset(token):
            accountModel.replacePasswordReset(token: token)
            pendingAuthLink = .passwordReset(token: token)
        case let .clubInvitation(token):
            appLinkCoordinator.stageInvitation(token: token)
            pendingAuthLink = nil
        }
    }
}
