import Foundation
import OSLog
import Security

protocol PendingMutationJournal: AnyObject {
    func mutationID(for intent: PendingMutationIntentDescriptor, accountID: String) -> String?
    func latest(
        for intent: PendingMutationIntentDescriptor,
        accountID: String
    ) -> PendingMutationRecovery?
    func save(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        createdAt: Date
    )
    func mark(
        mutationID: String,
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        phase: PendingMutationPhase
    )
    func isExpired(intent: PendingMutationIntentDescriptor, accountID: String) -> Bool
    func reconcileExpired(
        intent: PendingMutationIntentDescriptor,
        accountID: String,
        newMutationID: String,
        createdAt: Date
    )
    func retireExpired(
        intent: PendingMutationIntentDescriptor,
        accountID: String
    )
    func expiredIntents(accountID: String) -> [PendingMutationRecovery]
    func recoverableIntents(accountID: String) -> [PendingMutationRecovery]
    func allIntents(accountID: String) -> [PendingMutationRecovery]
    func clear(accountID: String)
}
