import SwiftUI

/// The first thing anyone sees. The artwork is the screen — it fills the top and
/// dissolves into the page, with the copy and the two actions weighted to the bottom
/// where a thumb already is.
struct AccountLandingView: View {
    @Bindable var model: AccountViewModel
    let onNavigate: (AccountRoute) -> Void
    var sessionNotice: String? = nil
    var legalAccess = LegalAccessConfiguration()

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ZStack(alignment: .bottom) {
            BookclubColor.surface
                .ignoresSafeArea()

            BookclubHeroArtwork(heightFraction: 0.58)

            VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.landingTitle)
                        .bookclubText(.displayLg)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityIdentifier("auth.landing")

                    Text(copy.landingSubtitle)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                    if let sessionNotice {
                        BookclubNotice(text: sessionNotice, isError: false)
                    }
                }

                VStack(spacing: BookclubSpace.inlineIconLabel) {
                    Button(copy.createAccountAction) {
                        onNavigate(.createAccount)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                    .accessibilityIdentifier("auth.create-account.open")

                    Button(copy.signInAction) {
                        onNavigate(.signIn)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .lg))
                    .accessibilityIdentifier("auth.sign-in.open")
                }

                LegalAccessLinks(legalAccess: legalAccess, copy: copy, centered: true, showsSupport: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.bottom, BookclubSpace.s1)
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}

struct SignInView: View {
    @Bindable var model: AccountViewModel
    let onNavigate: (AccountRoute) -> Void
    let onReturnToLanding: () -> Void

    @Environment(AppSettings.self) private var settings

    @FocusState private var focusedField: AccountField?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    /// An error belongs next to the input that caused it, not in one notice at the
    /// bottom that the reader has to map back onto a field themselves.
    private func message(for field: AccountField) -> String? {
        model.invalidField == field ? model.validationMessage : nil
    }

    private func submit() {
        focusedField = nil
        Task {
            if let route = await model.signIn(language: settings.language) {
                onNavigate(route)
            }
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            decoration: .authPattern,
            topPadding: BookclubSpace.s2
        ) {
            BookclubAuthHeader(
                title: copy.signInTitle,
                subtitle: copy.signInSubtitle
            )

            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                BookclubField(
                    label: copy.emailLabel,
                    placeholder: copy.emailPlaceholder,
                    text: $model.email,
                    inputAccessibilityIdentifier: "auth.sign-in.email",
                    isFocused: focusedField == .email,
                    errorMessage: message(for: .email),
                    keyboardType: .emailAddress,
                    textContentType: .username,
                    submitLabel: .next,
                    onSubmit: { focusedField = .password }
                )
                .focused($focusedField, equals: .email)
                .onChange(of: model.email) { model.fieldDidChange(.email) }

                BookclubField(
                    label: copy.passwordLabel,
                    placeholder: "",
                    text: $model.password,
                    inputAccessibilityIdentifier: "auth.sign-in.password",
                    isFocused: focusedField == .password,
                    errorMessage: message(for: .password),
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    textContentType: .password,
                    submitLabel: .go,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: submit
                )
                .focused($focusedField, equals: .password)
                .onChange(of: model.password) { model.fieldDidChange(.password) }

                AccountInlineLink(
                    title: copy.signInForgotPassword,
                    accessibilityIdentifier: "auth.sign-in.forgot-password"
                ) {
                    onNavigate(.forgotPassword)
                }
            }

            // Only failures that belong to no single field surface here.
            if model.invalidField == nil, let validationMessage = model.validationMessage {
                BookclubNotice(text: validationMessage, isError: true)
            }

            if let infoMessage = model.infoMessage {
                BookclubNotice(text: infoMessage, isError: false)
            }

            Button(action: submit) {
                Text(copy.signInAction)
            }
            .buttonStyle(
                BookclubButtonStyle(variant: .solid, size: .lg, isLoading: model.isSubmitting)
            )
            .accessibilityIdentifier("auth.sign-in.submit")
            .disabled(model.isSubmitting)

            AccountFooterLink(
                prompt: copy.newToBookclub,
                action: copy.createAccountLink
            ) {
                onNavigate(.createAccount)
            }
        }
        .accessibilityIdentifier("auth.sign-in")
        .navigationBarTitleDisplayMode(.inline)
        .onDisappear { model.screenDidDisappear() }
        .navigationBarBackButtonHidden(true)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button {
                    onReturnToLanding()
                } label: {
                    Image(systemName: "arrow.left")
                }
                .accessibilityLabel(copy.backToWelcome)
            }
        }
    }
}

struct CreateAccountView: View {
    @Bindable var model: AccountViewModel
    let onNavigate: (AccountRoute) -> Void
    var legalAccess = LegalAccessConfiguration()

    @Environment(AppSettings.self) private var settings

    @FocusState private var focusedField: AccountField?

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private func message(for field: AccountField) -> String? {
        model.invalidField == field ? model.validationMessage : nil
    }

    private func submit() {
        focusedField = nil
        Task {
            if await model.createAccount(language: settings.language) {
                onNavigate(.verifyEmail)
            }
        }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            decoration: .authPattern,
            topPadding: BookclubSpace.s2
        ) {
            BookclubAuthHeader(
                title: copy.createTitle,
                subtitle: copy.createSubtitle
            )

            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                BookclubField(
                    label: copy.nameLabel,
                    placeholder: copy.namePlaceholder,
                    text: $model.name,
                    inputAccessibilityIdentifier: "auth.create-account.name",
                    isFocused: focusedField == .name,
                    errorMessage: message(for: .name),
                    textContentType: .name,
                    submitLabel: .next,
                    inputAutocapitalization: .words,
                    onSubmit: { focusedField = .email }
                )
                .focused($focusedField, equals: .name)
                .onChange(of: model.name) { model.fieldDidChange(.name) }

                BookclubField(
                    label: copy.emailLabel,
                    placeholder: copy.emailPlaceholder,
                    text: $model.email,
                    inputAccessibilityIdentifier: "auth.create-account.email",
                    isFocused: focusedField == .email,
                    errorMessage: message(for: .email),
                    keyboardType: .emailAddress,
                    textContentType: .username,
                    submitLabel: .next,
                    onSubmit: { focusedField = .password }
                )
                .focused($focusedField, equals: .email)
                .onChange(of: model.email) { model.fieldDidChange(.email) }

                BookclubField(
                    label: copy.passwordLabel,
                    placeholder: copy.passwordMinimumPlaceholder,
                    text: $model.password,
                    inputAccessibilityIdentifier: "auth.create-account.password",
                    isFocused: focusedField == .password,
                    errorMessage: message(for: .password),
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
                .onChange(of: model.password) { model.fieldDidChange(.password) }

                BookclubField(
                    label: copy.confirmPasswordLabel,
                    placeholder: copy.confirmPasswordPlaceholder,
                    text: $model.confirmPassword,
                    inputAccessibilityIdentifier: "auth.create-account.confirm-password",
                    isFocused: focusedField == .confirmPassword,
                    errorMessage: message(for: .confirmPassword),
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    textContentType: .newPassword,
                    submitLabel: .go,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: submit
                )
                .focused($focusedField, equals: .confirmPassword)
                .onChange(of: model.confirmPassword) { model.fieldDidChange(.confirmPassword) }
            }

            if model.invalidField == nil, let validationMessage = model.validationMessage {
                BookclubNotice(text: validationMessage, isError: true)
            }

            Button(action: submit) {
                Text(copy.createAccountAction)
            }
            .buttonStyle(
                BookclubButtonStyle(variant: .solid, size: .lg, isLoading: model.isSubmitting)
            )
            .accessibilityIdentifier("auth.create-account.submit")
            .disabled(model.isSubmitting)

            LegalAccessLinks(
                legalAccess: legalAccess,
                copy: copy,
                introductoryText: copy.createTerms
            )

            AccountFooterLink(
                prompt: copy.alreadyHaveAccount,
                action: copy.signInInstead
            ) {
                onNavigate(.signIn)
            }
        }
        .accessibilityIdentifier("auth.create-account")
        .navigationBarTitleDisplayMode(.inline)
        // The native back button pops without any closure; re-mask the inherited password.
        .onDisappear { model.screenDidDisappear() }
    }
}

struct PasswordResetView: View {
    @Bindable var model: AccountViewModel

    @Environment(AppSettings.self) private var settings

    @FocusState private var isFocused: Bool

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private func submit() {
        isFocused = false
        Task { await model.requestPasswordReset(language: settings.language) }
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            decoration: .authPattern,
            topPadding: BookclubSpace.s2
        ) {
            BookclubAuthHeader(
                title: copy.resetTitle,
                subtitle: copy.resetSubtitle
            )

            BookclubField(
                label: copy.emailLabel,
                placeholder: copy.emailPlaceholder,
                text: $model.email,
                inputAccessibilityIdentifier: "auth.reset-request.email",
                isFocused: isFocused,
                errorMessage: model.invalidField == .email ? model.validationMessage : nil,
                keyboardType: .emailAddress,
                textContentType: .username,
                submitLabel: .go,
                onSubmit: submit
            )
            .focused($isFocused)
            .onChange(of: model.email) { model.fieldDidChange(.email) }

            if model.invalidField == nil, let validationMessage = model.validationMessage {
                BookclubNotice(text: validationMessage, isError: true)
                    .accessibilityIdentifier("auth.reset-request.message")
            }

            if let infoMessage = model.infoMessage {
                BookclubNotice(text: infoMessage, isError: false)
                    .accessibilityIdentifier("auth.reset-request.message")
            }

            Button(copy.sendResetLink, action: submit)
                .buttonStyle(
                    BookclubButtonStyle(variant: .solid, size: .lg, isLoading: model.isSubmitting)
                )
                .disabled(model.isSubmitting)
                .accessibilityIdentifier("auth.reset-request.submit")

            Text(copy.resetSecurityNote)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .accessibilityIdentifier("auth.reset-request")
        .navigationBarTitleDisplayMode(.inline)
        .onDisappear { model.screenDidDisappear() }
    }
}

struct EmailVerificationView: View {
    @Bindable var model: AccountViewModel
    let onReturnToSignIn: () -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            decoration: .authPattern,
            topPadding: BookclubSpace.s2
        ) {
            BookclubAuthHeader(
                title: copy.signupPasswordSetupTitle,
                subtitle: copy.signupPasswordSetupMessage(model.email)
            )

            if !model.email.isEmpty {
                Text(model.email)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                    .padding(.horizontal, BookclubSpace.cardPadding)
                    .padding(.vertical, BookclubSpace.stackSm)
                    .background(BookclubColor.primaryFixed)
                    .clipShape(Capsule())
            }

            if model.isResendingEmail {
                ProgressView(copy.resendVerificationPending)
                    .tint(BookclubColor.primary)
            } else if model.resendCooldownSeconds > 0 {
                Text(copy.resendVerificationCooldown(model.resendCooldownSeconds))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            } else {
                Button(copy.resendVerificationAction) {
                    Task { await model.resendEmailVerification(language: settings.language) }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.email-instructions.resend")
            }

            if let message = model.infoMessage {
                BookclubNotice(text: message, isError: false)
                    .accessibilityIdentifier("auth.email-instructions.message")
            }
            if model.invalidField == nil,
               let message = model.validationMessage {
                BookclubNotice(text: message, isError: true)
                    .accessibilityIdentifier("auth.email-instructions.message")
            }

            Button(copy.returnToSignIn) {
                onReturnToSignIn()
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
            .accessibilityIdentifier("auth.email-instructions.return-to-sign-in")
        }
        .accessibilityIdentifier("auth.email-instructions")
        .navigationBarTitleDisplayMode(.inline)
        .onDisappear { model.screenDidDisappear() }
    }
}

/// Dedicated signed-out state reached only when sign-in returns the
/// `403 EMAIL_NOT_VERIFIED` contract error. It intentionally keeps the address
/// read-only and the password out of memory before this view is shown.
struct EmailNotVerifiedView: View {
    @Bindable var model: AccountViewModel
    let onReturnToSignIn: () -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            decoration: .authPattern,
            topPadding: BookclubSpace.s2
        ) {
            BookclubAuthHeader(
                title: copy.emailNotVerifiedTitle,
                subtitle: copy.emailNotVerifiedBody
            )

            if !model.email.isEmpty {
                Text(model.email)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                    .padding(.horizontal, BookclubSpace.cardPadding)
                    .padding(.vertical, BookclubSpace.stackSm)
                    .background(BookclubColor.primaryFixed)
                    .clipShape(Capsule())
                    .accessibilityLabel(copy.emailLabel)
                    .accessibilityValue(model.email)
            }

            if model.isResendingEmail {
                ProgressView(copy.resendVerificationPending)
                    .tint(BookclubColor.primary)
            } else if model.resendCooldownSeconds > 0 {
                Text(copy.resendVerificationCooldown(model.resendCooldownSeconds))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            } else {
                Button(copy.resendVerificationAction) {
                    Task { await model.resendEmailVerification(language: settings.language) }
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                .disabled(model.email.isEmpty)
                .accessibilityIdentifier("auth.email-not-verified.resend")
            }

            if let message = model.infoMessage {
                BookclubNotice(text: message, isError: false)
                    .accessibilityIdentifier("auth.email-not-verified.message")
            }
            if model.invalidField == nil,
               let message = model.validationMessage {
                BookclubNotice(text: message, isError: true)
                    .accessibilityIdentifier("auth.email-not-verified.message")
            }

            Button(copy.returnToSignIn, action: onReturnToSignIn)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.email-not-verified.return-to-sign-in")
        }
        .accessibilityIdentifier("auth.email-not-verified")
        .navigationBarTitleDisplayMode(.inline)
        .onDisappear { model.screenDidDisappear() }
    }
}

/// A quiet link on the page. `BookclubButtonStyle` pads a `text` button so it reads as a
/// control; a link inside a form has to line up with the leading edge instead.
private struct AccountInlineLink: View {
    let title: String
    let accessibilityIdentifier: String
    let onTap: () -> Void

    var body: some View {
        Button(title, action: onTap)
            .accessibilityIdentifier(accessibilityIdentifier)
            .buttonStyle(.plain)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .frame(minHeight: BookclubSpace.tapTarget, alignment: .leading)
    }
}

/// "Novo por aqui? Criar conta" — one sentence with the second half tappable, sitting
/// against the leading edge like everything else on the screen.
private struct AccountFooterLink: View {
    let prompt: String
    let action: String
    let onTap: () -> Void

    var body: some View {
        HStack(spacing: BookclubSpace.inlineIconLabel) {
            Text(prompt)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Button(action, action: onTap)
                .buttonStyle(.plain)
                .foregroundStyle(BookclubColor.primary)
                .fontWeight(.bold)
        }
        .bookclubText(.labelBold)
        .fontWeight(.regular)
    }
}

/// Public legal destinations are deliberately rendered as actions so a missing or
/// rejected build value can explain itself instead of opening an invented URL.
struct LegalAccessLinks: View {
    let legalAccess: LegalAccessConfiguration
    let copy: BookclubCopy
    var introductoryText: String?
    var centered = false
    var showsSupport = false

    @Environment(\.openURL) private var openURL
    @State private var feedback: String?

    var body: some View {
        VStack(alignment: centered ? .center : .leading, spacing: BookclubSpace.tightGap) {
            if let introductoryText {
                Text(introductoryText)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            ViewThatFits(in: .horizontal) {
                HStack(spacing: BookclubSpace.relatedSiblings) {
                    legalButton(copy.privacyPolicy, url: legalAccess.privacyPolicyURL)
                    legalButton(copy.termsAndCommunityStandards, url: legalAccess.termsURL)
                    if showsSupport {
                        legalButton(copy.support, url: legalAccess.supportURL, unavailableMessage: copy.supportUnavailable)
                    }
                }

                VStack(alignment: centered ? .center : .leading, spacing: BookclubSpace.tightGap) {
                    legalButton(copy.privacyPolicy, url: legalAccess.privacyPolicyURL)
                    legalButton(copy.termsAndCommunityStandards, url: legalAccess.termsURL)
                    if showsSupport {
                        legalButton(copy.support, url: legalAccess.supportURL, unavailableMessage: copy.supportUnavailable)
                    }
                }
            }

            if let feedback {
                Text(feedback)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .frame(maxWidth: .infinity, alignment: centered ? .center : .leading)
    }

    @ViewBuilder
    private func legalButton(_ title: String, url: URL?, unavailableMessage: String? = nil) -> some View {
        Button(title) {
            guard let url else {
                feedback = unavailableMessage ?? copy.legalLinkUnavailable
                return
            }
            openURL(url) { accepted in
                feedback = accepted ? nil : copy.legalLinkOpenFailed
            }
        }
        .buttonStyle(.plain)
        .bookclubText(.labelSm)
        .multilineTextAlignment(centered ? .center : .leading)
        .fontWeight(.bold)
        .foregroundStyle(BookclubColor.primary)
        .frame(minHeight: BookclubSpace.tapTarget, alignment: .leading)
        .accessibilityAddTraits(.isLink)
    }
}
