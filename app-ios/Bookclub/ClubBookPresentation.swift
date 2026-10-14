import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


/// The viewer-facing state of one ClubBook. ClubReading outcomes and personal
/// ReadingRecord statuses are deliberately separate domains: a withdrawn Club
/// reading must never be presented as a completed personal pass, and a resolved
/// Club reading cannot offer a second Club use for the same Membership/ClubBook.
struct ClubBookParticipationPresentation: Equatable {
    enum Status: Equatable {
        case archived
        case pastRead
        case unavailable
        case pending
        case notStarted
        case reading
        case paused
        case read
        case abandoned
        case withdrawn
        case unknownOutcome
    }

    enum Action: Equatable {
        case start
        case resume
    }

    let status: Status
    let action: Action?

    static func resolve(
        bookState: ClubBookState,
        activeReading: APIClubReading?,
        latestReading: APIClubReading?,
        personalStatus: ReadingStatus?
    ) -> ClubBookParticipationPresentation {
        switch bookState {
        case .archived:
            return ClubBookParticipationPresentation(status: .archived, action: nil)
        case .pastRead:
            return ClubBookParticipationPresentation(status: .pastRead, action: nil)
        case .unknown:
            return ClubBookParticipationPresentation(status: .unavailable, action: nil)
        case .available:
            break
        }

        if activeReading != nil {
            return ClubBookParticipationPresentation(
                status: personalStatus == .paused ? .paused : .reading,
                action: nil
            )
        }

        guard let latestReading else {
            return ClubBookParticipationPresentation(status: .notStarted, action: .start)
        }

        let status: Status
        switch latestReading.typedOutcome {
        case .read:
            status = .read
        case .abandoned:
            status = .abandoned
        case .withdrawn:
            status = .withdrawn
        case .notRead:
            status = .abandoned
        case .unknown:
            status = .unknownOutcome
        case nil:
            if latestReading.lifecycle == "suspended" {
                return ClubBookParticipationPresentation(status: .paused, action: .resume)
            }
            if latestReading.lifecycle == "pending" {
                return ClubBookParticipationPresentation(status: .pending, action: nil)
            }
            // An existing open ClubReading is still one Club use even if a stale
            // caller failed to pass it as `activeReading`. Keep the row readable
            // and, most importantly, fail closed for a duplicate start.
            status = personalStatus == .paused ? .paused : .reading
        }
        return ClubBookParticipationPresentation(status: status, action: nil)
    }
}

/// One current Club reading per Membership. Older open ClubReading rows remain
/// valid history when their underlying personal records are paused, but they do
/// not represent the book that member is actively advancing now.
func latestOpenClubReadingsByMembership(
    _ readings: [APIClubReading]
) -> [String: APIClubReading] {
    var latest: [String: APIClubReading] = [:]
    for reading in readings where reading.typedOutcome == nil && reading.isLifecycleActive {
        let held = latest[reading.clubMembershipId]
        let candidateKey = (reading.startedAt ?? "", reading.id)
        let heldKey = (held?.startedAt ?? "", held?.id ?? "")
        if held == nil || candidateKey > heldKey {
            latest[reading.clubMembershipId] = reading
        }
    }
    return latest
}

enum ClubBookCollectionPresentation: Equatable, Sendable {
    case empty
    case single
    case deck

    static func resolve(bookCount: Int) -> Self {
        switch bookCount {
        case ..<1: return .empty
        case 1: return .single
        default: return .deck
        }
    }
}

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
