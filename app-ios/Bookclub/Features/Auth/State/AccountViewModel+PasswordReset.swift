import Foundation

extension AccountViewModel {
    func requestPasswordReset(language: AppLanguage = .englishUS) async -> Bool {
        guard !isSubmitting else { return false }
        guard validatePasswordReset(language: language) else { return false }

        let copy = BookclubCopy(language: language)
        guard let authService else {
            validationMessage = copy.authRequestFailed
            return false
        }

        let generation = screenGeneration
        isSubmitting = true
        isRequestingPasswordReset = true
        defer {
            if generation == screenGeneration {
                isSubmitting = false
                isRequestingPasswordReset = false
            }
        }

        do {
            try await authService.requestPasswordReset(email: normalizedEmail)
            guard generation == screenGeneration else { return false }
            infoMessage = copy.resetRequested
            return true
        } catch {
            guard generation == screenGeneration else { return false }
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
        guard !isResettingPassword else { return false }

        let copy = BookclubCopy(language: language)
        clearFeedback()
        resetPasswordSucceeded = false

        guard password.count >= Self.minimumPasswordLength else {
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
        resetPasswordResultState = .loading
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
            resetPasswordResultState = .succeeded
            infoMessage = copy.resetPasswordSuccess
            return true
        } catch {
            guard isCurrentPasswordReset(token: token, generation: operationID) else { return false }
            resetPasswordResultState = authLinkResultState(for: error)
            validationMessage = message(for: error, fallback: copy)
            invalidField = nil
            return false
        }
    }

    func isCurrentPasswordReset(token: String, generation: UUID) -> Bool {
        activePasswordResetToken == token && passwordResetGeneration == generation
    }
}
