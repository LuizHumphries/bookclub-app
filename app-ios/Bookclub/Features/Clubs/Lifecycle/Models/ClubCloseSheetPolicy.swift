import Foundation
import Observation
import SwiftUI

/// Distinguishes a presentation dismissal caused by an accepted mutation from a
/// user's dismissal of a pending confirmation. The detail view consumes this once
/// when SwiftUI publishes the Sheet's `isPresented == false` transition.
enum ClubCloseSheetDismissal: Equatable, Sendable {
    case acceptedMutation
    case manual
}

struct ClubCloseSheetPresentationPolicy: Equatable, Sendable {
    private var acceptedMutationDismissalPending = false

    mutating func markAcceptedMutationDismissal() {
        acceptedMutationDismissalPending = true
    }

    mutating func consumeDismissal() -> ClubCloseSheetDismissal {
        defer { acceptedMutationDismissalPending = false }
        return acceptedMutationDismissalPending ? .acceptedMutation : .manual
    }
}
