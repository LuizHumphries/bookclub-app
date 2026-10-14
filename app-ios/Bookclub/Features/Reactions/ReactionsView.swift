import Foundation
import SwiftUI

// MARK: - Reactions page

struct ReactionsView: View {
    let route: ReactionsRoute
    let store: LibraryStore
    let service: ClubService
    let viewerName: String?
    let viewerImage: String?
    /// Static golden fixtures can opt out of their initial network task while still
    /// exercising the same refreshable production path. Production keeps this enabled.
    let loadInitialClubData: Bool

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) var toasts
    @Environment(\.dismiss) var dismiss
    @Environment(\.dynamicTypeSize) var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.layoutDirection) var layoutDirection

    @State var scope: ReactionsScope
    @State var sort: ReactionsSort = .bookOrder
    @State var privacyFilter: ReactionsPrivacyFilter = .all
    @State var clubOptions: [ClubBookAudienceOption] = []
    @State var selectedClub: ClubBookAudienceOption?
    @State var clubSnapshot: ClubSnapshot?
    @State var clubAnnotations: [APIClubBookAnnotation] = []
    @State var pageReactions: [APIPageReaction] = []
    @State var clubPageReactions: [APIPageReaction] = []
    @State var ownerPageReactionsLoaded = false
    @State var pageReactionsLoadFailed = false
    @State var ownerLoadGeneration = 0
    @State var clubLoadGeneration = 0
    @State var isLoading = true
    @State var loadError: String?
    @State var ownerActionsLoadFailed = false
    @State var expandedGroups = Set<String>()
    @State var exactPage: Int?
    @State var isShowingJump = false
    @State var isShowingClubPicker = false
    @State var isShowingFilterPopover = false
    @State var isShowingSortPopover = false
    @State var isShowingAudiencePicker = false
    @State var isShowingReactionComposer = false
    @State var reactionComposerDetent: PresentationDetent = .large
    @State var pageReactionSaveError: String?
    @State var isAudienceOptionsLoaded = false
    @State var audienceOptionsError: String?
    @State private var reactionSaveError: String?
    @State var audienceAnnotationID: String?
    @State var audiencePageReaction: APIPageReaction?
    @State var audienceInitialSelection = UserBookAnnotationAudience.private
    @State var isLoadingAudienceOptions = false
    @State var suppressedAnnotationIDs = Set<String>()
    @State var suppressedClubReactionIDs = Set<String>()
    @State var pendingDelete: ReactionProjection?
    @State var isConfirmingDelete = false
    @State var pendingPageReactionDelete: APIPageReaction?
    @State var isConfirmingPageReactionDelete = false
    @State var isWorking = false
    @State var reportAnnotation: APIClubBookAnnotation?
    @State var isShowingReport = false
    @State var reportPageReaction: APIPageReaction?
    @State var isShowingPageReactionReport = false
    @State var firstReactionCelebrated = false
    @State var firstReactionSparkleTrigger = 0

    init(
        route: ReactionsRoute,
        store: LibraryStore,
        service: ClubService,
        viewerName: String? = nil,
        viewerImage: String? = nil,
        initialClubSnapshot: ClubSnapshot? = nil,
        initialClubAnnotations: [APIClubBookAnnotation] = [],
        initialClubPageReactions: [APIPageReaction] = [],
        initialExpandedSectionIDs: Set<String> = [],
        loadInitialClubData: Bool = true
    ) {
        self.route = route
        self.store = store
        self.service = service
        self.viewerName = viewerName
        self.viewerImage = viewerImage
        self.loadInitialClubData = loadInitialClubData
        let resolvedScope: ReactionsScope
        switch route.initialScope {
        case .yours where route.hasPersonalScope:
            resolvedScope = .yours
        case .club where route.hasClubScope:
            resolvedScope = .club
        case .yours where route.hasClubScope:
            resolvedScope = .club
        default:
            resolvedScope = .yours
        }
        _scope = State(initialValue: resolvedScope)
        _clubSnapshot = State(initialValue: initialClubSnapshot)
        _clubAnnotations = State(initialValue: initialClubAnnotations)
        _clubPageReactions = State(initialValue: initialClubPageReactions)
        _expandedGroups = State(initialValue: initialExpandedSectionIDs)
    }

    var copy: BookclubCopy { BookclubCopy(language: settings.language) }
    var entry: LibraryBook? {
        guard let id = route.userBookID else { return nil }
        return store.book(id: id)
    }
    var activeClubID: String? { route.clubID ?? selectedClub?.clubID }
    var activeClubBookID: String? { route.clubBookID ?? selectedClub?.clubBookID }
    var hasPersonalScope: Bool { route.hasPersonalScope }
    private var validExplicitClubContext: Bool {
        guard route.hasClubScope else { return false }
        // Keep an explicit route stable while the authoritative ClubBook snapshot is
        // loading. Once loaded, the selected ClubBook must actually exist and match
        // the personal catalogue edition when a personal entry is present.
        guard let clubSnapshot else { return true }
        guard let clubBook = clubSnapshot.books.first(where: { $0.id == route.clubBookID }) else {
            return false
        }
        return reactionClubBookMatchesPersonalEdition(clubBook, personalBook: entry?.book)
    }
    private var validSelectedClubContext: Bool {
        guard let selectedClub else { return false }
        // The picker options are the current eligible audience projection. Keep a
        // selected target only while that exact Club/ClubBook pair remains eligible;
        // this still allows the normal pending load because the option is retained
        // while its authoritative snapshot is fetched.
        guard clubOptions.contains(where: {
            $0.clubID == selectedClub.clubID && $0.clubBookID == selectedClub.clubBookID
        }) else {
            return false
        }
        // A newly selected option is pending while its snapshot loads. Do not let the
        // previous Club's snapshot invalidate that legitimate transition.
        guard let clubSnapshot, clubSnapshot.club.id == selectedClub.clubID else { return true }
        guard let clubBook = clubSnapshot.books.first(where: { $0.id == selectedClub.clubBookID }) else {
            return false
        }
        return reactionClubBookMatchesPersonalEdition(clubBook, personalBook: entry?.book)
    }
    var hasClubScope: Bool {
        // An explicit route is authoritative: a stale or mismatched ClubBook must not
        // be rescued by unrelated eligible options loaded for the personal edition.
        // Options can establish Club only for a personal route that did not name one.
        route.hasClubScope ? validExplicitClubContext : (selectedClub != nil ? validSelectedClubContext : !clubOptions.isEmpty)
    }
    var hasBothScopes: Bool { hasPersonalScope && hasClubScope }

    var book: APIBook? {
        entry?.book ?? activeClubBookID.flatMap { id in
            clubSnapshot?.books.first(where: { $0.id == id })?.book
        }
    }

    private var personalAnnotations: [APIUserBookAnnotation] {
        entry?.noteAnnotations ?? []
    }

    private var hasExistingOwnerReaction: Bool {
        personalAnnotations.contains { $0.reaction != nil } || !pageReactions.isEmpty
    }

    var shouldCelebrateFirstOwnerReaction: Bool {
        shouldCelebrateFirstReaction(
            hasPersonalBook: route.userBookID != nil,
            ownerAnnotationsLoaded: entry?.userBook.annotations != nil,
            ownerPageReactionsLoaded: ownerPageReactionsLoaded,
            hasExistingReaction: hasExistingOwnerReaction,
            alreadyCelebrated: firstReactionCelebrated
        )
    }

    private var personalRows: [ReactionProjection] {
        let rows = reactionProjections(from: personalAnnotations)
        guard privacyFilter != .all else { return rows }
        return rows.filter { row in
            switch privacyFilter {
            case .all: true
            case .shared:
                switch row.audience?.visibility {
                case .allClubs, .club: true
                case .private, .unknown, nil: false
                }
            case .private:
                row.audience?.visibility == .private
            }
        }
    }

    private var clubRows: [ReactionProjection] {
        let byID = Dictionary(uniqueKeysWithValues: personalAnnotations.map { ($0.annotationId, $0) })
        return reactionProjections(
            from: clubAnnotations,
            personalByID: byID,
            viewerMembershipID: clubSnapshot?.club.viewerMembership?.id
        )
            .filter { row in
                guard !suppressedAnnotationIDs.contains(row.annotationID),
                      !suppressedClubReactionIDs.contains(clubReactionSuppressionKey(for: row.annotationID)) else {
                    return false
                }
                guard row.isViewer,
                      entry?.userBook.annotations != nil else {
                    return true
                }
                return viewerClubReactionIsVisible(
                    row,
                    personal: byID[row.annotationID],
                    clubBookID: activeClubBookID
                )
            }
    }

    var rows: [ReactionProjection] {
        scope == .yours ? personalRows : clubRows
    }

    var visiblePageReactions: [APIPageReaction] {
        let source = scope == .yours ? pageReactions : clubPageReactions
        let audienceFiltered = scope == .yours ? source.filter { reaction in
            switch privacyFilter {
            case .all: true
            case .shared: reaction.visibility != .private
            case .private: reaction.visibility == .private
            }
        } : source
        let pageFiltered = exactPage.map { page in
            audienceFiltered.filter { reaction in
                guard let end = reaction.bookPageEnd else { return reaction.bookPage == page }
                return reaction.bookPage...end ~= page
            }
        } ?? audienceFiltered
        return pageFiltered.sorted {
            if sort == .bookOrder, $0.bookPage != $1.bookPage { return $0.bookPage < $1.bookPage }
            if $0.createdAt != $1.createdAt { return sort == .bookOrder ? $0.createdAt < $1.createdAt : $0.createdAt > $1.createdAt }
            return sort == .bookOrder ? $0.reactionId < $1.reactionId : $0.reactionId > $1.reactionId
        }
    }

    private var groups: [ReactionGroup] {
        groupedReactions(rows, sort: sort)
    }

    private var displayedGroups: [ReactionGroup] {
        guard let exactPage else { return groups }
        return reactionGroups(onPage: exactPage, from: groups)
    }

    var feedSections: [ReactionsFeedSection] {
        orderedReactionsFeedSections(
            legacy: displayedGroups,
            pageReactions: scope == .yours ? pageReactions : clubPageReactions,
            exactPage: exactPage,
            privacyFilter: privacyFilter,
            scope: scope,
            sort: sort
        )
    }

    var totalPages: Int {
        let values = personalAnnotations.compactMap(\.totalPagesSnapshot)
            + clubAnnotations.compactMap(\.totalPagesSnapshot)
        return max(1, book?.pageCount ?? 0, values.max() ?? 0)
    }

    var clubName: String? {
        if let club = clubSnapshot?.club {
            return club.isRestricted ? copy.clubRestrictedFallback : club.name
        }
        return selectedClub?.clubName
    }
}
