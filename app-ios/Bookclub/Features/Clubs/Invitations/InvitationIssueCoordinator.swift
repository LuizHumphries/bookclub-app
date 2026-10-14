import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// Reserves invitation issuance synchronously on the main actor. The view must not rely
/// on a SwiftUI `@State` write that lands after a second tap has already scheduled another
/// Task: one reservation owns one mutation ID and one request for the whole intent.
@MainActor
@Observable
final class InvitationIssueCoordinator {
    private(set) var isCreating = false
    private(set) var clientMutationID: String?

    var canDismiss: Bool { !isCreating }

    @discardableResult
    func reserve() -> String? {
        guard !isCreating else { return nil }
        let mutationID = clientMutationID ?? UUID().uuidString
        clientMutationID = mutationID
        isCreating = true
        return mutationID
    }

    /// Runs the operation reserved by the synchronous tap. A response-less transport
    /// failure releases the spinner but keeps the ID for an explicit replay. A
    /// CancellationError releases the busy state after the awaited operation has
    /// actually returned. The same mutation ID remains attached to the intent so a
    /// response-less or canceled attempt can be explicitly replayed without inventing
    /// a second server mutation.
    func execute<Value>(
        _ operation: @escaping (String) async throws -> Value
    ) async throws -> Value {
        guard isCreating, let mutationID = clientMutationID else {
            throw CancellationError()
        }

        do {
            let value = try await operation(mutationID)
            isCreating = false
            clientMutationID = nil
            return value
        } catch is CancellationError {
            isCreating = false
            throw CancellationError()
        } catch let error as APIClientError {
            isCreating = false
            if case APIClientError.transport = error {
                // The server may have committed the issue without a response. Keep the
                // same ID so the next explicit tap can safely replay it.
            } else {
                clientMutationID = nil
            }
            throw error
        } catch {
            isCreating = false
            clientMutationID = nil
            throw error
        }
    }
}
