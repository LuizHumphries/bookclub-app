import Foundation

extension AccountViewModel {
    @discardableResult
    func signIn(language: AppLanguage = .englishUS) async -> AccountRoute? {
        guard !isSubmitting else { return nil }
        guard validateSignIn(language: language) else { return nil }

        let copy = BookclubCopy(language: language)
        guard let authService else {
            validationMessage = copy.authRequestFailed
            infoMessage = nil
            return nil
        }

        let submittedEmail = normalizedEmail
        email = submittedEmail
        isSubmitting = true
        infoMessage = nil
        defer { isSubmitting = false }

        do {
            _ = try await authService.signIn(
                email: submittedEmail,
                password: password
            )
            // Success needs no message: the reader lands on the home screen, and the
            // credentials should not outlive the form.
            reset()
            return nil
        } catch {
            if isEmailNotVerified(error) {
                // A 403 is a dedicated verification handoff only when the decoded
                // stable code says so. Never install a session for this response.
                email = submittedEmail
                password = ""
                confirmPassword = ""
                isPasswordRevealed = false
                validationMessage = nil
                invalidField = nil
                infoMessage = nil
                return .emailNotVerified
            }
            validationMessage = message(for: error, fallback: copy)
            invalidField = nil
            infoMessage = nil
        }
        return nil
    }

    func createAccount(language: AppLanguage = .englishUS) async -> Bool {
        guard !isSubmitting else { return false }
        underAgeRejected = false
        guard validateCreateAccount(language: language) else { return false }

        let copy = BookclubCopy(language: language)
        guard let currentTermsPolicy,
              termsPolicyLocale == language,
              acceptedTermsVersion == currentTermsPolicy.version else {
            validationMessage = copy.termsAcceptanceRequired
            invalidField = nil
            return false
        }
        guard let authService else {
            validationMessage = copy.authRequestFailed
            return false
        }

        let submittedEmail = normalizedEmail
        email = submittedEmail
        isSubmitting = true
        defer { isSubmitting = false }

        do {
            try await authService.signUp(
                name: name.trimmingCharacters(in: .whitespacesAndNewlines),
                email: submittedEmail,
                password: password,
                confirmPassword: confirmPassword,
                acceptedTermsVersion: currentTermsPolicy.version,
                termsLocale: language,
                birthYear: birthYear,
                birthMonth: birthMonth
            )
            password = ""
            confirmPassword = ""
            isPasswordRevealed = false
            return true
        } catch {
            if (error as? APIClientError)?.errorCode?.rawValue == "AGE_UNDER_MINIMUM" {
                // Keep nothing from an under-16 attempt: no name, email, password or birth date.
                clearFormState()
                acceptedTermsVersion = nil
                underAgeRejected = true
                return false
            }
            if (error as? APIClientError)?.errorCode?.rawValue == "TERMS_VERSION_OUTDATED" {
                acceptedTermsVersion = nil
                await loadCurrentTermsPolicy(language: language, force: true)
                validationMessage = copy.termsUpdated
                invalidField = nil
                return false
            }
            if (error as? APIClientError)?.errorCode?.rawValue == "TERMS_NOT_PUBLISHED" {
                self.currentTermsPolicy = nil
                acceptedTermsVersion = nil
                termsPolicyRequestFailed = true
                validationMessage = copy.termsUnavailable
                invalidField = nil
                return false
            }
            validationMessage = message(for: error, fallback: copy)
            return false
        }
    }

    func loadCurrentTermsPolicy(language: AppLanguage, force: Bool = false) async {
        if !force, termsPolicyLocale == language, currentTermsPolicy != nil { return }
        termsPolicyRequestGeneration &+= 1
        let requestGeneration = termsPolicyRequestGeneration
        // Drop the previous policy and acceptance before awaiting, so sign-up cannot
        // submit the old locale's acceptance while the new policy is loading.
        currentTermsPolicy = nil
        acceptedTermsVersion = nil
        isLoadingCurrentTermsPolicy = true
        termsPolicyRequestFailed = false
        termsPolicyLocale = language

        guard let authService else {
            isLoadingCurrentTermsPolicy = false
            termsPolicyRequestFailed = true
            return
        }

        do {
            let policy = try await authService.currentTermsPolicy(language: language)
            guard requestGeneration == termsPolicyRequestGeneration else { return }
            currentTermsPolicy = policy
            termsPolicyRequestFailed = false
        } catch {
            guard requestGeneration == termsPolicyRequestGeneration else { return }
            termsPolicyRequestFailed = true
        }
        isLoadingCurrentTermsPolicy = false
    }

    func formattedTermsEffectiveDate(language: AppLanguage) -> String? {
        guard let dateValue = currentTermsPolicy?.effectiveDate else { return nil }
        let parser = DateFormatter()
        parser.locale = Locale(identifier: "en_US_POSIX")
        parser.dateFormat = "yyyy-MM-dd"
        guard let date = parser.date(from: dateValue) else { return nil }
        let formatter = DateFormatter()
        formatter.locale = language.locale
        formatter.dateStyle = .long
        formatter.timeStyle = .none
        return formatter.string(from: date)
    }
    func isEmailNotVerified(_ error: Error) -> Bool {
        guard case let APIClientError.http(status, code, _) = error else { return false }
        return status == 403 && code.rawValue == "EMAIL_NOT_VERIFIED"
    }

    func message(for error: Error, fallback copy: BookclubCopy) -> String {
        // The API answers in English. Codes we know get the reader's own language;
        // unknown codes use a safe localized fallback. The raw server message stays
        // available for diagnostics and is never rendered here.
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

        if error is AuthServiceError {
            return copy.sessionTokenMissing
        }

        if error is AuthTokenStoreError {
            return copy.authStorageUnavailable
        }

        return localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.authRequestFailed)
    }
}
