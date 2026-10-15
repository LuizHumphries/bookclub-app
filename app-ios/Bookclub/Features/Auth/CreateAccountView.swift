import SwiftUI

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
