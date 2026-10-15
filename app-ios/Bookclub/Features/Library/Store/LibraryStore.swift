import Foundation
import Observation

// MARK: - Store

/// The single seam between the product screens and the API.
///
/// Books are loaded from two endpoints and joined by `userBookId`. Mutations go through
/// here too, and each one writes the server's answer back into `books` — so a page bump
/// on the book screen moves the Home card and the shelf without either of them
/// refetching.
///
/// Clubs and books share one session-owned store so a club created from its screen is
/// immediately visible on Home and in the Clubs tab.
@MainActor
@Observable
final class LibraryStore {
    enum ClubDetailRefreshResult: Sendable {
        case success(String, ClubSnapshot)
        case failed(String)
        /// The detail request was replaced by a newer mutation's forced refresh. This is
        /// local request supersession, not cancellation of the reconciliation task itself.
        case superseded(String)
        case cancelled(String)
    }

    enum ClubListRefreshResult: Sendable {
        case success(ClubSummaryFetch)
        case failed
        case cancelled
    }

    struct AcceptedClubOverlay {
        let summary: ClubSummary
        /// A clubs response that started before the acceptance cannot retire this
        /// overlay, even when that stale response happens to contain the club.
        let minimumReconcileGeneration: UInt64
    }

    struct AuthoritativeClubOverlay {
        let club: APIClub
        let summary: ClubSummary
        /// A response already in flight when the returned Club was installed is stale,
        /// even when it happens to carry the same Club id.
        let minimumReconcileGeneration: UInt64
    }

    struct PendingCompletionCorrection {
        let bookID: String
        let oldRecordID: String
        let deletionMutationID: String
        let replacementMutationID: String
        var deletionCompleted: Bool
    }

    var books: [LibraryBook] = []
    var clubs: [ClubSummary] = []
    var clubJoinFeedback: ClubJoinFeedback?
    var isLoading = false
    /// Set when a load fails, so the shelf can say so instead of looking empty.
    var loadFailed = false
    /// Set when an idempotency record is too old to replay. The shell presents a
    /// refresh action; a fresh user tap is required after the authoritative reload.
    var mutationReconciliationRequired = false
    /// Monotonic signal for Club detail surfaces. It advances after an accepted personal
    /// mutation has been applied locally and its targeted Club reconciliation has settled,
    /// including when a follow-up GET fails.
    var clubDataRevision: UInt64 = 0
    /// Clubs whose cached detail projections were considered by the last personal mutation.
    /// Views use this alongside `clubDataRevision` so an unrelated Club does not fan out a
    /// second detail or Shared Reading request.
    var clubDataRefreshClubIDs: Set<String> = []
    /// Cached detail refreshes that failed after a personal mutation. The mutation itself
    /// remains successful; callers can expose a later retry affordance if appropriate.
    var clubDataRefreshFailures: Set<String> = []

    /// Each affected Club keeps its own refresh revision. A single global revision is
    /// still useful as the observation trigger, but its accompanying Club-ID set can be
    /// coalesced away when two personal mutations settle before SwiftUI evaluates a
    /// view. The per-Club value lets that view tell whether its own projection changed.
    var nextClubDataRefreshGeneration: UInt64 = 0
    var clubDataRefreshGenerations: [String: UInt64] = [:]
    var clubDataRefreshRevisions: [String: UInt64] = [:]
    var clubDataRefreshFailureStates: [String: Bool] = [:]

    let service: UserBookService?
    let clubService: ClubService?
    var hasLoaded = false
    /// A personal mutation can be accepted while the first shelf load is still in flight
    /// (for example, a book added from Search). The old load is generation-fenced; keep a
    /// one-shot request pending so the initial personal projection still reaches a terminal
    /// state instead of leaving `isInitialLoad` true forever.
    var initialLoadRecoveryPending = false
    /// Held so two screens asking at once share one load instead of each starting their own.
    var loadTask: Task<Void, Never>?
    /// Every full or club-only reload receives a monotonically increasing generation
    /// before its first suspension. The same generation fences the list, load phase,
    /// failure flag, loading flag, and detail snapshots. A response from an older
    /// request is never allowed to publish any part of its result.
    var reloadGeneration: UInt64 = 0
    /// IDs removed by leave/delete. The value is the generation at which the removal
    /// happened; only a later, applicable list response that omits the ID may retire
    /// the tombstone. An explicit rejoin is the other permitted retirement path.
    var clubRemovalTombstones: [String: UInt64] = [:]
    /// An accepted Club response is stronger than an eventually consistent list. Keep it
    /// until a later list response contains that same ID, then let the list projection win.
    var acceptedClubOverlays: [String: AcceptedClubOverlay] = [:]
    /// Dictionary iteration is not an ordering contract. This keeps accepted overlays in
    /// the same newest-first order in which they were published.
    var acceptedClubOverlayOrder: [String] = []
    /// Lifecycle/settings responses remain authoritative until a later Club snapshot
    /// agrees with their state, actions, and closure metadata.
    var authoritativeClubOverlays: [String: AuthoritativeClubOverlay] = [:]
    var authoritativeClubOverlayOrder: [String] = []
    /// Command-owned identifiers survive an ambiguous response for the lifetime of the
    /// store. A changed payload gets a different key; an explicit retry of the same
    /// payload reuses the original identifier.
    var pendingMutationIDs: [String: String] = [:]
    var pendingCompletionCorrections: [String: PendingCompletionCorrection] = [:]
    let pendingMutationJournal: (any PendingMutationJournal)?
    let pendingMutationAccountScope: PendingMutationAccountScope?
    let initialAccountID: String?

    /// True until the first load lands. `isLoading` alone cannot drive a skeleton: `.task`
    /// runs *after* the first render, so a screen keyed on it paints one frame of "you have
    /// nothing yet" before the skeleton ever appears. A store built without a service —
    /// previews, sample data, tests — has nothing to wait for and is never in this state.
    var isInitialLoad: Bool {
        service != nil && !hasLoaded && (!loadFailed || isLoading)
    }

    init(
        service: UserBookService? = nil,
        clubService: ClubService? = nil,
        books: [LibraryBook] = [],
        clubs: [ClubSummary] = [],
        pendingMutationJournal: (any PendingMutationJournal)? = nil,
        accountID: String? = nil,
        pendingMutationAccountScope: PendingMutationAccountScope? = nil
    ) {
        self.service = service
        self.clubService = clubService
        self.books = books
        self.clubs = clubs
        self.pendingMutationJournal = pendingMutationJournal
        let normalizedAccountID = accountID?.trimmingCharacters(in: .whitespacesAndNewlines)
        self.initialAccountID = normalizedAccountID?.isEmpty == true ? nil : normalizedAccountID
        self.pendingMutationAccountScope = pendingMutationAccountScope ??
            ((pendingMutationJournal != nil || self.initialAccountID != nil)
                ? PendingMutationAccountScope(accountID: self.initialAccountID, journal: pendingMutationJournal)
                : nil)
    }

    // MARK: Reading the shelf
}
