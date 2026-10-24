import Foundation
import Observation

/// State behind the blocking "Confirm your birth date" sheet shown while the API reports
/// `ageStatus: required`. The server owns every age decision; this only submits the
/// month and year and renders what comes back.
@MainActor
@Observable
final class AgeConfirmationModel {
    @ObservationIgnored private let authService: AuthService

    var birthMonth: Int?
    var birthYear: Int?
    var isSubmitting = false
    var errorCode: String?
    var isUnderMinimum = false

    @ObservationIgnored private let onConfirmed: @MainActor () async -> Void

    init(authService: AuthService, onConfirmed: @escaping @MainActor () async -> Void = {}) {
        self.authService = authService
        self.onConfirmed = onConfirmed
    }

    var canSubmit: Bool { birthMonth != nil && birthYear != nil && !isSubmitting && !isUnderMinimum }

    func submit() async {
        guard canSubmit, let birthMonth, let birthYear else { return }
        isSubmitting = true
        errorCode = nil
        defer { isSubmitting = false }
        do {
            try await authService.setBirthMonth(year: birthYear, month: birthMonth)
            await onConfirmed()
        } catch {
            let code = (error as? APIClientError)?.errorCode?.rawValue
            switch code {
            case "AGE_UNDER_MINIMUM":
                self.birthMonth = nil
                self.birthYear = nil
                isUnderMinimum = true
            case "AGE_ALREADY_SET":
                // Someone else (another device) set it first: adopt the server's answer.
                try? await authService.refreshCurrentUser()
                await onConfirmed()
            default:
                errorCode = code ?? "UNKNOWN"
            }
        }
    }
}
