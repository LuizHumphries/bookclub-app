import Foundation

extension AccountViewModel {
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

    /// Matches the API policy and the "at least 8 characters" copy.
    static let minimumPasswordLength = 8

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

        guard password.count >= Self.minimumPasswordLength else {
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

    func fail(_ message: String, on field: AccountField) {
        validationMessage = message
        invalidField = field
    }

    func isValidEmail(_ value: String) -> Bool {
        let normalized = value.trimmingCharacters(in: .whitespacesAndNewlines)
        return normalized.contains("@") && normalized.contains(".") && !normalized.contains(" ")
    }
}
