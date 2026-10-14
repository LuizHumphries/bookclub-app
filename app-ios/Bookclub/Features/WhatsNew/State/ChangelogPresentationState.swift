import Foundation

/// Session-local state for the release note modal. Presentation is intentionally read-only:
/// the durable marker is written only after the reader taps the final completion action.
/// The pending state is scoped to an account because the same model can survive an account
/// switch while the authenticated shell is being rebuilt.
struct ChangelogPresentationState: Equatable, Sendable {
    private(set) var isPresented = false
    private(set) var accountID: String?

    mutating func observe(
        accountID: String,
        lastPresentedSequence: Int,
        currentSequence: Int = ChangelogPresentation.currentSequence,
        isSuppressed: Bool
    ) {
        if self.accountID != accountID {
            self.accountID = accountID
            isPresented = false
        }
        isPresented = !isSuppressed && lastPresentedSequence < currentSequence
    }

    mutating func acknowledged() {
        isPresented = false
    }

    /// A failed final acknowledgement leaves the modal eligible for a retry.
    mutating func retry() { isPresented = true }
}
