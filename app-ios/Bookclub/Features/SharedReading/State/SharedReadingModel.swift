import Foundation
import Observation

/// State, derived values and actions of the Shared Reading route. The view owns it as
/// `@State` and hands it to the containers that need to read or flip a piece of it; the
/// leaf components stay stateless.
@MainActor
@Observable
final class SharedReadingModel {
    let clubID: String
    @ObservationIgnored let store: LibraryStore
    @ObservationIgnored let service: ClubService

    var rounds: [APISharedReadingRound] = []
    var isLoading = true
    var hasLoaded = false
    var hasObservedRoundResponse = false
    var loadGeneration: UInt64 = 0
    var isSubmitting = false
    var errorMessage: String?
    var showingSetup = false
    var editingRound: APISharedReadingRound?
    var participantSelectionRound: APISharedReadingRound?
    var immediateRoundToSelectID: String?
    var pendingSelectionMutationIDs: [String: String] = [:]
    var lastClubDataRefreshRevision: UInt64 = 0
    var locallyFinalizedBookDates: [String: String] = [:]
    var sharedReadingCompletion: SharedReadingCompletion?
    var celebratedRoundIDs: Set<String> = []

    // Inputs and environment values the view refreshes on every pass; they are not
    // observed state.
    @ObservationIgnored private(set) var club: APIClub?
    @ObservationIgnored private(set) var books: [APIClubBook] = []
    @ObservationIgnored private(set) var copy = BookclubCopy(language: .englishUS)
    @ObservationIgnored private(set) var locale = Locale.current

    init(clubID: String, store: LibraryStore, service: ClubService) {
        self.clubID = clubID
        self.store = store
        self.service = service
    }

    func bind(club: APIClub?, books: [APIClubBook], copy: BookclubCopy, locale: Locale) {
        self.club = club
        self.books = books
        self.copy = copy
        self.locale = locale
    }

    var canManage: Bool {
        guard club?.state == .open,
              let membership = club?.viewerMembership,
              membership.state == "active" else {
            return false
        }
        return ClubAccess.canManage(role: membership.role)
    }

    var canSelectPendingParticipant: Bool {
        club?.state == .open && club?.viewerMembership?.state == "active"
    }

    var currentRound: APISharedReadingRound? {
        rounds.first { $0.state == .active }
            ?? rounds.first { $0.state == .scheduled }
            ?? rounds.first {
                if case .unknown = $0.state { return true }
                return false
            }
    }

    var linkedLibraryBookForCurrentRound: LibraryBook? {
        guard let round = currentRound,
              let book = displayedBooks.first(where: { $0.id == round.clubBookId }) else {
            return nil
        }

        let viewerReading = round.readings.first {
            $0.clubMembershipId == club?.viewerMembership?.id && $0.outcome == nil
        }
        guard viewerReading?.lifecycle != "pending",
              viewerReading?.lifecycle != "suspended" else {
            return nil
        }

        return store.books.first {
            ($0.book.source == book.book.source && $0.book.id == book.book.id) ||
                ($0.book.source == book.book.source &&
                    $0.book.externalId != nil &&
                    $0.book.externalId == book.book.externalId)
        }
    }

    var eligibleBooks: [APIClubBook] {
        let retainedBookIDs = Set(rounds.map(\.clubBookId))
        return displayedBooks.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    var displayedBooks: [APIClubBook] {
        books.map { book in
            guard let finalizedAt = locallyFinalizedBookDates[book.id] else { return book }
            return book.asPastRead(at: finalizedAt)
        }
    }

    var finalizedRounds: [APISharedReadingRound] {
        rounds.filter { $0.state == .finalized }
    }
}
