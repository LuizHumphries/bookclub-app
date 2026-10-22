import Foundation
import Observation

private struct PendingAccountExportAttempt {
    let mutationID: String
    let format: String
    let previousRequestID: String?
}

/// Sign-out is reversible, so it happens on the first tap. Deletion is not, so it
/// costs a second step and the current password — which the API demands anyway.
@MainActor
@Observable
final class AccountTabViewModel {
    @ObservationIgnored private let authService: AuthService?
    @ObservationIgnored private let accountExportService: (any AccountExportServicing)?
    @ObservationIgnored private var accountExportSessionGeneration: UUID?
    @ObservationIgnored private var accountExportOperationGeneration: UInt64 = 0
    @ObservationIgnored private var pendingAccountExportAttempt: PendingAccountExportAttempt?

    var isSigningOut = false
    var errorMessage: String?

    var accountExportRequest: AccountExportRequest?
    var isLoadingAccountExport = false
    var isRequestingAccountExport = false
    var accountExportErrorMessage: String?
    // Until an authenticated GET confirms the current state, a missing request
    // is not enough evidence that there is no server-side cooldown.
    var needsAccountExportStatusRefresh = true

    var isChangingPassword = false
    var isSendingResetLink = false
    var resetLinkMessage: String?
    var resetLinkFailed = false

    var isSendingVerification = false
    /// Shown under the row that sent it, so the answer stays where the tap was.
    var verificationMessage: String?

    var isEditingName = false
    var draftName = ""
    var isUpdatingProfile = false
    var profileErrorMessage: String?

    var isConfirmingEmail = false
    var emailConfirmationMessage: String?
    var emailConfirmationSucceeded = false

    var isConfirmingDelete = false
    var deletePassword = ""
    var isDeletePasswordRevealed = false
    var isDeleting = false
    /// Lives next to the password field inside the sheet, not on the screen behind it.
    var deleteErrorMessage: String?

    init(
        authService: AuthService? = nil,
        accountExportService: (any AccountExportServicing)? = nil
    ) {
        self.authService = authService
        self.accountExportService = accountExportService
            ?? authService.map { AccountExportService(client: $0.apiClient) }
    }

    func loadAccountExportStatus(language: AppLanguage = .englishUS) async {
        guard let accountExportService else { return }
        let expectedGeneration = authService?.sessionGeneration
        prepareAccountExportSession(expectedGeneration)
        guard authService?.currentUser != nil else { return }
        guard !isLoadingAccountExport, !isRequestingAccountExport else { return }
        accountExportOperationGeneration &+= 1
        let operation = accountExportOperationGeneration
        isLoadingAccountExport = true
        accountExportErrorMessage = nil
        defer {
            if isCurrentAccountExportOperation(operation, session: expectedGeneration) {
                isLoadingAccountExport = false
            }
        }
        do {
            let request = try await accountExportService.getStatus()
            guard isCurrentAccountExportOperation(operation, session: expectedGeneration) else { return }
            publishAccountExportStatus(request, copy: BookclubCopy(language: language))
        } catch {
            guard isCurrentAccountExportOperation(operation, session: expectedGeneration) else { return }
            needsAccountExportStatusRefresh = true
            accountExportErrorMessage = pendingAccountExportAttempt == nil
                ? BookclubCopy(language: language).accountExportStatusUnavailable
                : BookclubCopy(language: language).accountExportRequestFailed
        }
    }

    func requestAccountExport(format: String, language: AppLanguage = .englishUS) {
        guard let accountExportService else { return }
        let expectedGeneration = authService?.sessionGeneration
        prepareAccountExportSession(expectedGeneration)
        guard authService?.currentUser?.emailVerified == true,
              !isRequestingAccountExport,
              pendingAccountExportAttempt == nil,
              !needsAccountExportStatusRefresh,
              accountExportRequest.map({ ["sent", "failed", "delivery_unknown"].contains($0.status) }) ?? true,
              accountExportRequest?.nextAllowedDate.map({ $0 > Date() }) != true else { return }
        let copy = BookclubCopy(language: language)
        let attempt = PendingAccountExportAttempt(
            mutationID: UUID().uuidString,
            format: format,
            previousRequestID: accountExportRequest?.id
        )
        pendingAccountExportAttempt = attempt
        accountExportOperationGeneration &+= 1
        let operation = accountExportOperationGeneration
        isLoadingAccountExport = false
        isRequestingAccountExport = true
        accountExportErrorMessage = nil
        needsAccountExportStatusRefresh = false
        Task {
            defer {
                if isCurrentAccountExportOperation(operation, session: expectedGeneration) {
                    isRequestingAccountExport = false
                }
            }
            do {
                let request = try await accountExportService.request(
                    format: attempt.format,
                    mutationID: attempt.mutationID
                )
                guard isCurrentAccountExportOperation(operation, session: expectedGeneration) else { return }
                if let request {
                    publishAccountExportStatus(request, copy: copy)
                } else {
                    await reconcileAccountExportAttempt(
                        attempt,
                        service: accountExportService,
                        copy: copy,
                        operation: operation,
                        session: expectedGeneration
                    )
                }
            } catch {
                guard isCurrentAccountExportOperation(operation, session: expectedGeneration) else { return }
                await reconcileAccountExportAttempt(
                    attempt,
                    service: accountExportService,
                    copy: copy,
                    operation: operation,
                    session: expectedGeneration
                )
            }
        }
    }

    private func reconcileAccountExportAttempt(
        _ attempt: PendingAccountExportAttempt,
        service: any AccountExportServicing,
        copy: BookclubCopy,
        operation: UInt64,
        session: UUID?
    ) async {
        do {
            let request = try await service.getStatus()
            guard isCurrentAccountExportOperation(operation, session: session) else { return }
            publishAccountExportStatus(request, copy: copy)
            accountExportErrorMessage = request?.id == attempt.previousRequestID
                ? copy.accountExportRequestFailed
                : nil
        } catch {
            guard isCurrentAccountExportOperation(operation, session: session) else { return }
            needsAccountExportStatusRefresh = true
            accountExportErrorMessage = copy.accountExportRequestFailed
        }
    }

    private func publishAccountExportStatus(_ request: AccountExportRequest?, copy: BookclubCopy) {
        let attempt = pendingAccountExportAttempt
        pendingAccountExportAttempt = nil
        accountExportRequest = request
        needsAccountExportStatusRefresh = request.map {
            $0.status == "processing" || !["sent", "failed", "delivery_unknown"].contains($0.status)
        } ?? false
        if let attempt, request?.id == attempt.previousRequestID {
            accountExportErrorMessage = copy.accountExportRequestFailed
        } else {
            accountExportErrorMessage = nil
        }
    }

    private func prepareAccountExportSession(_ generation: UUID?) {
        guard accountExportSessionGeneration != generation else { return }
        accountExportSessionGeneration = generation
        accountExportOperationGeneration &+= 1
        pendingAccountExportAttempt = nil
        accountExportRequest = nil
        isLoadingAccountExport = false
        isRequestingAccountExport = false
        accountExportErrorMessage = nil
        needsAccountExportStatusRefresh = true
    }

    private func isCurrentAccountExportOperation(_ operation: UInt64, session: UUID?) -> Bool {
        authService?.sessionGeneration == session && accountExportOperationGeneration == operation
    }

    func signOut(
        language: AppLanguage = .englishUS,
        beforeSignOut: ((String, UUID) async -> Bool)? = nil
    ) async {
        let copy = BookclubCopy(language: language)
        guard let authService else {
            errorMessage = copy.authRequestFailed
            return
        }

        guard !isSigningOut, let accountID = authService.currentUser?.id else { return }
        let expectedGeneration = authService.sessionGeneration
        isSigningOut = true
        errorMessage = nil
        defer { isSigningOut = false }

        do {
            if let beforeSignOut,
               !(await beforeSignOut(accountID, expectedGeneration)) {
                return
            }
            guard authService.currentUser?.id == accountID,
                  authService.sessionGeneration == expectedGeneration else {
                return
            }
            try await authService.signOut(expectedGeneration: expectedGeneration)
        } catch {
            errorMessage = message(for: error, fallback: copy)
        }
    }

    /// The address on the session is the only one the server will mail, so this takes
    /// no argument.
    func sendVerificationEmail(language: AppLanguage = .englishUS) {
        let copy = BookclubCopy(language: language)

        guard let authService else {
            verificationMessage = copy.authRequestFailed
            return
        }

        isSendingVerification = true
        verificationMessage = nil

        Task {
            defer { isSendingVerification = false }
            do {
                try await authService.requestEmailVerification()
                verificationMessage = copy.verifyEmailSent
            } catch {
                verificationMessage = message(for: error, fallback: copy)
            }
        }
    }

    /// There is no authenticated change-password endpoint: the server only knows how to
    /// mail a reset link. So the "change password" row asks for the link instead of
    /// pretending to take a new password here.
    func startPasswordChange() {
        resetLinkMessage = nil
        resetLinkFailed = false
        errorMessage = nil
        isChangingPassword = true
    }

    func cancelPasswordChange() {
        isChangingPassword = false
        resetLinkMessage = nil
        resetLinkFailed = false
    }

    func sendPasswordResetLink(email: String, language: AppLanguage = .englishUS) async {
        let copy = BookclubCopy(language: language)

        guard let authService, !email.isEmpty else {
            resetLinkMessage = copy.authRequestFailed
            resetLinkFailed = true
            return
        }

        isSendingResetLink = true
        resetLinkMessage = nil
        resetLinkFailed = false
        defer { isSendingResetLink = false }

        do {
            try await authService.requestPasswordReset(email: email)
            resetLinkMessage = copy.changePasswordSent
        } catch {
            resetLinkMessage = message(for: error, fallback: copy)
            resetLinkFailed = true
        }
    }

    func startNameEdit(currentName: String) {
        draftName = currentName
        profileErrorMessage = nil
        isEditingName = true
    }

    func cancelNameEdit() {
        isEditingName = false
        draftName = ""
        profileErrorMessage = nil
    }

    func saveName(language: AppLanguage = .englishUS) async -> Bool {
        let copy = BookclubCopy(language: language)
        let name = draftName.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !name.isEmpty else {
            profileErrorMessage = copy.enterName
            return false
        }

        guard let authService else {
            profileErrorMessage = copy.authRequestFailed
            return false
        }

        isUpdatingProfile = true
        profileErrorMessage = nil
        defer { isUpdatingProfile = false }

        do {
            _ = try await authService.updateAccount(name: name)
            isEditingName = false
            draftName = ""
            return true
        } catch {
            profileErrorMessage = profileMessage(for: error, fallback: copy)
            return false
        }
    }

    /// Sends the API's string image reference. The view keeps the local thumbnail only
    /// after this succeeds, so a failed patch never makes the device disagree with the
    /// account returned by the server.
    func saveImage(reference: String?, language: AppLanguage = .englishUS) async -> Bool {
        let copy = BookclubCopy(language: language)
        guard let authService else {
            profileErrorMessage = copy.authRequestFailed
            return false
        }

        isUpdatingProfile = true
        profileErrorMessage = nil
        defer { isUpdatingProfile = false }

        do {
            _ = try await authService.updateAccount(image: .some(reference))
            return true
        } catch {
            profileErrorMessage = profileMessage(for: error, fallback: copy)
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

    func startDelete() {
        deletePassword = ""
        isDeletePasswordRevealed = false
        deleteErrorMessage = nil
        errorMessage = nil
        isConfirmingDelete = true
    }

    func cancelDelete() {
        isConfirmingDelete = false
        deletePassword = ""
        isDeletePasswordRevealed = false
        deleteErrorMessage = nil
    }

    func deleteAccount(language: AppLanguage = .englishUS) async {
        let copy = BookclubCopy(language: language)

        guard !deletePassword.isEmpty else {
            deleteErrorMessage = copy.enterPassword
            return
        }

        guard let authService else {
            deleteErrorMessage = copy.authRequestFailed
            return
        }

        isDeleting = true
        deleteErrorMessage = nil
        defer { isDeleting = false }

        do {
            try await authService.deleteAccount(password: deletePassword)
            deletePassword = ""
            isConfirmingDelete = false
        } catch {
            deleteErrorMessage = deleteMessage(for: error, fallback: copy)
        }
    }

    func deletePasswordDidChange() {
        deleteErrorMessage = nil
    }

    private func deleteMessage(for error: Error, fallback copy: BookclubCopy) -> String {
        switch (error as? APIClientError)?.errorCode?.rawValue {
        case "INVALID_PASSWORD", "INVALID_EMAIL_OR_PASSWORD":
            return copy.deleteWrongPassword
        case "OWNERSHIP_TRANSFER_REQUIRED", "CLUB_OWNERSHIP_TRANSFER_REQUIRED":
            return copy.deleteOwnsClub
        default:
            return message(for: error, fallback: copy)
        }
    }

    private func message(for error: Error, fallback copy: BookclubCopy) -> String {
        if error is AuthTokenStoreError {
            return copy.authStorageUnavailable
        }

        return localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.authRequestFailed)
    }

    private func verificationMessage(for error: Error, fallback copy: BookclubCopy) -> String {
        switch (error as? APIClientError)?.errorCode?.rawValue {
        case "INVALID_TOKEN", "TOKEN_EXPIRED":
            return copy.verificationLinkExpired
        default:
            return message(for: error, fallback: copy)
        }
    }

    private func profileMessage(for error: Error, fallback copy: BookclubCopy) -> String {
        if error is AuthTokenStoreError {
            return copy.authStorageUnavailable
        }
        return localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.profileUpdateFailed)
    }
}
