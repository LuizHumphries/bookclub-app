import SwiftUI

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
