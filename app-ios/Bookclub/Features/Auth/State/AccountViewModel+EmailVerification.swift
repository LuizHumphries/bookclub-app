import Foundation

extension AccountViewModel {
    /// Sends the non-enumerating verification recovery request. The cooldown belongs to
    /// this model, not the button, so keyboard actions and presentation changes share one
    /// single-flight gate.
    func resendEmailVerification(language: AppLanguage = .englishUS) async -> Bool {
        guard !isResendingEmail, resendCooldownSeconds == 0 else { return false }
        guard isValidEmail(email) else {
            let copy = BookclubCopy(language: language)
            fail(copy.enterValidEmail, on: .email)
            return false
        }

        let copy = BookclubCopy(language: language)
        guard let authService else {
            validationMessage = copy.authRequestFailed
            return false
        }

        let generation = screenGeneration
        isResendingEmail = true
        defer {
            if generation == screenGeneration { isResendingEmail = false }
        }

        do {
            _ = try await authService.resendEmailVerification(email: normalizedEmail)
            guard generation == screenGeneration else { return false }
            infoMessage = copy.resendVerificationAccepted
            validationMessage = nil
            invalidField = nil
            startResendCooldown(seconds: 60)
            return true
        } catch {
            guard generation == screenGeneration else { return false }
            validationMessage = verificationMessage(for: error, fallback: copy)
            invalidField = nil
            if let apiError = error as? APIClientError, apiError.isRateLimited {
                // Retry-After wins; the established cooldown remains the safe fallback
                // when a server omits the optional header.
                startResendCooldown(seconds: max(1, apiError.retryAfterSeconds ?? 60))
            }
            return false
        }
    }

    @discardableResult
    func beginEmailVerification(token: String) -> UUID {
        guard activeEmailVerificationToken != token else { return emailVerificationGeneration }
        return replaceEmailVerification(token: token)
    }

    /// Explicit retry/replacement always invalidates every callback from the old link.
    @discardableResult
    func replaceEmailVerification(token: String) -> UUID {
        emailVerificationGeneration = UUID()
        activeEmailVerificationToken = token
        resetConfirmationState()
        return emailVerificationGeneration
    }

    func confirmEmailVerification(
        token: String,
        language: AppLanguage = .englishUS,
        operationID: UUID? = nil
    ) async {
        let operationID = operationID ?? beginEmailVerification(token: token)
        guard isCurrentEmailVerification(token: token, generation: operationID),
              !isConfirmingEmail else { return }
        // A view recreated for the same link must preserve a terminal result. An
        // explicit retry calls replaceEmailVerification first and gets a new generation.
        guard !emailConfirmationSucceeded, emailConfirmationMessage == nil else { return }

        let copy = BookclubCopy(language: language)
        guard let authService else {
            guard isCurrentEmailVerification(token: token, generation: operationID) else { return }
            emailConfirmationMessage = copy.authRequestFailed
            emailConfirmationSucceeded = false
            emailConfirmationResultState = .failed
            return
        }

        isConfirmingEmail = true
        emailConfirmationResultState = .loading
        emailConfirmationMessage = nil
        emailConfirmationSucceeded = false
        defer {
            if isCurrentEmailVerification(token: token, generation: operationID) {
                isConfirmingEmail = false
            }
        }

        do {
            try await authService.confirmEmailVerification(token: token)
            guard isCurrentEmailVerification(token: token, generation: operationID) else { return }
            emailConfirmationSucceeded = true
            emailConfirmationResultState = .succeeded
            emailConfirmationMessage = copy.verificationConfirmedBody
            if authService.isAuthenticated {
                try? await authService.refreshCurrentUser()
            }
        } catch {
            guard isCurrentEmailVerification(token: token, generation: operationID) else { return }
            emailConfirmationResultState = authLinkResultState(for: error)
            emailConfirmationMessage = verificationMessage(for: error, fallback: copy)
        }
    }

    func retryEmailVerification(
        token: String,
        language: AppLanguage = .englishUS
    ) async {
        guard emailConfirmationResultState == .retryableConnectivity else { return }
        let operationID = replaceEmailVerification(token: token)
        await confirmEmailVerification(
            token: token,
            language: language,
            operationID: operationID
        )
    }

    func resetConfirmationState() {
        isConfirmingEmail = false
        emailConfirmationMessage = nil
        emailConfirmationSucceeded = false
        emailConfirmationResultState = .idle
    }
    func isCurrentEmailVerification(token: String, generation: UUID) -> Bool {
        activeEmailVerificationToken == token && emailVerificationGeneration == generation
    }

    func startResendCooldown(seconds: Int) {
        resendCooldownTask?.cancel()
        resendCooldownSeconds = max(0, seconds)
        resendCooldownTask = Task { @MainActor [weak self] in
            while let self, self.resendCooldownSeconds > 0, !Task.isCancelled {
                try? await Task.sleep(for: .seconds(1))
                guard !Task.isCancelled else { return }
                self.resendCooldownSeconds -= 1
            }
            if !Task.isCancelled {
                self?.resendCooldownTask = nil
            }
        }
    }

    func verificationMessage(for error: Error, fallback copy: BookclubCopy) -> String {
        if let apiError = error as? APIClientError, apiError.isRateLimited {
            return copy.apiErrorTooManyRequests
        }
        switch (error as? APIClientError)?.errorCode?.rawValue {
        case "TOKEN_EXPIRED":
            return copy.verificationLinkExpired
        case "INVALID_TOKEN":
            return copy.verificationLinkMalformed
        case nil:
            if let apiError = error as? APIClientError, case .transport = apiError {
                return copy.authLinkConnectivityFailure
            }
            return message(for: error, fallback: copy)
        default:
            return message(for: error, fallback: copy)
        }
    }

    func authLinkResultState(for error: Error) -> AuthLinkResultState {
        if let apiError = error as? APIClientError, case .transport = apiError {
            return .retryableConnectivity
        }
        switch (error as? APIClientError)?.errorCode?.rawValue {
        case "TOKEN_EXPIRED": return .terminalExpiredOrUsed
        case "INVALID_TOKEN": return .terminalMalformed
        default: return .failed
        }
    }
}
