import Foundation
import OSLog
import Security

/// A protected data seam used by the pending-mutation journal. The production implementation
/// stores one encrypted-by-the-platform Keychain item; tests can use a restartable memory stub.
protocol PendingMutationJournalDataStore: AnyObject {
    func read() throws -> Data?
    func write(_ data: Data) throws
    func delete() throws
}
