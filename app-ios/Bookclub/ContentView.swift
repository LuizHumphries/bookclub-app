import SwiftUI

enum AuthDeepLink: Equatable {
    case verifyEmail(token: String)
    case passwordReset(token: String)

    init?(url: URL) {
        guard let components = URLComponents(url: url, resolvingAgainstBaseURL: false),
              let token = components.queryItems?.first(where: { $0.name == "token" })?.value,
              !token.isEmpty else {
            return nil
        }

        let path = components.path.trimmingCharacters(in: CharacterSet(charactersIn: "/"))
        switch (components.host, path) {
        case ("auth", "verify-email"), (_, "auth/verify-email"), (_, "verify-email"):
            self = .verifyEmail(token: token)
        case ("auth", "password-reset"), (_, "auth/password-reset"), (_, "password-reset"):
            self = .passwordReset(token: token)
        default:
            return nil
        }
    }
}

struct ContentView: View {
    let configuration: AppConfiguration
    let authService: AuthService

    @Environment(AppSettings.self) private var settings
    @State private var navigationPath = NavigationPath()
    @State private var accountModel: AccountViewModel
    @State private var hasFinishedInitialRestore = false
    @State private var pendingAuthLink: AuthDeepLink?

    init(configuration: AppConfiguration, authService: AuthService) {
        self.configuration = configuration
        self.authService = authService
        _accountModel = State(initialValue: AccountViewModel(authService: authService))
    }

    var body: some View {
        Group {
            if !hasFinishedInitialRestore || authService.isRestoringSession {
                BookclubLaunchView()
            } else if let pendingAuthLink {
                NavigationStack {
                    AuthLinkView(
                        link: pendingAuthLink,
                        model: accountModel,
                        onDone: { self.pendingAuthLink = nil }
                    )
                }
            } else if authService.isAuthenticated {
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
            // Password confirmation intentionally clears the session. Keep the success
            // state of the link screen visible until the reader chooses to return.
            guard pendingAuthLink == nil else { return }
            resetToLanding()
        }
        .onOpenURL { url in
            guard let link = AuthDeepLink(url: url) else { return }
            pendingAuthLink = link
            accountModel.reset()
        }
        .task {
            await settings.refreshLanguage()
            try? await authService.restoreSession()
            hasFinishedInitialRestore = true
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

private struct AuthLinkView: View {
    let link: AuthDeepLink
    @Bindable var model: AccountViewModel
    let onDone: () -> Void

    @Environment(AppSettings.self) private var settings
    @FocusState private var focusedField: AccountField?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        switch link {
        case let .verifyEmail(token):
            verificationView(token: token)
        case let .passwordReset(token):
            passwordResetView(token: token)
        }
    }

    @ViewBuilder
    private func verificationView(token: String) -> some View {
        BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
            BookclubAuthHeader(
                title: model.emailConfirmationSucceeded
                    ? copy.verificationConfirmedTitle
                    : copy.verificationTitle,
                subtitle: model.emailConfirmationSucceeded
                    ? copy.verificationConfirmedBody
                    : copy.verificationSubtitle
            )

            if model.isConfirmingEmail {
                ProgressView().tint(BookclubColor.primary)
                    .frame(maxWidth: .infinity)
            } else if let message = model.emailConfirmationMessage {
                BookclubNotice(text: message, isError: !model.emailConfirmationSucceeded)
            }

            Button(model.emailConfirmationSucceeded ? copy.returnToSignIn : copy.backAction) {
                onDone()
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
        }
        .navigationBarTitleDisplayMode(.inline)
        .task(id: token) {
            model.resetConfirmationState()
            await model.confirmEmailVerification(token: token, language: settings.language)
        }
    }

    @ViewBuilder
    private func passwordResetView(token: String) -> some View {
        BookclubPage(topPadding: BookclubSpace.s2, showsPattern: false) {
            BookclubAuthHeader(
                title: model.resetPasswordSucceeded ? copy.verificationConfirmedTitle : copy.resetPasswordTitle,
                subtitle: model.resetPasswordSucceeded
                    ? copy.resetPasswordSuccess
                    : copy.resetPasswordSubtitle
            )

            if !model.resetPasswordSucceeded {
                BookclubField(
                    label: copy.passwordLabel,
                    placeholder: copy.passwordMinimumPlaceholder,
                    text: $model.password,
                    isFocused: focusedField == .password,
                    errorMessage: model.invalidField == .password ? model.validationMessage : nil,
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    textContentType: .newPassword,
                    submitLabel: .next,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: { focusedField = .confirmPassword }
                )
                .focused($focusedField, equals: .password)

                BookclubField(
                    label: copy.confirmPasswordLabel,
                    placeholder: copy.confirmPasswordPlaceholder,
                    text: $model.confirmPassword,
                    isFocused: focusedField == .confirmPassword,
                    errorMessage: model.invalidField == .confirmPassword ? model.validationMessage : nil,
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    textContentType: .newPassword,
                    submitLabel: .go,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: submitPassword
                )
                .focused($focusedField, equals: .confirmPassword)
            }

            if !model.resetPasswordSucceeded,
               model.invalidField == nil,
               let message = model.validationMessage {
                BookclubNotice(text: message, isError: true)
            }

            Button {
                if model.resetPasswordSucceeded {
                    onDone()
                } else {
                    submitPassword()
                }
            } label: {
                if model.isResettingPassword {
                    ProgressView().tint(BookclubColor.onPrimary)
                } else {
                    Text(model.resetPasswordSucceeded ? copy.returnToSignIn : copy.saveChanges)
                }
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .solid,
                    size: .lg,
                    isEnabled: !model.isResettingPassword
                )
            )
            .disabled(model.isResettingPassword)
        }
        .navigationBarTitleDisplayMode(.inline)
        .task(id: token) {
            model.reset()
        }
    }

    private func submitPassword() {
        focusedField = nil
        guard case let .passwordReset(token) = link else { return }
        Task { await model.resetPassword(token: token, language: settings.language) }
    }
}

struct BookclubLaunchView: View {
    @Environment(AppSettings.self) private var settings
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isVisible = false

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ZStack(alignment: .bottomLeading) {
            BookclubColor.surface
                .ignoresSafeArea()

            BookclubHeroArtwork(heightFraction: 0.68)
                .opacity(isVisible ? 1 : 0)

            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Image("BrandMark")
                    .resizable()
                    .scaledToFit()
                    .frame(width: BookclubSpace.s6, height: BookclubSpace.s6)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                    .scaleEffect(isVisible ? 1 : 0.92)

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.launchTitle)
                        .bookclubText(.displayLg)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(copy.launchSubtitle)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                ProgressView()
                    .tint(BookclubColor.primary)
                    .accessibilityLabel(copy.launchSubtitle)
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.bottom, BookclubSpace.s6)
            .opacity(isVisible ? 1 : 0)
            .offset(y: isVisible ? 0 : BookclubSpace.s1)
        }
        .onAppear {
            withAnimation(reduceMotion ? nil : BookclubMotion.expressive) {
                isVisible = true
            }
        }
    }
}
