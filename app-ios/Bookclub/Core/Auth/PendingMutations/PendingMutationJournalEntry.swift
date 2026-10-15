import Foundation
import OSLog
import Security

struct PendingMutationJournalEntry: Codable, Equatable {
    let accountID: String
    let operation: String
    let target: String
    let payload: String?
    let mutationID: String
    let createdAtEpochMillis: Int64
    let phase: PendingMutationPhase
}

extension PendingMutationJournalEntry {
    func with(phase: PendingMutationPhase) -> Self {
        Self(
            accountID: accountID,
            operation: operation,
            target: target,
            payload: payload,
            mutationID: mutationID,
            createdAtEpochMillis: createdAtEpochMillis,
            phase: phase
        )
    }
}
