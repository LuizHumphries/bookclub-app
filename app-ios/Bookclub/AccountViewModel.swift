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
    case verificationRecovery
    case emailNotVerified
}

/// The result of consuming an inbound auth link. Terminal token failures are
/// distinct from transport failures so Retry is offered only when appropriate.
enum AuthLinkResultState: Equatable {
    case idle
    case loading
    case succeeded
    case terminalExpiredOrUsed
    case terminalMalformed
    case retryableConnectivity
    case failed
}

@MainActor
@Observable
final class AccountViewModel {
    @ObservationIgnored private let authService: AuthService?
    @ObservationIgnored private var passwordResetGeneration = UUID()
    @ObservationIgnored private var activePasswordResetToken: String?
    @ObservationIgnored private var emailVerificationGeneration = UUID()
    @ObservationIgnored private var activeEmailVerificationToken: String?
    @ObservationIgnored private var resendCooldownTask: Task<Void, Never>?
    /// Bumped whenever the reader leaves a screen; a request that began under an older
    /// value is abandoned and may not publish feedback or loading state.
    @ObservationIgnored private var screenGeneration = UUID()
    @ObservationIgnored private var isRequestingPasswordReset = false
    /// True while a success notice delivered by an auth link must survive the
    /// disappearance of the screens it replaced.
    @ObservationIgnored private var retainsNoticeAcrossDisappear = false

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
        guard validateCreateAccount(language: language) else { return false }

        let copy = BookclubCopy(language: language)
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

    /// Leaves an auth screen: feedback is screen-scoped, and a password carried over to
    /// the next form must come back masked. Typed values stay.
    func leaveScreen() {
        retainsNoticeAcrossDisappear = false
        abandonScreenRequests()
        resetFeedback()
        isPasswordRevealed = false
    }

    /// Auth-link screens (for example a completed password reset) hand off to
    /// sign-in without a navigation call; the reveal state and notices must not
    /// follow the reader onto the next screen.
    func finishAuthLinkHandoff() {
        leaveScreen()
    }

    /// Screen `onDisappear` hook. Unlike an explicit navigation it must not erase a
    /// notice an auth link staged for the next screen.
    func screenDidDisappear() {
        guard !retainsNoticeAcrossDisappear else { return }
        leaveScreen()
    }

    /// Keeps `message` on the sign-in screen even though the screens it replaces disappear.
    func stageRetainedNotice(_ message: String) {
        infoMessage = message
        retainsNoticeAcrossDisappear = true
    }

    private func abandonScreenRequests() {
        screenGeneration = UUID()
        isResendingEmail = false
        if isRequestingPasswordReset {
            isRequestingPasswordReset = false
            isSubmitting = false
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
        retainsNoticeAcrossDisappear = false
        abandonScreenRequests()
        passwordResetGeneration = UUID()
        activePasswordResetToken = nil
        emailVerificationGeneration = UUID()
        activeEmailVerificationToken = nil
        resendCooldownTask?.cancel()
        resendCooldownTask = nil
        resendCooldownSeconds = 0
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
        resetPasswordResultState = .idle
        resetConfirmationState()
        resetFeedback()
    }

    private func isCurrentPasswordReset(token: String, generation: UUID) -> Bool {
        activePasswordResetToken == token && passwordResetGeneration == generation
    }

    private func isCurrentEmailVerification(token: String, generation: UUID) -> Bool {
        activeEmailVerificationToken == token && emailVerificationGeneration == generation
    }

    private func startResendCooldown(seconds: Int) {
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

    private func isEmailNotVerified(_ error: Error) -> Bool {
        guard case let APIClientError.http(status, code, _) = error else { return false }
        return status == 403 && code.rawValue == "EMAIL_NOT_VERIFIED"
    }

    private var normalizedEmail: String {
        email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
    }

    private func message(for error: Error, fallback copy: BookclubCopy) -> String {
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

    private func fail(_ message: String, on field: AccountField) {
        validationMessage = message
        invalidField = field
    }

    private func verificationMessage(for error: Error, fallback copy: BookclubCopy) -> String {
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

    private func authLinkResultState(for error: Error) -> AuthLinkResultState {
        if let apiError = error as? APIClientError, case .transport = apiError {
            return .retryableConnectivity
        }
        switch (error as? APIClientError)?.errorCode?.rawValue {
        case "TOKEN_EXPIRED": return .terminalExpiredOrUsed
        case "INVALID_TOKEN": return .terminalMalformed
        default: return .failed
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
