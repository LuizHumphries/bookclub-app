import Foundation
import OSLog
import Security

struct PendingMutationExpiredError: LocalizedError, Equatable {
    let operation: String
    let target: String

    var errorDescription: String? {
        "Pending mutation \(operation) for \(target) needs explicit reconciliation before retry."
    }
}
