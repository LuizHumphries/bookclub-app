import Foundation
import OSLog
import Security

enum PendingMutationPhase: String, Codable, Sendable {
    case pending
    case retryable
    case completed
    case abandoned
    case expired
}
