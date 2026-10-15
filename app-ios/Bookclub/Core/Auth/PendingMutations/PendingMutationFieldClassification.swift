import Foundation
import OSLog
import Security

enum PendingMutationFieldClassification: String, Codable, Sendable {
    case safe
    case sensitive
}
