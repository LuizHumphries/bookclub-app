import Foundation
import OSLog
import Security

/// Shared by the Library and Search projections so persistence follows the authenticated
/// account rather than the moment either projection was initialized.
final class PendingMutationAccountScope {
    private(set) var accountID: String?
    private let journal: (any PendingMutationJournal)?

    init(
        accountID: String? = nil,
        journal: (any PendingMutationJournal)? = nil
    ) {
        self.accountID = Self.normalized(accountID)
        self.journal = journal
    }

    /// Rebinding is an account boundary. Old pending IDs are deliberately discarded so a
    /// sign-out or account switch cannot carry a retry into another authenticated account.
    func bind(_ accountID: String?) {
        let next = Self.normalized(accountID)
        guard next != self.accountID else { return }
        if let previous = self.accountID {
            journal?.clear(accountID: previous)
        }
        self.accountID = next
    }

    private static func normalized(_ accountID: String?) -> String? {
        let value = accountID?.trimmingCharacters(in: .whitespacesAndNewlines)
        return value?.isEmpty == true ? nil : value
    }
}
