import Foundation
import Observation

enum AccountRoute: Hashable {
    case signIn
    case createAccount
    case forgotPassword
    case verifyEmail
    case settings
}

@MainActor
@Observable
final class AccountViewModel {
    @ObservationIgnored private let authService: AuthService?

    var name = ""
    var email = ""
    var password = ""
    var confirmPassword = ""
    var isPasswordRevealed = false
    var validationMessage: String?
    var infoMessage: String?
    var isSubmitting = false

    init(authService: AuthService? = nil) {
        self.authService = authService
    }

    func validateSignIn(language: AppLanguage = .englishUS) -> Bool {
        let copy = BookclubCopy(language: language)
        clearFeedback()

        guard isValidEmail(email) else {
            validationMessage = copy.enterValidEmail
            return false
        }

        guard !password.isEmpty else {
            validationMessage = copy.enterPassword
            return false
        }

        infoMessage = copy.signInReady
        return true
    }

    func validateCreateAccount(language: AppLanguage = .englishUS) -> Bool {
        let copy = BookclubCopy(language: language)
        clearFeedback()

        guard !name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else {
            validationMessage = copy.enterName
            return false
        }

        guard isValidEmail(email) else {
            validationMessage = copy.enterValidEmail
            return false
        }

        guard password.count >= 8 else {
            validationMessage = copy.passwordTooShort
            return false
        }

        guard password == confirmPassword else {
            validationMessage = copy.passwordsDoNotMatch
            return false
        }

        return true
    }

    func validatePasswordReset(language: AppLanguage = .englishUS) -> Bool {
        let copy = BookclubCopy(language: language)
        clearFeedback()

        guard isValidEmail(email) else {
            validationMessage = copy.enterValidEmail
            return false
        }

        infoMessage = copy.resetRequested
        return true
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
            let user = try await authService.signIn(
                email: normalizedEmail,
                password: password
            )
            infoMessage = copy.signedIn(user.displayName)
        } catch {
            validationMessage = message(for: error, fallback: copy)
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
            _ = try await authService.signUp(
                name: name.trimmingCharacters(in: .whitespacesAndNewlines),
                email: normalizedEmail,
                password: password,
                confirmPassword: confirmPassword
            )
            return true
        } catch {
            validationMessage = message(for: error, fallback: copy)
            return false
        }
    }

    func resetFeedback() {
        validationMessage = nil
        infoMessage = nil
    }

    func reset() {
        name = ""
        email = ""
        password = ""
        confirmPassword = ""
        isPasswordRevealed = false
        isSubmitting = false
        resetFeedback()
    }

    private var normalizedEmail: String {
        email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
    }

    private func message(for error: Error, fallback copy: BookclubCopy) -> String {
        if let apiError = error as? APIClientError,
           let serverMessage = apiError.serverMessage,
           !serverMessage.isEmpty {
            return serverMessage
        }

        if error is AuthServiceError {
            return copy.sessionTokenMissing
        }

        return copy.authRequestFailed
    }

    private func clearFeedback() {
        validationMessage = nil
        infoMessage = nil
    }

    private func isValidEmail(_ value: String) -> Bool {
        let normalized = value.trimmingCharacters(in: .whitespacesAndNewlines)
        return normalized.contains("@") && normalized.contains(".") && !normalized.contains(" ")
    }
}
