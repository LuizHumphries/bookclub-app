import Foundation
import Observation
import SwiftUI

struct VerificationRecoveryView: View {
    @Bindable var model: AccountViewModel
    let onReturnToSignIn: () -> Void

    @Environment(AppSettings.self) private var settings
    @FocusState private var isFocused: Bool

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            BookclubAuthHeader(
                title: copy.verificationRecoveryTitle,
                subtitle: copy.verificationRecoverySubtitle
            )
            BookclubField(
                label: copy.emailLabel,
                placeholder: copy.emailPlaceholder,
                text: $model.email,
                inputAccessibilityIdentifier: "auth.verification-recovery.email",
                isFocused: isFocused,
                errorMessage: model.invalidField == .email ? model.validationMessage : nil,
                keyboardType: .emailAddress,
                textContentType: .username,
                submitLabel: .go,
                onSubmit: resend
            )
            .focused($isFocused)
            .onChange(of: model.email) { model.fieldDidChange(.email) }

            if model.invalidField == nil, let message = model.validationMessage {
                BookclubNotice(text: message, isError: true)
                    .accessibilityIdentifier("auth.verification-recovery.message")
            }
            if let message = model.infoMessage {
                BookclubNotice(text: message, isError: false)
                    .accessibilityIdentifier("auth.verification-recovery.message")
            }

            Button(copy.resendVerificationAction, action: resend)
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .solid,
                        size: .lg,
                        isLoading: model.isResendingEmail
                    )
                )
                .disabled(model.isResendingEmail || model.resendCooldownSeconds > 0)
                .accessibilityIdentifier("auth.verification-recovery.submit")

            Button(copy.returnToSignIn, action: onReturnToSignIn)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.verification-recovery.return-to-sign-in")
        }
        .accessibilityIdentifier("auth.verification-recovery")
        .navigationBarTitleDisplayMode(.inline)
        .onDisappear { model.screenDidDisappear() }
    }

    private func resend() {
        isFocused = false
        Task { await model.resendEmailVerification(language: settings.language) }
    }
}
