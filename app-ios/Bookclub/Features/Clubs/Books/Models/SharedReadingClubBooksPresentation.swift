import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

enum SharedReadingClubBooksPresentation: Equatable, Sendable {
    case loading
    case selected(roundID: String, clubBookID: String)
    case voting(pollID: String)
    case managerSelection
    case memberWaiting
    case unavailable

    static func currentRound(in rounds: [APISharedReadingRound]) -> APISharedReadingRound? {
        rounds.first { $0.state == .active }
            ?? rounds.first { $0.state == .scheduled }
            ?? rounds.first {
                if case .unknown = $0.state { return true }
                return false
            }
    }

    static func openPoll(in polls: [APISharedReadingPoll]) -> APISharedReadingPoll? {
        polls.first { $0.state == .open }
    }

    static func resolve(
        rounds: [APISharedReadingRound],
        polls: [APISharedReadingPoll],
        canManage: Bool,
        hasLoaded: Bool,
        isLoading: Bool,
        hasError: Bool
    ) -> Self {
        if let round = currentRound(in: rounds) {
            return .selected(roundID: round.id, clubBookID: round.clubBookId)
        }
        if let poll = openPoll(in: polls) {
            return .voting(pollID: poll.id)
        }
        if !hasLoaded, isLoading {
            return .loading
        }
        if !hasLoaded || hasError {
            return .unavailable
        }
        return canManage ? .managerSelection : .memberWaiting
    }
}
