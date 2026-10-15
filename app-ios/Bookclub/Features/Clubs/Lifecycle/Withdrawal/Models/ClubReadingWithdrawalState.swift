import Foundation
import Observation
import SwiftUI

enum ClubReadingWithdrawalPhase: Equatable, Sendable {
    case idle
    case confirming
    case withdrawing
    case refreshing
    case retryableFailure
    case deterministicFailure
    case succeeded
}

enum ClubReadingWithdrawalFailure: Equatable, Sendable {
    case connectivity
    case refresh
    case notActive
    case notFound
    case clubClosed
    case membershipNotActive
    case forbidden
    case idempotencyKeyReused
    case unknown(String)
}

enum ClubReadingWithdrawalRetryTarget: Equatable, Sendable {
    case none
    case mutation
    case refresh
}

enum ClubReadingWithdrawalEvent: Equatable, Sendable {
    case succeeded
    case converged
    case refreshFailed
    case failed
}

enum ClubReadingWithdrawalError: Error, Equatable, Sendable {
    case responseIdentityMismatch
    case responseStillActive
}

struct ClubReadingWithdrawalAction: View {
    let bookTitle: String
    let copy: BookclubCopy
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(copy.clubRemoveReadingAction)
        }
        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
        .accessibilityLabel(copy.clubRemoveReadingAccessibility(bookTitle))
        .accessibilityHint(copy.clubRemoveReadingHint)
    }
}
