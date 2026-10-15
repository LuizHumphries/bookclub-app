import SwiftUI

struct PasswordResetRequestView: View {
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
