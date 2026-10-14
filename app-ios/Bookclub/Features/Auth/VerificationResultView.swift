import Foundation
import Observation
import SwiftUI

struct VerificationResultView: View {
    let token: String
    @Bindable var model: AccountViewModel
    let onDone: () -> Void
    let onRecover: (AuthDeepLink) -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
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
}
