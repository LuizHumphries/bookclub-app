import Foundation
import Observation
import SwiftUI

/// Serializes day-log submissions per book across sheets, so a dismissed sheet's in-flight save
/// cannot race a second sheet for the same book.
@MainActor
final class StreakDayLogInFlight {
    private var ids: Set<String> = []

    struct Busy: Error {}

    func run<T>(_ id: String, _ work: () async throws -> T) async throws -> T {
        guard ids.insert(id).inserted else { throw Busy() }
        defer { ids.remove(id) }
        return try await work()
    }
}
