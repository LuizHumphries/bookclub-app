import Foundation
import Observation

/// Sign-out is reversible, so it happens on the first tap. Deletion is not, so it
/// costs a second step and the current password — which the API demands anyway.
@MainActor
@Observable
final class AccountTabViewModel {
    @ObservationIgnored private let authService: AuthService?

    var isSigningOut = false
    var errorMessage: String?

    var isConfirmingDelete = false
    var deletePassword = ""
    var isDeletePasswordRevealed = false
    var isDeleting = false
    /// Lives next to the password field inside the sheet, not on the screen behind it.
    var deleteErrorMessage: String?

    init(authService: AuthService? = nil) {
        self.authService = authService
    }

    func signOut(language: AppLanguage = .englishUS) async {
        let copy = BookclubCopy(language: language)
        guard let authService else {
            errorMessage = copy.authRequestFailed
            return
        }

        isSigningOut = true
        errorMessage = nil
        defer { isSigningOut = false }

        do {
            try await authService.signOut()
        } catch {
            errorMessage = message(for: error, fallback: copy)
        }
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
        if let apiError = error as? APIClientError,
           let serverMessage = apiError.serverMessage,
           !serverMessage.isEmpty {
            return serverMessage
        }

        if error is AuthTokenStoreError {
            return copy.authStorageUnavailable
        }

        return copy.authRequestFailed
    }
}
