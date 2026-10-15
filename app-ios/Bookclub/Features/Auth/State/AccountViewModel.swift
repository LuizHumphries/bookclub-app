import Foundation
import Observation

@MainActor
@Observable
final class AccountViewModel {
    @ObservationIgnored let authService: AuthService?
    @ObservationIgnored var passwordResetGeneration = UUID()
    @ObservationIgnored var activePasswordResetToken: String?
    @ObservationIgnored var emailVerificationGeneration = UUID()
    @ObservationIgnored var activeEmailVerificationToken: String?
    @ObservationIgnored var resendCooldownTask: Task<Void, Never>?
    /// Bumped whenever the reader leaves a screen; a request that began under an older
    /// value is abandoned and may not publish feedback or loading state.
    @ObservationIgnored var screenGeneration = UUID()
    @ObservationIgnored var isRequestingPasswordReset = false
    /// True while a success notice delivered by an auth link must survive the
    /// disappearance of the screens it replaced.
    @ObservationIgnored var retainsNoticeAcrossDisappear = false

    var name = ""
    var email = ""
    var password = ""
    var confirmPassword = ""
    var isPasswordRevealed = false
    var validationMessage: String?
    var invalidField: AccountField?
    var infoMessage: String?
    var isSubmitting = false
    var isResettingPassword = false
    var resetPasswordSucceeded = false
    var resetPasswordResultState: AuthLinkResultState = .idle
    var isConfirmingEmail = false
    var emailConfirmationMessage: String?
    var emailConfirmationSucceeded = false
    var emailConfirmationResultState: AuthLinkResultState = .idle
    var isResendingEmail = false
    var resendCooldownSeconds = 0

    init(authService: AuthService? = nil) {
        self.authService = authService
    }

    var normalizedEmail: String {
        email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
    }

    func clearFeedback() {
        validationMessage = nil
        invalidField = nil
        infoMessage = nil
    }
}
