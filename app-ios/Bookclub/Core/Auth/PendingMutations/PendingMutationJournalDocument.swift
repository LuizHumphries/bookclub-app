import Foundation
import OSLog
import Security

struct PendingMutationJournalDocument: Codable {
    let version: Int
    let entries: [PendingMutationJournalEntry]
}
