import Foundation
import Observation
import SwiftUI
import UIKit

extension ClubService {
    /// Every mutation runs through here.
    ///
    /// Nothing debounced these: "Promote to admin" had no in-flight guard at all, so two
    /// taps were two POSTs, and a reader taps again when a button has not visibly moved
    /// yet. A key already in flight — or one that landed a moment ago — is dropped
    /// instead of sent.
    ///
    /// Dropped throws `CancellationError`, which every club call site already swallows in
    /// silence. That is deliberate: a repeat the app chose not to send is not a failure
    /// and must not raise a notice, and it must not fire a success toast either.
    func command<Value>(
        _ key: String,
        _ work: () async throws -> Value
    ) async throws -> Value {
        guard !inFlight.contains(key) else { throw CancellationError() }
        if let landed = settled[key], Date().timeIntervalSince(landed) < Self.commandCooldown {
            throw CancellationError()
        }

        inFlight.insert(key)
        defer {
            inFlight.remove(key)
            let now = Date()
            // A cooldown, not a history: anything past it is dropped on the way through.
            settled = settled.filter { now.timeIntervalSince($0.value) < Self.commandCooldown }
        }

        let value = try await work()
        settled[key] = Date()
        onAcceptedMutation()
        return value
    }

    func acceptCommand<Value>(_ work: () async throws -> Value) async throws -> Value {
        guard activeAccepts == 0 else { throw CancellationError() }
        activeAccepts = 1
        maxConcurrentAccepts = max(maxConcurrentAccepts, activeAccepts)
        defer { activeAccepts = 0 }
        return try await work()
    }
}
