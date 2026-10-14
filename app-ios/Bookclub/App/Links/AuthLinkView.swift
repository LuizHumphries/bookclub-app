import Foundation
import Observation
import SwiftUI

struct AuthLinkView: View {
    let link: AuthDeepLink
    @Bindable var model: AccountViewModel
    let onDone: () -> Void
    let onRecover: (AuthDeepLink) -> Void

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
        let resultState = model.emailConfirmationResultState
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            BookclubAuthHeader(
                title: verificationTitle(for: resultState),
                subtitle: verificationSubtitle(for: resultState)
            )

            if model.isConfirmingEmail {
                ProgressView().tint(BookclubColor.primary)
                    .frame(maxWidth: .infinity)
            } else if !authLinkNeedsRecovery(resultState),
                      !authLinkRetryIsAvailable(resultState),
                      let message = model.emailConfirmationMessage {
                BookclubNotice(text: message, isError: !model.emailConfirmationSucceeded)
            }

            if authLinkRetryIsAvailable(resultState), !model.isConfirmingEmail {
                Button(copy.retryAction) {
                    Task {
                        await model.retryEmailVerification(
                            token: token,
                            language: settings.language
                        )
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.verify-link.retry")
            }

            if authLinkNeedsRecovery(resultState), !model.isConfirmingEmail {
                Button(copy.requestNewVerificationLink) {
                    onRecover(.verifyEmail(token: token))
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.verify-link.recovery")
            }

            Button(model.emailConfirmationSucceeded ? copy.returnToSignIn : copy.backAction) {
                onDone()
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
            .accessibilityIdentifier("auth.verify-link.return-to-sign-in")
        }
        .accessibilityIdentifier("auth.verify-link")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: token) {
            let operationID = model.beginEmailVerification(token: token)
            await model.confirmEmailVerification(
                token: token,
                language: settings.language,
                operationID: operationID
            )
        }
    }

    @ViewBuilder
    private func passwordResetView(token: String) -> some View {
        let resultState = model.resetPasswordResultState
        let isTerminal = resultState == .terminalExpiredOrUsed || resultState == .terminalMalformed
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            BookclubAuthHeader(
                title: resetTitle(for: resultState),
                subtitle: resetSubtitle(for: resultState)
            )

            if resultState != .succeeded && !isTerminal {
                BookclubField(
                    label: copy.passwordLabel,
                    placeholder: copy.passwordMinimumPlaceholder,
                    text: $model.password,
                    inputAccessibilityIdentifier: "auth.reset-link.password",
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
                    inputAccessibilityIdentifier: "auth.reset-link.confirm-password",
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

            if resultState != .succeeded,
               !authLinkNeedsRecovery(resultState),
               !authLinkRetryIsAvailable(resultState),
               model.invalidField == nil,
                let message = model.validationMessage {
                BookclubNotice(text: message, isError: true)
                    .accessibilityIdentifier("auth.reset-link.message")
            }

            Button {
                if model.resetPasswordSucceeded {
                    onDone()
                } else {
                    submitPassword()
                }
            } label: {
                Text(resetAction(for: resultState))
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .solid,
                    size: .lg,
                    isLoading: model.isResettingPassword
                )
            )
            .disabled(model.isResettingPassword || isTerminal || resultState == .failed)
            .accessibilityIdentifier("auth.reset-link.submit")

            if isTerminal, !model.isResettingPassword {
                Button(copy.requestNewResetLink) {
                    onRecover(.passwordReset(token: token))
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .accessibilityIdentifier("auth.reset-link.recovery")
            }
        }
        .accessibilityIdentifier("auth.reset-link")
        .navigationBarTitleDisplayMode(.inline)
        .task(id: token) {
            model.beginPasswordReset(token: token)
        }
    }

    private func submitPassword() {
        focusedField = nil
        guard case let .passwordReset(token) = link else { return }
        guard let operationID = model.passwordResetRequestID(for: token) else { return }
        Task {
            await model.resetPassword(
                token: token,
                language: settings.language,
                operationID: operationID
            )
        }
    }

    private func verificationTitle(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.verificationConfirmedTitle
        case .terminalExpiredOrUsed: return copy.verificationLinkExpiredTitle
        case .terminalMalformed: return copy.verificationLinkMalformedTitle
        case .retryableConnectivity: return copy.verificationLinkConnectivityTitle
        case .failed: return copy.authLinkFailureTitle
        default: return copy.verificationTitle
        }
    }

    private func verificationSubtitle(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.verificationConfirmedBody
        case .terminalExpiredOrUsed: return copy.verificationLinkExpired
        case .terminalMalformed: return copy.verificationLinkMalformed
        case .retryableConnectivity: return copy.authLinkConnectivityFailure
        case .failed: return copy.authLinkFailure
        default: return copy.verificationSubtitle
        }
    }

    private func resetTitle(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.resetPasswordConfirmedTitle
        case .terminalExpiredOrUsed: return copy.resetPasswordLinkExpiredTitle
        case .terminalMalformed: return copy.resetPasswordLinkMalformedTitle
        case .retryableConnectivity: return copy.resetPasswordLinkConnectivityTitle
        case .failed: return copy.authLinkFailureTitle
        default: return copy.resetPasswordTitle
        }
    }

    private func resetSubtitle(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.resetPasswordSuccess
        case .terminalExpiredOrUsed:
            return copy.resetPasswordLinkExpired
        case .terminalMalformed:
            return copy.resetPasswordLinkMalformed
        case .retryableConnectivity:
            return copy.authLinkConnectivityFailure
        case .failed:
            return copy.authLinkFailure
        default: return copy.resetPasswordSubtitle
        }
    }

    private func resetAction(for state: AuthLinkResultState) -> String {
        switch state {
        case .succeeded: return copy.returnToSignIn
        case .retryableConnectivity: return copy.retryAction
        default: return copy.saveChanges
        }
    }
}
