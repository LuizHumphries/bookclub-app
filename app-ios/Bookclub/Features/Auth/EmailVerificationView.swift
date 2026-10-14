import SwiftUI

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
