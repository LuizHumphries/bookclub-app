import SwiftUI

struct AccountLandingView: View {
    @Bindable var model: AccountViewModel
    let onNavigate: (AccountRoute) -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubAuthScrollView(topPadding: BookclubSpace.s6) {
            BookclubBrandTile(size: 112)
                .frame(maxWidth: .infinity)

            BookclubAuthHeader(
                title: copy.landingTitle,
                subtitle: copy.landingSubtitle
            )

            VStack(spacing: BookclubSpace.stackSm) {
                // One gradient surface per viewport — this is it.
                Button(copy.createAccountAction) {
                    onNavigate(.createAccount)
                }
                .buttonStyle(BookclubButtonStyle(variant: .primary, size: .lg))

                Button(copy.signInAction) {
                    onNavigate(.signIn)
                }
                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .lg))
            }
            .padding(.top, BookclubSpace.s1)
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
        Task { await model.signIn(language: settings.language) }
    }

    var body: some View {
        BookclubAuthScrollView {
            BookclubBrandTile()
                .frame(maxWidth: .infinity)

            BookclubAuthHeader(
                title: copy.signInTitle,
                subtitle: copy.signInSubtitle
            )

            BookclubCard {
                BookclubField(
                    label: copy.emailLabel,
                    placeholder: copy.emailPlaceholder,
                    text: $model.email,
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
                    isFocused: focusedField == .password,
                    errorMessage: message(for: .password),
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    showsSeparator: false,
                    textContentType: .password,
                    submitLabel: .go,
                    revealLabel: copy.showPassword,
                    hideLabel: copy.hidePassword,
                    onSubmit: submit
                )
                .focused($focusedField, equals: .password)
                .onChange(of: model.password) { model.fieldDidChange(.password) }
            }

            Button(copy.signInForgotPassword) {
                onNavigate(.forgotPassword)
            }
            .buttonStyle(.plain)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget, alignment: .trailing)

            // Only failures that belong to no single field surface here.
            if model.invalidField == nil, let validationMessage = model.validationMessage {
                BookclubNotice(text: validationMessage, isError: true)
            }

            if let infoMessage = model.infoMessage {
                BookclubNotice(text: infoMessage, isError: false)
            }

            Button(action: submit) {
                if model.isSubmitting {
                    ProgressView()
                        .tint(BookclubColor.onGradient)
                } else {
                    Text(copy.signInAction)
                }
            }
            .buttonStyle(
                BookclubButtonStyle(variant: .primary, size: .lg, isEnabled: !model.isSubmitting)
            )
            .disabled(model.isSubmitting)

            HStack(spacing: 5) {
                Text(copy.newToBookclub)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                Button(copy.createAccountLink) {
                    onNavigate(.createAccount)
                }
                .buttonStyle(.plain)
                .foregroundStyle(BookclubColor.primary)
                .fontWeight(.bold)
            }
            .bookclubText(.labelBold)
            .fontWeight(.regular)
            .frame(maxWidth: .infinity)
        }
        .navigationBarTitleDisplayMode(.inline)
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
        BookclubAuthScrollView {
            BookclubAuthHeader(
                title: copy.createTitle,
                subtitle: copy.createSubtitle,
                centered: false
            )

            BookclubCard {
                BookclubField(
                    label: copy.nameLabel,
                    placeholder: copy.namePlaceholder,
                    text: $model.name,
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
                    isFocused: focusedField == .confirmPassword,
                    errorMessage: message(for: .confirmPassword),
                    isSecure: true,
                    isRevealed: $model.isPasswordRevealed,
                    showsVisibilityToggle: true,
                    showsSeparator: false,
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
                if model.isSubmitting {
                    ProgressView()
                        .tint(BookclubColor.onGradient)
                } else {
                    Text(copy.createAccountAction)
                }
            }
            .buttonStyle(
                BookclubButtonStyle(variant: .primary, size: .lg, isEnabled: !model.isSubmitting)
            )
            .disabled(model.isSubmitting)

            Text(copy.createTerms)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)

            HStack(spacing: 5) {
                Text(copy.alreadyHaveAccount)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                Button(copy.signInInstead) {
                    onNavigate(.signIn)
                }
                .buttonStyle(.plain)
                .foregroundStyle(BookclubColor.primary)
                .fontWeight(.bold)
            }
            .bookclubText(.labelBold)
            .fontWeight(.regular)
            .frame(maxWidth: .infinity)
        }
        .navigationBarTitleDisplayMode(.inline)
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
        _ = model.validatePasswordReset(language: settings.language)
    }

    var body: some View {
        BookclubAuthScrollView {
            BookclubAuthHeader(
                title: copy.resetTitle,
                subtitle: copy.resetSubtitle,
                centered: false
            )

            BookclubCard {
                BookclubField(
                    label: copy.emailLabel,
                    placeholder: copy.emailPlaceholder,
                    text: $model.email,
                    isFocused: isFocused,
                    errorMessage: model.invalidField == .email ? model.validationMessage : nil,
                    showsSeparator: false,
                    keyboardType: .emailAddress,
                    textContentType: .username,
                    submitLabel: .go,
                    onSubmit: submit
                )
                .focused($isFocused)
                .onChange(of: model.email) { model.fieldDidChange(.email) }
            }

            if let infoMessage = model.infoMessage {
                BookclubNotice(text: infoMessage, isError: false)
            }

            Button(copy.sendResetLink, action: submit)
                .buttonStyle(BookclubButtonStyle(variant: .primary, size: .lg))

            Text(copy.resetSecurityNote)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)
        }
        .navigationBarTitleDisplayMode(.inline)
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
        BookclubAuthScrollView(topPadding: BookclubSpace.s5) {
            Image(systemName: "envelope.open")
                .font(.system(size: 40, weight: .medium))
                .foregroundStyle(BookclubColor.primary)
                .frame(maxWidth: .infinity)
                .accessibilityHidden(true)

            BookclubAuthHeader(
                title: copy.verificationTitle,
                subtitle: copy.verificationSubtitle
            )

            if !model.email.isEmpty {
                Text(model.email)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                    .padding(.horizontal, BookclubSpace.cardPadding)
                    .padding(.vertical, BookclubSpace.stackSm)
                    .background(BookclubColor.primaryFixed)
                    .clipShape(Capsule())
                    .frame(maxWidth: .infinity)
            }

            Text(copy.verificationNote)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(.center)
                .frame(maxWidth: .infinity)

            Button(copy.returnToSignIn) {
                onReturnToSignIn()
            }
            .buttonStyle(BookclubButtonStyle(variant: .primary, size: .lg))
        }
        .navigationBarTitleDisplayMode(.inline)
    }
}
