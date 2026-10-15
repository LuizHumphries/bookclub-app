import SwiftUI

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
