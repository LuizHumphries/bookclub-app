import Foundation
import OSLog
import Security

struct PendingMutationRecovery: Equatable, Sendable {
    let accountID: String
    let operation: String
    let target: String
    let payload: String?
    let mutationID: String
    let createdAt: Date
    let phase: PendingMutationPhase
}
