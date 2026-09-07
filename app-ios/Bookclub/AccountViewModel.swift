import Foundation
import Observation

/// Which field an error belongs to, so the message renders next to the input that
/// caused it rather than in a single notice the reader has to hunt through.
enum AccountField: Hashable {
    case name
    case email
    case password
    case confirmPassword
}

enum AccountRoute: Hashable {
    case signIn
    case createAccount
    case forgotPassword
    case verifyEmail
}

@MainActor
@Observable
final class AccountViewModel {
    @ObservationIgnored private let authService: AuthService?
    @ObservationIgnored private var passwordResetGeneration = UUID()
    @ObservationIgnored private var activePasswordResetToken: String?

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
    var isConfirmingEmail = false
    var emailConfirmationMessage: String?
    var emailConfirmationSucceeded = false

    init(authService: AuthService? = nil) {
        self.authService = authService
    }

    func validateSignIn(language: AppLanguage = .englishUS) -> Bool {
        let copy = BookclubCopy(language: language)
        clearFeedback()

        guard isValidEmail(email) else {
            fail(copy.enterValidEmail, on: .email)
            return false
        }

        guard !password.isEmpty else {
            fail(copy.enterPassword, on: .password)
            return false
        }

        return true
    }

    func validateCreateAccount(language: AppLanguage = .englishUS) -> Bool {
        let copy = BookclubCopy(language: language)
        clearFeedback()

        guard !name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            fail(copy.enterName, on: .name)
            return false
        }

        guard isValidEmail(email) else {
            fail(copy.enterValidEmail, on: .email)
            return false
        }

        guard password.count >= 8 else {
            fail(copy.passwordTooShort, on: .password)
            return false
        }

        guard password == confirmPassword else {
            fail(copy.passwordsDoNotMatch, on: .confirmPassword)
            return false
        }

        return true
    }

    func validatePasswordReset(language: AppLanguage = .englishUS) -> Bool {
        let copy = BookclubCopy(language: language)
        clearFeedback()

        guard isValidEmail(email) else {
            fail(copy.enterValidEmail, on: .email)
            return false
        }

        return true
    }

    func requestPasswordReset(language: AppLanguage = .englishUS) async -> Bool {
        guard !isSubmitting else { return false }
        guard validatePasswordReset(language: language) else { return false }

        let copy = BookclubCopy(language: language)
        guard let authService else {
            validationMessage = copy.authRequestFailed
            return false
        }

        isSubmitting = true
        defer { isSubmitting = false }

        do {
            try await authService.requestPasswordReset(email: normalizedEmail)
            infoMessage = copy.resetRequested
            return true
        } catch {
            validationMessage = message(for: error, fallback: copy)
            invalidField = nil
            return false
        }
    }

    /// Starts a new reset-screen lifetime. Any request started for a previous token
    /// remains cancellable by state, but it can no longer publish into this screen.
    @discardableResult
    func beginPasswordReset(token: String) -> UUID {
        guard activePasswordResetToken != token else { return passwordResetGeneration }

        return replacePasswordReset(token: token)
    }

    /// Replaces the external-link screen even when the provider delivered the same
    /// token again. The view's `.task(id:)` uses `beginPasswordReset` instead, so it
    /// remains an idempotent ensure and does not clear this freshly staged state twice.
    @discardableResult
    func replacePasswordReset(token: String) -> UUID {
        passwordResetGeneration = UUID()
        activePasswordResetToken = token
        clearFormState()
        return passwordResetGeneration
    }

    /// The view captures this ID before starting an unstructured Task. Returning nil
    /// means the link has already been replaced and the action must not start.
    func passwordResetRequestID(for token: String) -> UUID? {
        guard activePasswordResetToken == token else { return nil }
        return passwordResetGeneration
    }

    func resetPassword(
        token: String,
        language: AppLanguage = .englishUS,
        operationID: UUID
    ) async -> Bool {
        guard isCurrentPasswordReset(token: token, generation: operationID) else { return false }

        let copy = BookclubCopy(language: language)
        clearFeedback()
        resetPasswordSucceeded = false

        guard password.count >= 8 else {
            fail(copy.passwordTooShort, on: .password)
            return false
        }

        guard password == confirmPassword else {
            fail(copy.passwordsDoNotMatch, on: .confirmPassword)
            return false
        }

        guard let authService else {
            validationMessage = copy.authRequestFailed
            return false
        }

        isResettingPassword = true
        defer {
            if isCurrentPasswordReset(token: token, generation: operationID) {
                isResettingPassword = false
            }
        }

        do {
            try await authService.resetPassword(
                token: token,
                newPassword: password,
                confirmPassword: confirmPassword
            )
            guard isCurrentPasswordReset(token: token, generation: operationID) else { return false }
            password = ""
            confirmPassword = ""
            resetPasswordSucceeded = true
            infoMessage = copy.resetPasswordSuccess
            return true
        } catch {
            guard isCurrentPasswordReset(token: token, generation: operationID) else { return false }
            validationMessage = message(for: error, fallback: copy)
            invalidField = nil
            return false
        }
    }

    func confirmEmailVerification(token: String, language: AppLanguage = .englishUS) async {
        let copy = BookclubCopy(language: language)
        guard let authService else {
            emailConfirmationMessage = copy.authRequestFailed
            emailConfirmationSucceeded = false
            return
        }

        isConfirmingEmail = true
        emailConfirmationMessage = nil
        emailConfirmationSucceeded = false
        defer { isConfirmingEmail = false }

        do {
            try await authService.confirmEmailVerification(token: token)
            emailConfirmationSucceeded = true
            emailConfirmationMessage = copy.verificationConfirmedBody
            if authService.isAuthenticated {
                try? await authService.refreshCurrentUser()
            }
        } catch {
            emailConfirmationMessage = verificationMessage(for: error, fallback: copy)
        }
    }

    func resetConfirmationState() {
        isConfirmingEmail = false
        emailConfirmationMessage = nil
        emailConfirmationSucceeded = false
    }

    func signIn(language: AppLanguage = .englishUS) async {
        guard validateSignIn(language: language) else { return }

        let copy = BookclubCopy(language: language)
        guard let authService else {
            validationMessage = copy.authRequestFailed
            infoMessage = nil
            return
        }

        isSubmitting = true
        infoMessage = nil
        defer { isSubmitting = false }

        do {
            _ = try await authService.signIn(
                email: normalizedEmail,
                password: password
            )
            // Success needs no message: the reader lands on the home screen, and the
            // credentials should not outlive the form.
            reset()
        } catch {
            validationMessage = message(for: error, fallback: copy)
            invalidField = nil
            infoMessage = nil
        }
    }

    func createAccount(language: AppLanguage = .englishUS) async -> Bool {
        guard validateCreateAccount(language: language) else { return false }

        let copy = BookclubCopy(language: language)
        guard let authService else {
            validationMessage = copy.authRequestFailed
            return false
        }

        isSubmitting = true
        defer { isSubmitting = false }

        do {
            try await authService.signUp(
                name: name.trimmingCharacters(in: .whitespacesAndNewlines),
                email: normalizedEmail,
                password: password,
                confirmPassword: confirmPassword
            )
            password = ""
            confirmPassword = ""
            isPasswordRevealed = false
            return true
        } catch {
            validationMessage = message(for: error, fallback: copy)
            return false
        }
    }

    func resetFeedback() {
        validationMessage = nil
        invalidField = nil
        infoMessage = nil
    }

    /// Clears the error as soon as the reader edits the field it belongs to — the
    /// message has served its purpose the moment they act on it.
    func fieldDidChange(_ field: AccountField) {
        guard invalidField == field else { return }
        validationMessage = nil
        invalidField = nil
    }

    func reset() {
        passwordResetGeneration = UUID()
        activePasswordResetToken = nil
        clearFormState()
    }

    private func clearFormState() {
        name = ""
        email = ""
        password = ""
        confirmPassword = ""
        isPasswordRevealed = false
        isSubmitting = false
        isResettingPassword = false
        resetPasswordSucceeded = false
        resetConfirmationState()
        resetFeedback()
    }

    private func isCurrentPasswordReset(token: String, generation: UUID) -> Bool {
        activePasswordResetToken == token && passwordResetGeneration == generation
    }

    private var normalizedEmail: String {
        email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
    }

    private func message(for error: Error, fallback copy: BookclubCopy) -> String {
        // The API answers in English. Codes we know get the reader's own language;
        // anything else falls through to the server's wording, which beats a generic
        // failure.
        switch (error as? APIClientError)?.errorCode?.rawValue {
        case "INVALID_EMAIL_OR_PASSWORD", "INVALID_PASSWORD":
            return copy.invalidCredentials
        case "EMAIL_ALREADY_EXISTS", "EMAIL_TAKEN", "USER_ALREADY_EXISTS":
            return copy.emailAlreadyRegistered
        case "EMAIL_NOT_VERIFIED":
            return copy.emailNotVerified
        default:
            break
        }

        if let apiError = error as? APIClientError,
           let serverMessage = apiError.serverMessage,
           !serverMessage.isEmpty {
            return serverMessage
        }

        if error is AuthServiceError {
            return copy.sessionTokenMissing
        }

        if error is AuthTokenStoreError {
            return copy.authStorageUnavailable
        }

        return copy.authRequestFailed
    }

    private func fail(_ message: String, on field: AccountField) {
        validationMessage = message
        invalidField = field
    }

    private func verificationMessage(for error: Error, fallback copy: BookclubCopy) -> String {
        switch (error as? APIClientError)?.errorCode?.rawValue {
        case "INVALID_TOKEN", "TOKEN_EXPIRED":
            return copy.verificationLinkExpired
        default:
            return message(for: error, fallback: copy)
        }
    }

    private func clearFeedback() {
        validationMessage = nil
        invalidField = nil
        infoMessage = nil
    }

    private func isValidEmail(_ value: String) -> Bool {
        let normalized = value.trimmingCharacters(in: .whitespacesAndNewlines)
        return normalized.contains("@") && normalized.contains(".") && !normalized.contains(" ")
    }
}
