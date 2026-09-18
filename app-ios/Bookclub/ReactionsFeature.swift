import Foundation
import ImageIO
import PhotosUI
import SwiftUI
import UIKit
import UniformTypeIdentifiers

// MARK: - Reaction domain

/// The contract's reaction vocabulary. Unknown values remain readable and stable when
/// the API grows, instead of making the entire annotation projection fail to decode.
enum ReactionKind: Hashable, Sendable, Identifiable, CaseIterable, Codable {
    case excited
    case moved
    case surprised
    case confused
    case sad
    case unknown(String)

    static var allCases: [ReactionKind] {
        [.excited, .moved, .surprised, .confused, .sad]
    }

    init(from decoder: Decoder) throws {
        self.init(rawValue: try decoder.singleValueContainer().decode(String.self))
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        try container.encode(rawValue)
    }

    init(rawValue: String) {
        switch rawValue {
        case "excited": self = .excited
        case "moved": self = .moved
        case "surprised": self = .surprised
        case "confused": self = .confused
        case "sad": self = .sad
        default: self = .unknown(rawValue)
        }
    }

    var rawValue: String {
        switch self {
        case .excited: "excited"
        case .moved: "moved"
        case .surprised: "surprised"
        case .confused: "confused"
        case .sad: "sad"
        case let .unknown(raw): raw
        }
    }

    var id: String { rawValue }

    var symbolName: String {
        switch self {
        case .excited: "sparkles"
        case .moved: "heart.fill"
        case .surprised: "burst.fill"
        case .confused: "questionmark.circle"
        case .sad: "cloud.rain"
        case .unknown: "quote.bubble"
        }
    }

    var accent: BookclubAccent {
        switch self {
        case .excited: .amber
        case .moved: .clay
        case .surprised: .sunset
        case .confused: .lagoon
        case .sad: .cobalt
        case .unknown: .cobalt
        }
    }

    func displayName(copy: BookclubCopy) -> String {
        switch self {
        case .excited: copy.reactionExcited
        case .moved: copy.reactionMoved
        case .surprised: copy.reactionSurprised
        case .confused: copy.reactionConfused
        case .sad: copy.reactionSad
        case .unknown: copy.reactionUnknown
        }
    }
}

enum ReactionsScope: String, Hashable, Sendable, Codable {
    case yours
    case club
}

enum ReactionsSort: String, Hashable, Sendable, Codable, CaseIterable {
    case bookOrder
    case latestFirst
}

enum ReactionsPrivacyFilter: String, Hashable, Sendable, Codable, CaseIterable {
    case all
    case shared
    case `private`
}

func shouldCelebrateFirstReaction(
    hasPersonalBook: Bool,
    ownerAnnotationsLoaded: Bool,
    ownerPageReactionsLoaded: Bool,
    hasExistingReaction: Bool,
    alreadyCelebrated: Bool
) -> Bool {
    hasPersonalBook &&
        ownerAnnotationsLoaded &&
        ownerPageReactionsLoaded &&
        !hasExistingReaction &&
        !alreadyCelebrated
}

/// A pushed destination can be entered from either side of the product. A route is
/// intentionally data-only: no navigation code invents a Club or ClubBook ID.
struct ReactionsRoute: Hashable, Sendable {
    let userBookID: String?
    let clubID: String?
    let clubBookID: String?
    let initialScope: ReactionsScope

    init(
        userBookID: String? = nil,
        clubID: String? = nil,
        clubBookID: String? = nil,
        initialScope: ReactionsScope
    ) {
        self.userBookID = userBookID
        self.clubID = clubID
        self.clubBookID = clubBookID
        self.initialScope = initialScope
    }

    var hasPersonalScope: Bool { userBookID?.isEmpty == false }
    var hasClubScope: Bool {
        clubID?.isEmpty == false && clubBookID?.isEmpty == false
    }

    var isValid: Bool {
        hasPersonalScope || hasClubScope
    }
}

/// A ClubBook is a valid reactions target for a personal edition only when its
/// catalogue identity still points at the same provider edition. IDs are preferred,
/// with the provider's external ID as the compatibility fallback used by ClubBook
/// and personal-book joins elsewhere in the app.
func reactionClubBookMatchesPersonalEdition(_ clubBook: APIClubBook, personalBook: APIBook?) -> Bool {
    guard let personalBook else { return true }
    guard clubBook.book.source.caseInsensitiveCompare(personalBook.source) == .orderedSame else {
        return false
    }
    if clubBook.book.id == personalBook.id { return true }
    guard let clubExternalID = clubBook.book.externalId,
          !clubExternalID.isEmpty,
          let personalExternalID = personalBook.externalId,
          !personalExternalID.isEmpty else {
        return false
    }
    return clubExternalID == personalExternalID
}

/// One visible reaction after source-specific restrictions and joins have been applied.
/// Personal annotations carry the full audience; Club annotations carry the public
/// membership/profile projection and may join a viewer's personal annotation by ID.
struct ReactionProjection: Identifiable, Hashable, Sendable {
    let annotationID: String
    let reaction: ReactionKind
    let text: String?
    let readingRecordID: String?
    let page: Int?
    let totalPagesSnapshot: Int?
    let audience: UserBookAnnotationAudience?
    let membershipID: String?
    let authorName: String?
    let authorImage: String?
    let isViewer: Bool
    let viewerIdentityKnown: Bool
    let profileRestricted: Bool
    let notesRestricted: Bool
    let createdAt: String
    let updatedAt: String

    var id: String { annotationID }

    init(personal annotation: APIUserBookAnnotation) {
        annotationID = annotation.annotationId
        reaction = ReactionKind(rawValue: annotation.reaction ?? "unknown")
        text = annotation.text
        readingRecordID = annotation.readingRecordId
        page = annotation.page
        totalPagesSnapshot = annotation.totalPagesSnapshot
        audience = annotation.audience
        membershipID = nil
        authorName = nil
        authorImage = nil
        isViewer = true
        viewerIdentityKnown = true
        profileRestricted = false
        notesRestricted = false
        createdAt = annotation.createdAt
        updatedAt = annotation.updatedAt
    }

    init?(
        club annotation: APIClubBookAnnotation,
        personal: APIUserBookAnnotation?,
        viewerMembershipID: String? = nil
    ) {
        // Restriction is authoritative even if an older cached response still has a
        // reaction or commentary value. Never let restricted content leak into groups.
        guard !annotation.notesRestricted,
              let rawReaction = annotation.reaction else {
            return nil
        }

        annotationID = annotation.annotationId
        reaction = ReactionKind(rawValue: rawReaction)
        text = annotation.text
        readingRecordID = personal?.readingRecordId
        page = annotation.page
        totalPagesSnapshot = annotation.totalPagesSnapshot
        audience = personal?.audience
        membershipID = annotation.membershipId
        authorName = annotation.profileRestricted ? nil : annotation.user.name
        authorImage = annotation.profileRestricted ? nil : annotation.user.image
        // A stable annotation join tells us which personal row belongs to the
        // viewer, but the Club snapshot's viewerMembership is the authority for
        // action eligibility. A missing snapshot must fail closed.
        isViewer = viewerMembershipID != nil && annotation.membershipId == viewerMembershipID
        viewerIdentityKnown = viewerMembershipID != nil
        profileRestricted = annotation.profileRestricted
        notesRestricted = annotation.notesRestricted
        createdAt = annotation.createdAt
        updatedAt = annotation.updatedAt
    }
}

struct ReactionGroup: Identifiable, Hashable, Sendable {
    let page: Int?
    let rows: [ReactionProjection]

    var id: String { page.map(String.init) ?? "whole-book" }
    var count: Int { rows.count }
    var newestDate: Date {
        rows.compactMap { APITimestamp.parse($0.createdAt) }.max() ?? .distantPast
    }
}

struct PageReactionFeedKey: Hashable {
    let start: Int
    let end: Int?

    init(start: Int, end: Int?) {
        self.start = start
        self.end = end == start ? nil : end
    }
}

/// One accordion section can contain both the legacy annotation projection and the
/// lossless PageReaction projection. Exact-page rows use the same key regardless of
/// their source; ranges remain one immutable section and whole-book rows stay last.
struct ReactionsFeedSection: Identifiable, Hashable {
    let page: Int?
    let pageEnd: Int?
    let legacyRows: [ReactionProjection]
    let pageRows: [APIPageReaction]

    var id: String { "\(page.map(String.init) ?? "whole")-\(pageEnd.map(String.init) ?? "single")" }
    var count: Int { legacyRows.count + pageRows.count }
    var startPage: Int { page ?? Int.max }
    var endPage: Int { pageEnd ?? page ?? Int.max }
    var newestDate: Date {
        (legacyRows.compactMap { APITimestamp.parse($0.createdAt) } +
            pageRows.compactMap { APITimestamp.parse($0.createdAt) }).max() ?? .distantPast
    }

    func contains(page requestedPage: Int) -> Bool {
        guard let page else { return false }
        return page...(pageEnd ?? page) ~= requestedPage
    }
}

private struct ReactionsFeedSectionKey: Hashable {
    let page: Int?
    let end: Int?
}

func reactionFeedSectionRows(
    _ section: ReactionsFeedSection,
    isExpanded: Bool
) -> (legacyRows: [ReactionProjection], pageRows: [APIPageReaction]) {
    guard isExpanded else { return ([], []) }
    return (section.legacyRows, section.pageRows)
}

func orderedReactionsFeedSections(
    legacy: [ReactionGroup],
    pageReactions: [APIPageReaction],
    exactPage: Int? = nil,
    privacyFilter: ReactionsPrivacyFilter = .all,
    scope: ReactionsScope,
    sort: ReactionsSort
) -> [ReactionsFeedSection] {
    let filteredPageReactions = pageReactions.filter { reaction in
        if scope == .yours {
            switch privacyFilter {
            case .all: break
            case .shared where reaction.visibility == .private: return false
            case .private where reaction.visibility != .private: return false
            default: break
            }
        }
        guard let exactPage else { return true }
        let end = reaction.bookPageEnd ?? reaction.bookPage
        return reaction.bookPage...end ~= exactPage
    }
    var sectionsByKey: [ReactionsFeedSectionKey: ReactionsFeedSection] = [:]
    for group in legacy {
        let key = ReactionsFeedSectionKey(page: group.page, end: nil)
        sectionsByKey[key] = ReactionsFeedSection(
            page: group.page,
            pageEnd: nil,
            legacyRows: group.rows,
            pageRows: sectionsByKey[key]?.pageRows ?? []
        )
    }

    let sortedPageReactions = Dictionary(
        grouping: filteredPageReactions,
        by: { ReactionsFeedSectionKey(page: $0.bookPage, end: $0.bookPageEnd == $0.bookPage ? nil : $0.bookPageEnd) }
    ).mapValues { values in
        values.sorted {
            let leftDate = APITimestamp.parse($0.createdAt) ?? .distantPast
            let rightDate = APITimestamp.parse($1.createdAt) ?? .distantPast
            if leftDate != rightDate {
                return sort == .bookOrder ? leftDate < rightDate : leftDate > rightDate
            }
            return sort == .bookOrder ? $0.reactionId < $1.reactionId : $0.reactionId > $1.reactionId
        }
    }
    for (key, rows) in sortedPageReactions {
        let existing = sectionsByKey[key]
        sectionsByKey[key] = ReactionsFeedSection(
            page: key.page,
            pageEnd: key.end,
            legacyRows: existing?.legacyRows ?? [],
            pageRows: rows
        )
    }

    let sections = Array(sectionsByKey.values)
    switch sort {
    case .bookOrder:
        return sections.sorted {
            if $0.startPage != $1.startPage { return $0.startPage < $1.startPage }
            if $0.endPage != $1.endPage { return $0.endPage < $1.endPage }
            return $0.id < $1.id
        }
    case .latestFirst:
        return sections.sorted {
            if $0.newestDate != $1.newestDate { return $0.newestDate > $1.newestDate }
            if $0.startPage != $1.startPage { return $0.startPage < $1.startPage }
            if $0.endPage != $1.endPage { return $0.endPage < $1.endPage }
            return $0.id < $1.id
        }
    }
}

/// Returns only annotations carrying a reaction. Text-only annotations remain available to
/// the Notes surface but are not accidentally synthesized as reaction rows.
func reactionProjections(from annotations: [APIUserBookAnnotation]) -> [ReactionProjection] {
    annotations
        .filter { $0.reaction != nil }
        .map(ReactionProjection.init(personal:))
}

func reactionProjections(
    from annotations: [APIClubBookAnnotation],
    personalByID: [String: APIUserBookAnnotation] = [:],
    viewerMembershipID: String? = nil
) -> [ReactionProjection] {
    annotations.compactMap { annotation in
        ReactionProjection(
            club: annotation,
            personal: personalByID[annotation.annotationId],
            viewerMembershipID: viewerMembershipID
        )
    }
}

/// A viewer's accepted personal annotation is the local authority for the same row in a
/// Club projection. Once personal annotations have loaded, a stale shared response must not
/// resurrect a deleted reaction or one whose audience no longer includes this ClubBook.
func viewerClubReactionIsVisible(
    _ row: ReactionProjection,
    personal: APIUserBookAnnotation?,
    clubBookID: String?
) -> Bool {
    guard row.isViewer else { return true }
    guard let personal,
          personal.reaction != nil else {
        return false
    }
    let audience = personal.audience
    switch audience.visibility {
    case .allClubs:
        return true
    case .club:
        guard let clubBookID else { return false }
        return audience.clubBookIDs.contains(clubBookID)
    case .private, .unknown:
        return false
    }
}

/// Groups in one linear pass. Book order keeps numbered pages ascending and puts the
/// page-less Whole book group last; Latest first orders groups by their newest row.
func groupedReactions(
    _ rows: [ReactionProjection],
    sort: ReactionsSort = .bookOrder
) -> [ReactionGroup] {
    var groupsByPage: [Int?: [ReactionProjection]] = [:]
    var pageOrder: [Int?] = []
    for row in rows {
        if groupsByPage[row.page] == nil { pageOrder.append(row.page) }
        groupsByPage[row.page, default: []].append(row)
    }

    func chronological(_ row: ReactionProjection) -> (Date, String) {
        (APITimestamp.parse(row.createdAt) ?? .distantPast, row.annotationID)
    }

    var groups = pageOrder.compactMap { page -> ReactionGroup? in
        guard let values = groupsByPage[page], !values.isEmpty else { return nil }
        let sortedRows: [ReactionProjection]
        switch sort {
        case .bookOrder:
            sortedRows = values.sorted {
                let left = chronological($0)
                let right = chronological($1)
                if left.0 != right.0 { return left.0 < right.0 }
                return left.1 < right.1
            }
        case .latestFirst:
            sortedRows = values.sorted {
                let left = chronological($0)
                let right = chronological($1)
                if left.0 != right.0 { return left.0 > right.0 }
                return left.1 > right.1
            }
        }
        return ReactionGroup(page: page, rows: sortedRows)
    }

    switch sort {
    case .bookOrder:
        groups.sort { left, right in
            switch (left.page, right.page) {
            case let (left?, right?): return left == right ? false : left < right
            case (nil, nil): return false
            case (nil, _): return false
            case (_, nil): return true
            }
        }
    case .latestFirst:
        groups.sort { left, right in
            if left.newestDate != right.newestDate { return left.newestDate > right.newestDate }
            switch (left.page, right.page) {
            case let (left?, right?): return left < right
            case (nil, nil): return false
            case (nil, _): return false
            case (_, nil): return true
            }
        }
    }
    return groups
}

func reactionGroups(onPage page: Int, from groups: [ReactionGroup]) -> [ReactionGroup] {
    groups.filter { $0.page == page }
}

func reactionPreview(_ group: ReactionGroup, isExpanded: Bool) -> [ReactionProjection] {
    reactionPreview(group, isExpanded: isExpanded, isCollapsed: false)
}

func reactionPreview(
    _ group: ReactionGroup,
    isExpanded: Bool,
    isCollapsed: Bool
) -> [ReactionProjection] {
    guard !isCollapsed else { return [] }
    return isExpanded ? group.rows : Array(group.rows.prefix(2))
}

func reactionRemainingCount(_ group: ReactionGroup, isExpanded: Bool) -> Int {
    reactionRemainingCount(group, isExpanded: isExpanded, isCollapsed: false)
}

func reactionRemainingCount(
    _ group: ReactionGroup,
    isExpanded: Bool,
    isCollapsed: Bool
) -> Int {
    isCollapsed || isExpanded ? 0 : max(0, group.rows.count - 2)
}

/// Computes the exact audience mutation for Hide from this club. Returning nil is a
/// deliberate fail-closed result for unknown/incomplete owner audiences.
func audienceAfterHidingFromClub(
    _ audience: UserBookAnnotationAudience,
    clubBookID: String,
    eligibleClubBookIDs: [String]
) -> UserBookAnnotationAudience? {
    switch audience.visibility {
    case .club:
        guard audience.clubBookIDs.contains(clubBookID) else { return nil }
        let remaining = audience.clubBookIDs.filter { $0 != clubBookID }
        return remaining.isEmpty ? .private : .selectedClubs(remaining)
    case .allClubs:
        let eligible = Set(eligibleClubBookIDs)
        guard eligible.contains(clubBookID) else { return nil }
        let remaining = eligible.subtracting([clubBookID]).sorted()
        return remaining.isEmpty ? .private : .selectedClubs(remaining)
    case .private, .unknown:
        return nil
    }
}

/// Computes the equivalent PageReaction audience after a viewer hides their own
/// reaction from one Club. The server stores one reaction with explicit range/content;
/// this helper changes only visibility and never fans it out or mutates its content.
func pageReactionAudienceAfterHidingFromClub(
    _ reaction: APIPageReaction,
    clubBookID: String,
    eligibleClubBookIDs: [String]
) -> (visibility: PageReactionVisibility, clubBookIDs: [String])? {
    switch reaction.visibility {
    case .private:
        return nil
    case .club:
        guard reaction.clubBookIds.contains(clubBookID) else { return nil }
        let remaining = reaction.clubBookIds.filter { $0 != clubBookID }.sorted()
        return remaining.isEmpty ? (.private, []) : (.club, remaining)
    case .allClubs:
        let eligible = Set(eligibleClubBookIDs)
        guard eligible.contains(clubBookID) else { return nil }
        let remaining = eligible.subtracting([clubBookID]).sorted()
        return remaining.isEmpty ? (.private, []) : (.club, remaining)
    }
}

// MARK: - Reactions page

struct ReactionsView: View {
    let route: ReactionsRoute
    let store: LibraryStore
    let service: ClubService
    let viewerName: String?
    let viewerImage: String?
    /// Static golden fixtures can opt out of their initial network task while still
    /// exercising the same refreshable production path. Production keeps this enabled.
    private let loadInitialClubData: Bool

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.layoutDirection) private var layoutDirection

    @State private var scope: ReactionsScope
    @State private var sort: ReactionsSort = .bookOrder
    @State private var privacyFilter: ReactionsPrivacyFilter = .all
    @State private var clubOptions: [ClubBookAudienceOption] = []
    @State private var selectedClub: ClubBookAudienceOption?
    @State private var clubSnapshot: ClubSnapshot?
    @State private var clubAnnotations: [APIClubBookAnnotation] = []
    @State private var pageReactions: [APIPageReaction] = []
    @State private var clubPageReactions: [APIPageReaction] = []
    @State private var ownerPageReactionsLoaded = false
    @State private var pageReactionsLoadFailed = false
    @State private var ownerLoadGeneration = 0
    @State private var clubLoadGeneration = 0
    @State private var isLoading = true
    @State private var loadError: String?
    @State private var ownerActionsLoadFailed = false
    @State private var expandedGroups = Set<String>()
    @State private var exactPage: Int?
    @State private var isShowingJump = false
    @State private var isShowingClubPicker = false
    @State private var isShowingFilterPopover = false
    @State private var isShowingSortPopover = false
    @State private var isShowingAudiencePicker = false
    @State private var isShowingReactionComposer = false
    @State private var reactionComposerDetent: PresentationDetent = .large
    @State private var pageReactionSaveError: String?
    @State private var isAudienceOptionsLoaded = false
    @State private var audienceOptionsError: String?
    @State private var reactionSaveError: String?
    @State private var audienceAnnotationID: String?
    @State private var audiencePageReaction: APIPageReaction?
    @State private var audienceInitialSelection = UserBookAnnotationAudience.private
    @State private var isLoadingAudienceOptions = false
    @State private var suppressedAnnotationIDs = Set<String>()
    @State private var suppressedClubReactionIDs = Set<String>()
    @State private var pendingDelete: ReactionProjection?
    @State private var isConfirmingDelete = false
    @State private var pendingPageReactionDelete: APIPageReaction?
    @State private var isConfirmingPageReactionDelete = false
    @State private var isWorking = false
    @State private var reportAnnotation: APIClubBookAnnotation?
    @State private var isShowingReport = false
    @State private var reportPageReaction: APIPageReaction?
    @State private var isShowingPageReactionReport = false
    @State private var firstReactionCelebrated = false
    @State private var firstReactionSparkleTrigger = 0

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

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }
    private var entry: LibraryBook? {
        guard let id = route.userBookID else { return nil }
        return store.book(id: id)
    }
    private var activeClubID: String? { route.clubID ?? selectedClub?.clubID }
    private var activeClubBookID: String? { route.clubBookID ?? selectedClub?.clubBookID }
    private var hasPersonalScope: Bool { route.hasPersonalScope }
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
    private var hasClubScope: Bool {
        // An explicit route is authoritative: a stale or mismatched ClubBook must not
        // be rescued by unrelated eligible options loaded for the personal edition.
        // Options can establish Club only for a personal route that did not name one.
        route.hasClubScope ? validExplicitClubContext : (selectedClub != nil ? validSelectedClubContext : !clubOptions.isEmpty)
    }
    private var hasBothScopes: Bool { hasPersonalScope && hasClubScope }

    private var book: APIBook? {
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

    private var shouldCelebrateFirstOwnerReaction: Bool {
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

    private var rows: [ReactionProjection] {
        scope == .yours ? personalRows : clubRows
    }

    private var visiblePageReactions: [APIPageReaction] {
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

    private var feedSections: [ReactionsFeedSection] {
        orderedReactionsFeedSections(
            legacy: displayedGroups,
            pageReactions: scope == .yours ? pageReactions : clubPageReactions,
            exactPage: exactPage,
            privacyFilter: privacyFilter,
            scope: scope,
            sort: sort
        )
    }

    private var totalPages: Int {
        let values = personalAnnotations.compactMap(\.totalPagesSnapshot)
            + clubAnnotations.compactMap(\.totalPagesSnapshot)
        return max(1, book?.pageCount ?? 0, values.max() ?? 0)
    }

    private var clubName: String? {
        if let club = clubSnapshot?.club {
            return club.isRestricted ? copy.clubRestrictedFallback : club.name
        }
        return selectedClub?.clubName
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .reactions, topPadding: BookclubSpace.stackSm) {
            heroStage
            utilityControls
            reactionAddControl

            if let loadError {
                BookclubNotice(text: loadError, isError: true)
            }
            if scope == .club, ownerActionsLoadFailed {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubNotice(text: copy.reactionsLoadFailed, tone: .error)
                    Button(copy.retryAction) {
                        Task { await load() }
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: false))
                }
            }

            content
        }
        .toolbar(.hidden, for: .navigationBar)
        .task { await load(loadInitialClubData: loadInitialClubData) }
        .refreshable { await load() }
        .onChange(of: hasClubScope, initial: true) { _, isAvailable in
            guard !isAvailable, scope == .club, hasPersonalScope else { return }
            scope = .yours
            exactPage = nil
            expandedGroups.removeAll()
        }
        .sheet(isPresented: $isShowingJump) {
            ReactionsJumpPageSheet(
                copy: copy,
                totalPages: totalPages,
                initialPage: exactPage,
                onJump: { page in
                    exactPage = page
                    isShowingJump = false
                },
                onShowAll: {
                    exactPage = nil
                    isShowingJump = false
                }
            )
            .bookclubSheet([.medium])
        }
        .sheet(isPresented: $isShowingClubPicker) {
            ReactionsClubPicker(copy: copy, options: clubOptions) { option in
                selectedClub = option
                clubSnapshot = nil
                clubAnnotations = []
                clubPageReactions = []
                isShowingClubPicker = false
                scope = .club
                expandedGroups.removeAll()
                Task { await loadClub(option: option) }
            }
            .bookclubSheet([.medium, .large])
        }
        .sheet(isPresented: $isShowingAudiencePicker) {
            ReactionsAudiencePicker(
                copy: copy,
                initialSelection: audienceInitialSelection,
                options: clubOptions,
                isLoading: isLoadingAudienceOptions,
                isApplying: isWorking
            ) { selection in
                if let reaction = audiencePageReaction, let userBookID = route.userBookID {
                    let visibility: PageReactionVisibility
                    switch selection.visibility {
                    case .allClubs: visibility = .allClubs
                    case .private: visibility = .private
                    case .club: visibility = .club
                    case .unknown: return
                    }
                    isWorking = true
                    Task { @MainActor in
                        do {
                            let updated = try await store.updatePageReaction(
                                reaction,
                                visibility: visibility,
                                clubBookIDs: selection.clubBookIDs,
                                for: userBookID
                            )
                            ownerLoadGeneration += 1
                            pageReactions = pageReactions.map {
                                $0.reactionId == reaction.reactionId ? updated : $0
                            }
                            invalidateClubPageReactionFeed(after: updated)
                            isWorking = false
                            isShowingAudiencePicker = false
                            audiencePageReaction = nil
                            toasts.show(copy.reactionsPrivacySaved)
                        } catch {
                            isWorking = false
                            loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsPrivacySaveFailed)
                            toasts.show(copy.reactionsPrivacySaveFailed)
                        }
                    }
                    return
                }
                guard let annotationID = audienceAnnotationID, let userBookID = route.userBookID else { return }
                isWorking = true
                Task { @MainActor in
                    do {
                        try await store.updateNoteAudience(selection, annotationID: annotationID, for: userBookID)
                        isWorking = false
                        isShowingAudiencePicker = false
                        audienceAnnotationID = nil
                        toasts.show(copy.reactionsPrivacySaved)
                    } catch {
                        isWorking = false
                        loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsPrivacySaveFailed)
                        toasts.show(copy.reactionsPrivacySaveFailed)
                    }
                }
            }
            .bookclubSheet([.medium, .large])
        }
        .sheet(isPresented: $isShowingReactionComposer) {
            if let sourceBook = book {
                PageReactionComposerSheet(
                    copy: copy,
                    audienceOptions: clubOptions,
                    audienceOptionsLoading: isLoadingAudienceOptions,
                    audienceOptionsLoaded: isAudienceOptionsLoaded,
                    audienceOptionsError: audienceOptionsError,
                    onRetryAudience: loadAudienceOptions,
                    isSaving: isWorking,
                    errorMessage: pageReactionSaveError,
                    pageCount: sourceBook.pageCount
                ) { page, content, visibility, clubBookIDs in
                    let celebrateFirstReaction = shouldCelebrateFirstOwnerReaction
                    pageReactionSaveError = nil
                    isWorking = true
                    Task { @MainActor in
                        do {
                            let reaction: APIPageReaction
                            if let userBookID = route.userBookID {
                                reaction = try await store.addPageReaction(
                                    content: content,
                                    page: page,
                                    visibility: visibility,
                                    clubBookIDs: clubBookIDs,
                                    for: userBookID
                                )
                                // An in-flight owner feed must not overwrite the
                                // accepted mutation when it resumes after this point.
                                ownerLoadGeneration += 1
                                pageReactions.append(reaction)
                                invalidateClubPageReactionFeed(after: reaction)
                            } else if let clubID = activeClubID, let clubBookID = activeClubBookID {
                                reaction = try await store.addClubPageReaction(
                                    content: content,
                                    page: page,
                                    visibility: visibility,
                                    clubBookIDs: clubBookIDs,
                                    clubID: clubID,
                                    clubBookID: clubBookID
                                )
                                // A Club create can be private or personalized. The Club
                                // response is not a visibility projection for this viewer,
                                // so refresh the authoritative shared feed instead of
                                // appending the mutation response into it.
                                _ = reaction
                                // The server ensures the owner UserBook for a Club-only
                                // create. Refresh the shared library projection so the
                                // private result is discoverable from Yours later; a
                                // refresh failure must not turn an accepted create into
                                // a failed publish.
                                _ = await store.reload()
                                await loadClub()
                            } else {
                                throw BookNoteDeletionError.unavailable
                            }
                            isWorking = false
                            isShowingReactionComposer = false
                            if route.userBookID != nil { scope = .yours }
                            privacyFilter = .all
                            exactPage = nil
                            expandedGroups.removeAll()
                            if celebrateFirstReaction && !firstReactionCelebrated {
                                firstReactionCelebrated = true
                                firstReactionSparkleTrigger += 1
                                toasts.show(copy.reactionsFirstSaved)
                            } else {
                                toasts.show(copy.reactionsSaved)
                            }
                        } catch {
                            isWorking = false
                            pageReactionSaveError = localizedAPIErrorMessage(
                                for: error,
                                copy: copy,
                                fallback: copy.reactionsSaveFailed
                            )
                            toasts.show(copy.reactionsSaveFailed, isError: true)
                        }
                    }
                }
                .bookclubSheet([.medium, .large], selection: $reactionComposerDetent)
            }
        }
        .sheet(isPresented: $isShowingReport) {
            if let annotation = reportAnnotation,
               let clubID = activeClubID,
               let clubBookID = activeClubBookID {
                SafetyReportSheet(
                    target: .sharedNote(
                        clubID: clubID,
                        clubBookID: clubBookID,
                        membershipID: annotation.membershipId,
                        annotationID: annotation.annotationId
                    ),
                    service: service.contractService
                )
            }
        }
        .sheet(isPresented: $isShowingPageReactionReport) {
            if let reaction = reportPageReaction,
               let clubID = activeClubID,
               let clubBookID = activeClubBookID,
               let membershipID = reaction.author?.membershipId {
                SafetyReportSheet(
                    target: .pageReaction(
                        clubID: clubID,
                        clubBookID: clubBookID,
                        membershipID: membershipID,
                        reactionID: reaction.reactionId
                    ),
                    service: service.contractService
                )
            }
        }
        .confirmationDialog(
            copy.reactionsDeleteTitle,
            isPresented: $isConfirmingDelete,
            titleVisibility: .visible
        ) {
            Button(copy.reactionsDeleteAction, role: .destructive) {
                guard let pendingDelete else { return }
                self.pendingDelete = nil
                Task { await delete(pendingDelete) }
            }
            Button(copy.bookCancel, role: .cancel) { pendingDelete = nil }
        } message: {
            Text(copy.reactionsDeleteBody)
        }
        .confirmationDialog(
            copy.reactionsDeleteTitle,
            isPresented: $isConfirmingPageReactionDelete,
            titleVisibility: .visible
        ) {
            Button(copy.reactionsDeleteAction, role: .destructive) {
                guard let pendingPageReactionDelete else { return }
                self.pendingPageReactionDelete = nil
                confirmPageReactionDelete(pendingPageReactionDelete)
            }
            Button(copy.bookCancel, role: .cancel) { pendingPageReactionDelete = nil }
        } message: {
            Text(copy.reactionsPageReactionDeleteBody)
        }
    }

    @ViewBuilder
    private var heroStage: some View {
        VStack(spacing: BookclubSpace.zero) {
            ZStack {
                HStack {
                    Button { dismiss() } label: {
                        Image(systemName: "chevron.left")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubReactionsPageMetric.rowActionBox, height: BookclubReactionsPageMetric.rowActionBox)
                    }
                    .buttonStyle(BookclubPressStyle(scale: 0.9))
                    .accessibilityLabel(copy.backAction)

                    Spacer(minLength: BookclubSpace.zero)

                }

                Text(copy.reactionsTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .allowsTightening(false)
            }
            .frame(minHeight: BookclubReactionsPageMetric.rowActionBox)

            VStack(spacing: BookclubSpace.tightGap) {
                Text(book?.title ?? copy.reactionsBookLoading)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)

                if hasClubScope {
                    Text(clubName ?? copy.reactionsClub)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .multilineTextAlignment(.center)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(.top, BookclubSpace.s1)

            if hasBothScopes {
                scopeSelector
                    .padding(.top, BookclubSpace.stackSm)
            }
        }
    }

    private var scopeSelector: some View {
        HStack(spacing: BookclubSpace.zero) {
            scopeButton(.yours, label: copy.reactionsYours)
            scopeButton(.club, label: copy.reactionsClub)
        }
        .padding(BookclubSpace.micro)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay { Capsule().stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline) }
        .clipShape(Capsule())
        .fixedSize(horizontal: true, vertical: false)
        .frame(maxWidth: .infinity, alignment: .center)
        .accessibilityElement(children: .contain)
    }

    private func scopeButton(_ value: ReactionsScope, label: String) -> some View {
        Button {
            selectScope(value)
        } label: {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(scope == value ? BookclubColor.onPrimary : BookclubColor.onSurface)
                .padding(.horizontal, BookclubSpace.s2)
                .frame(minHeight: BookclubSpace.tapTarget)
                .background(scope == value ? BookclubColor.primary : BookclubColor.surfaceContainerLowest)
                .clipShape(Capsule())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(label)
        .accessibilityAddTraits(scope == value ? .isSelected : [])
    }

    @ViewBuilder
    private var utilityControls: some View {
        VStack(spacing: BookclubSpace.s1) {
            privacyControl
            ReactionsUtilityLayout(
                forceStack: dynamicTypeSize.isAccessibilitySize,
                layoutDirection: layoutDirection
            ) {
                sortControl
                jumpControl
            }
        }
    }

    @ViewBuilder
    private var reactionAddControl: some View {
        if route.userBookID != nil || route.hasClubScope {
            Button {
                guard book != nil else { return }
                pageReactionSaveError = nil
                reactionComposerDetent = .large
                isShowingReactionComposer = true
                loadAudienceOptions()
            } label: {
                Label(copy.reactionsAdd, systemImage: "plus")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
            .disabled(isWorking || book == nil)
            .overlay {
                ReactionSparkleBurst(trigger: firstReactionSparkleTrigger)
            }
        }
    }

    private func loadAudienceOptions() {
        guard let sourceBook = book else { return }
        isLoadingAudienceOptions = true
        isAudienceOptionsLoaded = false
        audienceOptionsError = nil
        Task { @MainActor in
            defer { isLoadingAudienceOptions = false }
            do {
                clubOptions = try await store.pageReactionAudienceOptions(for: sourceBook)
                isAudienceOptionsLoaded = true
            } catch is CancellationError {
                return
            } catch {
                audienceOptionsError = localizedAPIErrorMessage(
                    for: error,
                    copy: copy,
                    fallback: copy.reactionsAudienceLoadFailed
                )
            }
        }
    }

    private var displayedPrivacyFilter: ReactionsPrivacyFilter {
        // Club projections are inherently shared. Keep the filter slot in the stable
        // header geometry, but do not show a stale Yours selection while Club is active.
        scope == .club ? .shared : privacyFilter
    }

    private var privacyControl: some View {
        Button {
            isShowingFilterPopover = true
        } label: {
            reactionsUtilityLabel(
                icon: privacySymbol(displayedPrivacyFilter),
                title: privacyLabel(displayedPrivacyFilter),
                showsDisclosure: scope == .yours
            )
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsFilter)
        .accessibilityValue(privacyLabel(displayedPrivacyFilter))
        .disabled(!hasPersonalScope || scope != .yours)
        .popover(isPresented: $isShowingFilterPopover, attachmentAnchor: .rect(.bounds), arrowEdge: .bottom) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                ForEach(ReactionsPrivacyFilter.allCases, id: \.self) { filter in
                    Button {
                        privacyFilter = filter
                        exactPage = nil
                        isShowingFilterPopover = false
                    } label: {
                        Label(privacyLabel(filter), systemImage: privacySymbol(filter))
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .buttonStyle(.plain)
                    .frame(minHeight: BookclubSpace.tapTarget)
                }
            }
            .padding(BookclubSpace.cardPadding)
            .presentationCompactAdaptation(.popover)
        }
    }

    private var sortControl: some View {
        Button {
            isShowingSortPopover = true
        } label: {
            reactionsUtilityLabel(
                icon: "list.number",
                title: sort == .bookOrder ? copy.reactionsBookOrder : copy.reactionsLatestFirst
            )
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsSort)
        .accessibilityValue(sort == .bookOrder ? copy.reactionsBookOrder : copy.reactionsLatestFirst)
        .popover(isPresented: $isShowingSortPopover, attachmentAnchor: .rect(.bounds), arrowEdge: .bottom) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Button {
                    sort = .bookOrder
                    expandedGroups.removeAll()
                    isShowingSortPopover = false
                } label: {
                    Label(copy.reactionsBookOrder, systemImage: "list.number")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: BookclubSpace.tapTarget)
                Button {
                    sort = .latestFirst
                    expandedGroups.removeAll()
                    isShowingSortPopover = false
                } label: {
                    Label(copy.reactionsLatestFirst, systemImage: "clock")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: BookclubSpace.tapTarget)
            }
            .buttonStyle(.plain)
            .padding(BookclubSpace.cardPadding)
            .presentationCompactAdaptation(.popover)
        }
    }

    private var jumpControl: some View {
        Button {
            isShowingJump = true
        } label: {
            reactionsUtilityLabel(icon: "magnifyingglass", title: copy.reactionsJumpToPage)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsJumpToPage)
        .disabled(isLoading)
    }

    private func reactionsUtilityLabel(
        icon: String,
        title: String,
        showsDisclosure: Bool = true
    ) -> some View {
        HStack(spacing: BookclubSpace.zero) {
            Image(systemName: icon)
                .bookclubIcon(BookclubIcon.md)
                .padding(.trailing, BookclubSpace.stackSm)
            Text(title)
                .bookclubText(.labelSm)
                .lineLimit(2)
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: BookclubSpace.zero)
            if showsDisclosure {
                Image(systemName: "chevron.down").bookclubIcon(BookclubIcon.sm)
            }
        }
        .foregroundStyle(BookclubColor.onSurface)
        .padding(.horizontal, BookclubSpace.s2)
        .frame(minHeight: BookclubSpace.tapTarget)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay {
            Capsule()
                .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
        }
        .clipShape(Capsule())
    }

    @ViewBuilder
    private var content: some View {
        if isLoading && rows.isEmpty && visiblePageReactions.isEmpty {
            ReactionsLoadingState(copy: copy, isClub: scope == .club)
        } else if !feedSections.isEmpty {
            VStack(alignment: .leading, spacing: BookclubSpace.zero) {
                ReactionsFeedView(
                    sections: feedSections,
                    copy: copy,
                    scope: scope,
                    expandedGroups: expandedGroups,
                    loadMedia: { reaction in
                        if scope == .yours, let userBookID = route.userBookID {
                            return try await store.pageReactionMedia(reaction, for: userBookID).value
                        }
                        if scope == .club,
                           let clubID = activeClubID,
                           let clubBookID = activeClubBookID {
                            return try await service.getClubBookPageReactionMedia(
                                clubID: clubID,
                                clubBookID: clubBookID,
                                page: reaction.bookPage,
                                reactionID: reaction.reactionId
                            ).value
                        }
                        throw BookNoteDeletionError.unavailable
                    },
                    onToggleSection: toggle,
                    onAudienceLegacy: beginAudienceEdit,
                    onDeleteLegacy: beginDelete,
                    onHideLegacy: hide,
                    onReportLegacy: report,
                    onDeletePageReaction: deletePageReaction,
                    onAudiencePageReaction: { reaction in
                        beginPageReactionAudienceEdit(reaction)
                    },
                    onHidePageReaction: { reaction in
                        hidePageReaction(reaction)
                    },
                    onReportPageReaction: { reaction in
                        reportPageReaction = reaction
                        isShowingPageReactionReport = true
                    },
                    viewerMembershipID: clubSnapshot?.club.viewerMembership?.id,
                    viewerName: viewerName,
                    viewerImage: viewerImage,
                    canMutateViewer: route.userBookID != nil,
                    canMutatePageReaction: scope == .club && clubSnapshot?.club.viewerMembership != nil
                )
                if exactPage != nil {
                    ReactionsShowAllAction(copy: copy) {
                        exactPage = nil
                    }
                    .padding(.top, BookclubSpace.stackSm)
                }
            }
        } else if let exactPage {
            ReactionsExactPageEmpty(copy: copy, page: exactPage) { self.exactPage = nil }
        } else {
            // intentionally no CTA: Add reaction is already the primary action above the feed when this route permits it.
            BookclubEmptyState(
                title: copy.reactionsEmptyTitle,
                message: scope == .club ? copy.reactionsClubEmptyBody : copy.reactionsYoursEmptyBody,
                glyph: "face.smiling",
                accent: .amber
            ) { EmptyView() }
        }
    }

    private func privacyLabel(_ filter: ReactionsPrivacyFilter) -> String {
        switch filter {
        case .all: copy.reactionsFilterAll
        case .shared: copy.reactionsFilterShared
        case .private: copy.reactionsFilterPrivate
        }
    }

    private func privacySymbol(_ filter: ReactionsPrivacyFilter) -> String {
        switch filter {
        case .all: "line.3.horizontal.decrease.circle"
        case .shared: "globe"
        case .private: "lock.fill"
        }
    }

    private func selectScope(_ value: ReactionsScope) {
        guard value != scope else { return }
        if value == .club, !route.hasClubScope {
            switch clubOptions.count {
            case 0: return
            case 1:
                selectedClub = clubOptions[0]
                clubSnapshot = nil
                clubAnnotations = []
                clubPageReactions = []
                scope = .club
                expandedGroups.removeAll()
                Task { await loadClub(option: clubOptions[0]) }
            default:
                isShowingClubPicker = true
            }
        } else {
            scope = value
            exactPage = nil
            expandedGroups.removeAll()
        }
    }

    private func toggle(_ section: ReactionsFeedSection) {
        if expandedGroups.contains(section.id) {
            expandedGroups.remove(section.id)
        } else {
            expandedGroups.insert(section.id)
        }
    }

    private func beginAudienceEdit(_ row: ReactionProjection) {
        guard route.userBookID != nil else { return }
        let annotationID = row.annotationID
        audiencePageReaction = nil
        audienceAnnotationID = annotationID
        audienceInitialSelection = row.audience ?? .private
        isShowingAudiencePicker = true
        isLoadingAudienceOptions = true
        Task { @MainActor in
            if let sourceBook = entry?.book ?? book {
                clubOptions = await store.annotationAudienceOptions(for: sourceBook)
            } else {
                clubOptions = []
            }
            isLoadingAudienceOptions = false
        }
    }

    private func beginPageReactionAudienceEdit(_ reaction: APIPageReaction) {
        guard route.userBookID != nil else { return }
        audiencePageReaction = reaction
        audienceAnnotationID = nil
        let initialVisibility: UserBookAnnotationVisibility
        switch reaction.visibility {
        case .allClubs: initialVisibility = .allClubs
        case .private: initialVisibility = .private
        case .club: initialVisibility = .club
        }
        audienceInitialSelection = UserBookAnnotationAudience(
            visibility: initialVisibility,
            clubBookIDs: reaction.clubBookIds
        )
        isShowingAudiencePicker = true
        isLoadingAudienceOptions = true
        Task { @MainActor in
            if let sourceBook = entry?.book ?? book {
                clubOptions = await store.annotationAudienceOptions(for: sourceBook)
            } else {
                clubOptions = []
            }
            isLoadingAudienceOptions = false
        }
    }

    private func beginDelete(_ row: ReactionProjection) {
        pendingDelete = row
        isConfirmingDelete = true
    }

    private func deletePageReaction(_ reaction: APIPageReaction) {
        let ownsClubReaction = scope == .club
            && clubSnapshot?.club.viewerMembership?.id != nil
            && reaction.author?.membershipId == clubSnapshot?.club.viewerMembership?.id
        guard !isWorking, (route.userBookID != nil || ownsClubReaction) else { return }
        pendingPageReactionDelete = reaction
        isConfirmingPageReactionDelete = true
    }

    private func confirmPageReactionDelete(_ reaction: APIPageReaction) {
        let ownsClubReaction = scope == .club
            && clubSnapshot?.club.viewerMembership?.id != nil
            && reaction.author?.membershipId == clubSnapshot?.club.viewerMembership?.id
        guard !isWorking, (route.userBookID != nil || ownsClubReaction) else { return }
        isWorking = true
        Task { @MainActor in
            do {
                let owner: (userBookID: String, reaction: APIPageReaction)?
                if let userBookID = route.userBookID {
                    owner = (userBookID, reaction)
                } else {
                    owner = try await resolveOwnedPageReaction(reaction)
                }
                guard let owner else { throw BookNoteDeletionError.unavailable }
                try await store.deletePageReaction(owner.reaction, for: owner.userBookID)
                ownerLoadGeneration += 1
                pageReactions.removeAll { $0.reactionId == owner.reaction.reactionId }
                clubLoadGeneration += 1
                clubPageReactions.removeAll { $0.reactionId == owner.reaction.reactionId }
                if scope == .club || route.hasClubScope {
                    Task { await loadClub() }
                }
                isWorking = false
                toasts.show(copy.reactionsDeleted)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsDeleteFailed)
                toasts.show(copy.reactionsDeleteFailed, isError: true)
            }
        }
    }

    private func delete(_ row: ReactionProjection) async {
        guard let userBookID = route.userBookID else { return }
        isWorking = true
        do {
            _ = try await store.deleteReaction(annotationID: row.annotationID, for: userBookID)
            suppressedAnnotationIDs.insert(row.annotationID)
            isWorking = false
            toasts.show(copy.reactionsDeleted)
        } catch {
            isWorking = false
            loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsDeleteFailed)
            toasts.show(copy.reactionsDeleteFailed)
        }
    }

    private func hide(_ row: ReactionProjection) {
        guard let userBookID = route.userBookID,
              let clubBookID = activeClubBookID else { return }
        isWorking = true
        Task { @MainActor in
            do {
                _ = try await store.hideReactionFromClub(
                    annotationID: row.annotationID,
                    clubBookID: clubBookID,
                    for: userBookID
                )
                suppressedClubReactionIDs.insert(clubReactionSuppressionKey(for: row.annotationID, clubBookID: clubBookID))
                isWorking = false
                toasts.show(copy.reactionsHidden)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsHideFailed)
                toasts.show(copy.reactionsHideFailed)
            }
        }
    }

    private func hidePageReaction(_ reaction: APIPageReaction) {
        guard scope == .club,
              activeClubID != nil,
              let clubBookID = activeClubBookID,
              let viewerMembershipID = clubSnapshot?.club.viewerMembership?.id,
              reaction.author?.membershipId == viewerMembershipID,
              !isWorking else { return }
        isWorking = true
        Task { @MainActor in
            do {
                // Club projections intentionally omit owner audience IDs. Resolve the
                // viewer's private UserBook projection first so a public `club` row can
                // never be used as the source for a destructive audience mutation.
                guard let (ownerUserBookID, ownedReaction) = try await resolveOwnedPageReaction(reaction) else {
                    throw BookNoteDeletionError.unavailable
                }
                let eligibleIDs: [String]
                if ownedReaction.visibility == .allClubs {
                    guard let sourceBook = book else { throw BookNoteDeletionError.unavailable }
                    // all_clubs needs a fresh eligibility projection to preserve every
                    // other ClubBook. Never fall back to stale/partial picker options
                    // and accidentally privatize a reaction.
                    eligibleIDs = try await store.pageReactionAudienceOptions(for: sourceBook).map(\.clubBookID)
                    guard !eligibleIDs.isEmpty else { throw BookNoteDeletionError.unavailable }
                } else {
                    eligibleIDs = []
                }
                guard let audience = pageReactionAudienceAfterHidingFromClub(
                    ownedReaction,
                    clubBookID: clubBookID,
                    eligibleClubBookIDs: eligibleIDs
                ) else {
                    throw BookNoteDeletionError.unavailable
                }
                let updated = try await store.updatePageReaction(
                    ownedReaction,
                    visibility: audience.visibility,
                    clubBookIDs: audience.clubBookIDs,
                    for: ownerUserBookID
                )
                ownerLoadGeneration += 1
                if ownerUserBookID == route.userBookID {
                    pageReactions = pageReactions.map {
                        $0.reactionId == ownedReaction.reactionId ? updated : $0
                    }
                } else {
                    pageReactions.append(updated)
                }
                // Invalidate any feed request that began before the accepted audience
                // mutation, then remove the current projection immediately. The
                // authoritative reload below reconciles the server's final projection.
                invalidateClubPageReactionFeed(after: updated)
                isWorking = false
                toasts.show(copy.reactionsHidden)
            } catch {
                isWorking = false
                loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsHideFailed)
                toasts.show(copy.reactionsHideFailed, isError: true)
            }
        }
    }

    private func resolveOwnedPageReaction(
        _ publicReaction: APIPageReaction
    ) async throws -> (userBookID: String, reaction: APIPageReaction)? {
        var ownerUserBookID = route.userBookID
        if ownerUserBookID == nil, let sourceBook = book {
            ownerUserBookID = store.books.first {
                $0.book.id == sourceBook.id || (
                    $0.book.externalId != nil && $0.book.externalId == sourceBook.externalId
                )
            }?.id
        }
        if ownerUserBookID == nil {
            _ = await store.reload()
            if let sourceBook = book {
                ownerUserBookID = store.books.first {
                    $0.book.id == sourceBook.id || (
                        $0.book.externalId != nil && $0.book.externalId == sourceBook.externalId
                    )
                }?.id
            }
        }
        guard let ownerUserBookID else { return nil }
        let ownerReactions = try await store.listPageReactions(for: ownerUserBookID)
        guard let ownedReaction = ownerReactions.first(where: {
            $0.reactionId == publicReaction.reactionId
                && $0.bookPage == publicReaction.bookPage
        }) else {
            return nil
        }
        return (ownerUserBookID, ownedReaction)
    }

    private func invalidateClubPageReactionFeed(after reaction: APIPageReaction) {
        // A personal-only route can still switch into a selected ClubBook from
        // the scope picker. Invalidate that active projection as well as routes
        // that arrived with an embedded club context.
        guard activeClubID != nil, activeClubBookID != nil else { return }
        clubLoadGeneration += 1
        if let clubBookID = activeClubBookID {
            let remainsVisible: Bool
            switch reaction.visibility {
            case .allClubs: remainsVisible = true
            case .club: remainsVisible = reaction.clubBookIds.contains(clubBookID)
            case .private: remainsVisible = false
            }
            if !remainsVisible {
                clubPageReactions.removeAll { $0.reactionId == reaction.reactionId }
            }
        }
        Task { await loadClub() }
    }

    private func clubReactionSuppressionKey(for annotationID: String, clubBookID: String? = nil) -> String {
        "\(clubBookID ?? activeClubBookID ?? ""):\(annotationID)"
    }

    private func report(_ row: ReactionProjection) {
        guard row.viewerIdentityKnown,
              let annotation = clubAnnotations.first(where: { $0.annotationId == row.annotationID }),
              !row.isViewer else { return }
        reportAnnotation = annotation
        isShowingReport = true
    }

    private func load(loadInitialClubData: Bool = true) async {
        let initialClubID = activeClubID
        let initialClubBookID = activeClubBookID
        let initialClubLoadGeneration = clubLoadGeneration
        if route.userBookID != nil {
            ownerLoadGeneration += 1
        }
        let ownerRequestGeneration = ownerLoadGeneration
        isLoading = true
        defer {
            let ownerRequestIsCurrent = route.userBookID == nil || ownerRequestGeneration == ownerLoadGeneration
            let clubRequestIsCurrent = initialClubID == nil
                || (initialClubID == activeClubID
                    && initialClubBookID == activeClubBookID
                    && initialClubLoadGeneration == clubLoadGeneration)
            if ownerRequestIsCurrent && clubRequestIsCurrent {
                isLoading = false
            }
        }
        loadError = nil
        ownerActionsLoadFailed = false
        pageReactionsLoadFailed = false
        ownerPageReactionsLoaded = false
        var personalLoadError: String?

        await store.loadIfNeeded()
        if let userBookID = route.userBookID {
            do {
                try await store.loadBookDetails(id: userBookID)
            } catch is CancellationError {
                return
            } catch {
                // A stale or unavailable personal projection must not prevent the
                // Club scope from loading on a route that carries both contexts.
                if ownerRequestGeneration == ownerLoadGeneration, loadInitialClubData {
                    ownerActionsLoadFailed = true
                }
                if ownerRequestGeneration == ownerLoadGeneration {
                    personalLoadError = localizedAPIErrorMessage(
                        for: error,
                        copy: copy,
                        fallback: copy.reactionsLoadFailed
                    )
                }
            }
            do {
                let loadedPageReactions = try await store.listPageReactions(for: userBookID)
                guard ownerRequestGeneration == ownerLoadGeneration,
                      !Task.isCancelled,
                      route.userBookID == userBookID else { return }
                pageReactions = loadedPageReactions
                ownerPageReactionsLoaded = true
            } catch is CancellationError {
                return
            } catch {
                if ownerRequestGeneration == ownerLoadGeneration {
                    pageReactionsLoadFailed = true
                    if personalLoadError == nil {
                        personalLoadError = localizedAPIErrorMessage(
                            for: error,
                            copy: copy,
                            fallback: copy.reactionsLoadFailed
                        )
                    }
                }
            }
        }
        if let personalBook = entry?.book {
            clubOptions = await store.annotationAudienceOptions(for: personalBook)
        }
        if loadInitialClubData, route.hasClubScope || selectedClub != nil {
            await loadClub()
        }
        if scope == .yours, loadError == nil, route.userBookID == nil || ownerRequestGeneration == ownerLoadGeneration {
            loadError = personalLoadError
        }
    }

    private func loadClub(option: ClubBookAudienceOption? = nil) async {
        let clubID = option?.clubID ?? activeClubID
        let clubBookID = option?.clubBookID ?? activeClubBookID
        guard let clubID, let clubBookID else { return }
        clubLoadGeneration += 1
        let requestGeneration = clubLoadGeneration
        isLoading = true
        do {
            let snapshot = try await service.fetchSnapshot(for: clubID)
            guard requestGeneration == clubLoadGeneration,
                  !Task.isCancelled,
                  clubID == activeClubID,
                  clubBookID == activeClubBookID else { return }
            // Publish the fetched snapshot before the annotation request. This makes a
            // deleted or edition-mismatched ClubBook visible to the context gate even
            // when its annotations endpoint fails with 404.
            clubSnapshot = snapshot
            guard let clubBook = snapshot.books.first(where: { $0.id == clubBookID }),
                  reactionClubBookMatchesPersonalEdition(clubBook, personalBook: entry?.book) else {
                clubAnnotations = []
                loadError = copy.reactionsLoadFailed
                isLoading = false
                return
            }
            let annotations = try await service.listClubBookAnnotations(clubID: clubID, clubBookID: clubBookID)
            guard requestGeneration == clubLoadGeneration,
                  !Task.isCancelled,
                  clubID == activeClubID,
                  clubBookID == activeClubBookID else { return }
            clubAnnotations = annotations
            let pageReactions = try await service.listClubBookReactions(clubID: clubID, clubBookID: clubBookID)
            guard requestGeneration == clubLoadGeneration,
                  !Task.isCancelled,
                  clubID == activeClubID,
                  clubBookID == activeClubBookID else { return }
            clubPageReactions = pageReactions
            loadError = nil
            isLoading = false
        } catch is CancellationError {
            if requestGeneration == clubLoadGeneration { isLoading = false }
            return
        } catch {
            guard requestGeneration == clubLoadGeneration,
                  clubID == activeClubID,
                  clubBookID == activeClubBookID else { return }
            isLoading = false
            loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsLoadFailed)
        }
    }
}

private struct ReactionSparkleBurst: View {
    let trigger: Int

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var isVisible = false

    var body: some View {
        Group {
            if !reduceMotion {
                BadgeAwardSparkles(isVisible: isVisible)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .task(id: "\(trigger)-\(reduceMotion)-\(scenePhase)") {
            guard trigger > 0, !reduceMotion, scenePhase == .active else {
                settle()
                return
            }

            settle()
            try? await Task.sleep(
                for: .milliseconds(Int64(BookclubMotion.badgeAwardSparklesDelay * 1_000))
            )
            guard !Task.isCancelled, scenePhase == .active else {
                settle()
                return
            }
            withAnimation(BookclubMotion.badgeAwardSparkles) {
                isVisible = true
            }
            try? await Task.sleep(for: .seconds(BookclubMotion.durationBurst))
            guard !Task.isCancelled, scenePhase == .active else {
                settle()
                return
            }
            settle()
        }
        .onChange(of: reduceMotion) { _, reduced in
            if reduced { settle() }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase != .active { settle() }
        }
    }

    private func settle() {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            isVisible = false
        }
    }
}

/// The frame clock is kept separate from UIKit so tests can prove that an uneven GIF
/// advances according to its source delays rather than UIImageView's uniform timing.
struct PageReactionGIFFrameTimeline: Sendable, Equatable {
    let durations: [TimeInterval]

    init(durations: [TimeInterval]) {
        self.durations = durations.map { max(0.02, min($0, 10)) }
    }

    var totalDuration: TimeInterval { max(durations.reduce(0, +), 0.02) }

    func frameIndex(at elapsed: TimeInterval) -> Int {
        guard durations.count > 1 else { return 0 }
        let time = elapsed.truncatingRemainder(dividingBy: totalDuration)
        var elapsedFrame: TimeInterval = 0
        for (index, duration) in durations.enumerated() {
            elapsedFrame += duration
            if time < elapsedFrame { return index }
        }
        return durations.count - 1
    }
}

/// UIKit is used for managed GIFs because SwiftUI's `Image` does not advance an
/// `UIImage.animatedImage` frame sequence. A display-link adapter preserves each source
/// frame delay, bounds decoded thumbnails, and stops when SwiftUI removes the view.
private struct PageReactionMediaView: UIViewRepresentable {
    let data: Data
    let animated: Bool

    func sizeThatFits(_ proposal: ProposedViewSize, uiView: UIImageView, context: Context) -> CGSize? {
        let image = uiView.image ?? context.coordinator.frames.first
        let aspectRatio = image.map { max($0.size.width, 1) / max($0.size.height, 1) } ?? 1
        let proposedWidth = proposal.width ?? 240
        let width = min(max(proposedWidth, 1), 320)
        let height = min(width / aspectRatio, 220)
        return CGSize(width: width, height: max(height, 80))
    }

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> UIImageView {
        let imageView = UIImageView()
        imageView.contentMode = .scaleAspectFit
        imageView.clipsToBounds = true
        imageView.setContentHuggingPriority(.defaultLow, for: .horizontal)
        imageView.setContentCompressionResistancePriority(.defaultLow, for: .horizontal)
        context.coordinator.configure(imageView, data: data, animated: animated)
        return imageView
    }

    func updateUIView(_ imageView: UIImageView, context: Context) {
        context.coordinator.configure(imageView, data: data, animated: animated)
    }

    static func dismantleUIView(_ imageView: UIImageView, coordinator: Coordinator) {
        coordinator.stop()
    }

    @MainActor
    final class Coordinator: NSObject {
        private weak var imageView: UIImageView?
        fileprivate private(set) var frames: [UIImage] = []
        private var timeline = PageReactionGIFFrameTimeline(durations: [0.1])
        private var displayLink: CADisplayLink?
        private var startTime: CFTimeInterval = 0
        private var configuredData = Data()
        private var configuredAnimated = false

        func configure(_ imageView: UIImageView, data: Data, animated: Bool) {
            if configuredData == data, configuredAnimated == animated, self.imageView === imageView {
                return
            }
            stop()
            self.imageView = imageView
            configuredData = data
            configuredAnimated = animated
            imageView.image = nil
            frames = []
            guard animated,
                  let source = CGImageSourceCreateWithData(data as CFData, nil),
                  CGImageSourceGetCount(source) > 1 else {
                imageView.image = UIImage(data: data)
                return
            }

            let options: [CFString: Any] = [
                kCGImageSourceCreateThumbnailFromImageAlways: true,
                kCGImageSourceThumbnailMaxPixelSize: 640,
                kCGImageSourceCreateThumbnailWithTransform: true
            ]
            let frameCount = CGImageSourceGetCount(source)
            // Decode at most sixteen thumbnails (roughly 26 MB at 640² RGBA). For
            // longer GIFs, sample across the complete cycle and aggregate skipped
            // frame delays so playback never silently truncates at the first segment.
            let sampleCount = min(frameCount, 16)
            var delays: [TimeInterval] = []
            for sample in 0..<sampleCount {
                let start = sample * frameCount / sampleCount
                let end = max(start + 1, (sample + 1) * frameCount / sampleCount)
                guard let cgImage = CGImageSourceCreateThumbnailAtIndex(source, start, options as CFDictionary) else { continue }
                frames.append(UIImage(cgImage: cgImage))
                var delay: TimeInterval = 0
                for index in start..<min(end, frameCount) {
                    delay += gifFrameDelay(source, index: index)
                }
                delays.append(delay)
            }
            guard frames.count > 1, delays.count == frames.count else {
                imageView.image = frames.first ?? UIImage(data: data)
                frames = []
                return
            }
            timeline = PageReactionGIFFrameTimeline(durations: delays)
            imageView.image = frames[0]
            startTime = CACurrentMediaTime()
            let link = CADisplayLink(target: self, selector: #selector(tick(_:)))
            link.add(to: .main, forMode: .common)
            displayLink = link
        }

        private func gifFrameDelay(_ source: CGImageSource, index: Int) -> TimeInterval {
            let properties = CGImageSourceCopyPropertiesAtIndex(source, index, nil) as? [CFString: Any]
            let gif = properties?[kCGImagePropertyGIFDictionary] as? [CFString: Any]
            return (gif?[kCGImagePropertyGIFUnclampedDelayTime] as? NSNumber)?.doubleValue
                ?? (gif?[kCGImagePropertyGIFDelayTime] as? NSNumber)?.doubleValue
                ?? 0.1
        }

        func stop() {
            displayLink?.invalidate()
            displayLink = nil
        }

        @objc private func tick(_ link: CADisplayLink) {
            guard let imageView, !frames.isEmpty else { return }
            imageView.image = frames[timeline.frameIndex(at: CACurrentMediaTime() - startTime)]
        }

    }
}

private struct PageReactionRowView: View {
    let reaction: APIPageReaction
    let copy: BookclubCopy
    let scope: ReactionsScope
    let isViewer: Bool
    let viewerName: String?
    let viewerImage: String?
    let canMutateViewer: Bool
    let loadMedia: ((APIPageReaction) async throws -> Data)?
    let onDelete: () -> Void
    let onAudience: (() -> Void)?
    let onHide: (() -> Void)?
    let onReport: (() -> Void)?
    @State private var mediaData: Data?
    @State private var mediaLoadFailed = false
    @State private var isShowingOwnerActions = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var author: String {
        if scope == .club && reaction.profileRestricted {
            return copy.clubMemberRestrictedFallback
        }
        if isViewer || scope == .yours {
            return copy.reactionsYou
        }
        if reaction.author?.profile == nil {
            return copy.clubMemberRestrictedFallback
        }
        return reaction.author?.profile?.displayName ?? copy.clubMemberFallback
    }

    private var isOwned: Bool { scope == .yours || isViewer }
    private var canManage: Bool { canMutateViewer && isOwned }
    private var canOpenOwnerActions: Bool {
        canManage && reaction.content != nil && !reaction.contentRestricted && (scope == .yours || !reaction.profileRestricted)
    }

    private var memberIdentityName: String {
        if scope == .club {
            if reaction.profileRestricted {
                return author
            }
            if let projectedName = reaction.author?.profile?.displayName,
               !projectedName.isEmpty {
                return projectedName
            }
            if isViewer {
                return viewerName ?? author
            }
            return author
        }
        return viewerName ?? author
    }

    private var accent: BookclubAccent { BookclubAccent.forKey(memberIdentityName) }

    private var pageAccessibility: String {
        if let end = reaction.bookPageEnd {
            return copy.reactionsPageRange(reaction.bookPage, end)
        }
        return copy.reactionsPage(reaction.bookPage)
    }

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.zero) {
            if isOwned { Spacer(minLength: BookclubSpace.zero) }
            VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.s1) {
                if isOwned {
                    ownerStrip
                } else {
                    otherAuthorStrip
                }
                HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                    if isOwned { Spacer(minLength: BookclubSpace.zero) }
                    VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.micro) {
                        contentView
                    }
                    .frame(maxWidth: BookclubSpace.s6 * 12, alignment: isOwned ? .trailing : .leading)
                }
            }
            .padding(BookclubReactionsPageMetric.messageCardInset)
            .frame(maxWidth: BookclubSpace.s6 * 12, alignment: isOwned ? .trailing : .leading)
            .background(accent.messageFill)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.reactionMessage, style: .continuous))
        }
        .frame(maxWidth: .infinity, alignment: isOwned ? .trailing : .leading)
        .padding(.vertical, BookclubSpace.s1)
        .accessibilityElement(children: .combine)
        .contentShape(Rectangle())
        .onTapGesture {
            guard canOpenOwnerActions else { return }
            isShowingOwnerActions = true
        }
        .accessibilityLabel("\(author), \(pageAccessibility)")
        .accessibilityActions {
            if canOpenOwnerActions {
                Button(copy.reactionsMoreActions) { isShowingOwnerActions = true }
            }
        }
        .confirmationDialog(
            copy.reactionsMoreActions,
            isPresented: $isShowingOwnerActions,
            titleVisibility: .visible
        ) {
            if let onAudience {
                Button(copy.reactionsChangePrivacy, action: onAudience)
            }
            if scope == .club, let onHide {
                Button(copy.reactionsHide, action: onHide)
            }
            Button(copy.reactionsDeleteAction, role: .destructive, action: onDelete)
            Button(copy.bookCancel, role: .cancel) { }
        }
        .task(id: reaction.reactionId) {
            guard isMedia, let loadMedia else { return }
            do {
                mediaData = try await loadMedia(reaction)
            } catch is CancellationError {
                return
            } catch {
                mediaLoadFailed = true
            }
        }
    }

    private var ownerStrip: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Spacer(minLength: BookclubSpace.zero)
            Text(author)
                .bookclubText(.labelBold)
                .foregroundStyle(accent.ink)
                .fixedSize(horizontal: false, vertical: true)
            BookclubAvatar(
                remoteImage: reaction.profileRestricted ? nil : (isOwned ? (viewerImage?.bookclubImage ?? reaction.author?.profile?.image?.bookclubImage) : reaction.author?.profile?.image?.bookclubImage),
                remoteURL: reaction.profileRestricted ? nil : (isOwned ? (viewerImage?.bookclubImageURL ?? reaction.author?.profile?.image?.bookclubImageURL) : reaction.author?.profile?.image?.bookclubImageURL),
                name: memberIdentityName,
                size: BookclubSpace.avatarDefault
            )
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
    }

    private var otherAuthorStrip: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            BookclubAvatar(
                remoteImage: reaction.profileRestricted ? nil : reaction.author?.profile?.image?.bookclubImage,
                remoteURL: reaction.profileRestricted ? nil : reaction.author?.profile?.image?.bookclubImageURL,
                name: memberIdentityName,
                size: BookclubSpace.avatarDefault
            )
            Text(author)
                .bookclubText(.labelBold)
                .foregroundStyle(accent.ink)
                .frame(maxWidth: .infinity, alignment: .leading)
            if let onReport {
                Button(action: onReport) {
                    Image(systemName: "flag")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(accent.ink)
                        .frame(width: BookclubReactionsPageMetric.rowActionPaint, height: BookclubReactionsPageMetric.rowActionPaint)
                        .frame(width: BookclubReactionsPageMetric.rowActionBox, height: BookclubReactionsPageMetric.rowActionBox)
                }
                .buttonStyle(BookclubPressStyle(scale: 0.9))
                .accessibilityLabel(copy.reactionsReport)
            }
        }
    }

    private var isMedia: Bool {
        if case .image = reaction.content { return true }
        if case .gif = reaction.content { return true }
        return false
    }

    @ViewBuilder
    private var contentView: some View {
        switch reaction.content {
        case let .text(text):
            Text(text)
                .bookclubText(.bodyLg)
                .foregroundStyle(accent.ink)
                .multilineTextAlignment(isOwned ? .trailing : .leading)
        case let .emoji(emoji):
            Text(emoji)
                .font(.system(size: BookclubIcon.lg))
                .accessibilityLabel(copy.reactionsEmojiContent)
        case let .image(_, altText, caption):
            mediaContent(altText: altText, caption: caption, animated: false)
        case let .gif(_, altText, caption):
            mediaContent(altText: altText, caption: caption, animated: !reduceMotion)
        case nil:
            Text(copy.reactionsContentRestricted)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(isOwned ? .trailing : .leading)
        }
    }

    @ViewBuilder
    private func mediaContent(altText: String, caption: String?, animated: Bool) -> some View {
        VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.s1) {
            if let mediaData {
                PageReactionMediaView(data: mediaData, animated: animated)
                    .frame(maxWidth: .infinity, minHeight: 80, maxHeight: BookclubSpace.s6 * 8, alignment: isOwned ? .trailing : .leading)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                    .accessibilityLabel(altText)
            } else if mediaLoadFailed {
                Label(altText, systemImage: "photo.badge.exclamationmark")
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            } else {
                BookclubSkeletonLine(.bodyLg, width: BookclubSpace.s6 * 3)
                    .accessibilityLabel(copy.reactionsMediaLoading)
            }
            if let caption, !caption.isEmpty {
                Text(caption)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(accent.ink)
                    .multilineTextAlignment(isOwned ? .trailing : .leading)
            }
        }
    }

}

private struct ReactionsFeedView: View {
    let sections: [ReactionsFeedSection]
    let copy: BookclubCopy
    let scope: ReactionsScope
    let expandedGroups: Set<String>
    let loadMedia: ((APIPageReaction) async throws -> Data)?
    let onToggleSection: (ReactionsFeedSection) -> Void
    let onAudienceLegacy: (ReactionProjection) -> Void
    let onDeleteLegacy: (ReactionProjection) -> Void
    let onHideLegacy: (ReactionProjection) -> Void
    let onReportLegacy: (ReactionProjection) -> Void
    let onDeletePageReaction: (APIPageReaction) -> Void
    let onAudiencePageReaction: (APIPageReaction) -> Void
    let onHidePageReaction: (APIPageReaction) -> Void
    let onReportPageReaction: (APIPageReaction) -> Void
    let viewerMembershipID: String?
    let viewerName: String?
    let viewerImage: String?
    let canMutateViewer: Bool
    let canMutatePageReaction: Bool

    var body: some View {
        LazyVStack(alignment: .leading, spacing: BookclubSpace.zero) {
            ForEach(sections) { section in
                let isExpanded = expandedGroups.contains(section.id)
                let visibleRows = reactionFeedSectionRows(section, isExpanded: isExpanded)
                VStack(alignment: .leading, spacing: BookclubSpace.zero) {
                    Rectangle()
                        .fill(BookclubColor.outlineVariant)
                        .frame(height: BookclubRadius.hairline)
                    Button { onToggleSection(section) } label: {
                        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                            VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                                Text(sectionTitle(section))
                                    .bookclubText(.headlineLg)
                                    .foregroundStyle(BookclubColor.onSurface)
                                    .fixedSize(horizontal: false, vertical: true)
                                Text(copy.reactionsCount(section.count))
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            Image(systemName: isExpanded ? "chevron.up" : "chevron.down")
                                .bookclubIcon(BookclubIcon.md)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .frame(width: BookclubReactionsPageMetric.rowActionBox, height: BookclubReactionsPageMetric.rowActionBox)
                        }
                        .padding(.vertical, BookclubSpace.stackSm)
                    }
                    .buttonStyle(BookclubPressStyle())
                    .frame(minHeight: BookclubReactionsPageMetric.groupHeaderMinHeight)
                    .accessibilityLabel(sectionTitle(section))
                    .accessibilityValue(copy.reactionsGroupAccessibility(section.count, isExpanded: isExpanded))
                    .accessibilityAddTraits(.isHeader)

                    Rectangle()
                        .fill(BookclubColor.outlineVariant)
                        .frame(height: BookclubRadius.hairline)

                    if isExpanded {
                        ForEach(visibleRows.legacyRows) { row in
                            ReactionsRowView(
                                row: row,
                                scope: scope,
                                copy: copy,
                                onAudience: { onAudienceLegacy(row) },
                                onDelete: { onDeleteLegacy(row) },
                                onHide: { onHideLegacy(row) },
                                onReport: { onReportLegacy(row) },
                                canMutateViewer: canMutateViewer,
                                viewerName: viewerName,
                                viewerImage: viewerImage
                            )
                        }
                        ForEach(visibleRows.pageRows, id: \.reactionId) { reaction in
                            let isViewer = scope == .club &&
                                viewerMembershipID != nil &&
                                reaction.author?.membershipId == viewerMembershipID
                            PageReactionRowView(
                                reaction: reaction,
                                copy: copy,
                                scope: scope,
                                isViewer: isViewer,
                                viewerName: viewerName,
                                viewerImage: viewerImage,
                                canMutateViewer: scope == .yours ? canMutateViewer : canMutatePageReaction,
                                loadMedia: loadMedia,
                                onDelete: { onDeletePageReaction(reaction) },
                                onAudience: scope == .yours && canMutateViewer ? { onAudiencePageReaction(reaction) } : nil,
                                onHide: scope == .club && isViewer ? { onHidePageReaction(reaction) } : nil,
                                onReport: scope == .club &&
                                    viewerMembershipID != nil &&
                                    reaction.author?.membershipId != nil &&
                                    !reaction.profileRestricted &&
                                    !reaction.contentRestricted &&
                                    reaction.content != nil &&
                                    !isViewer ? { onReportPageReaction(reaction) } : nil
                            )
                        }
                    }
                }
            }
        }
    }

    private func sectionTitle(_ section: ReactionsFeedSection) -> String {
        if let page = section.page {
            if let end = section.pageEnd { return copy.reactionsPageRange(page, end) }
            return copy.reactionsPage(page)
        }
        return copy.reactionsWholeBook
    }
}

/// Chooses the two-column utility row from the actual proposed content width. A regular
/// `ViewThatFits` measures Menu labels at their unconstrained intrinsic width and can therefore
/// incorrectly stack a 393pt phone; this layout keeps the 120pt minimum-column threshold while
/// allowing the same controls to reflow at narrow and accessibility sizes.
private struct ReactionsUtilityLayout: Layout {
    let forceStack: Bool
    let layoutDirection: LayoutDirection

    private var minimumRowWidth: CGFloat {
        BookclubReactionsPageMetric.minimumTextColumn * 2 + BookclubSpace.s6
    }

    func sizeThatFits(
        proposal: ProposedViewSize,
        subviews: Subviews,
        cache: inout ()
    ) -> CGSize {
        guard !subviews.isEmpty else { return .zero }
        let availableWidth = proposal.width ?? minimumRowWidth
        let stack = forceStack || availableWidth < minimumRowWidth

        if stack {
            let heights = subviews.map { $0.sizeThatFits(.init(width: availableWidth, height: nil)).height }
            return CGSize(
                width: availableWidth,
                height: heights.reduce(.zero, +) + BookclubSpace.stackSm * CGFloat(max(0, heights.count - 1))
            )
        }

        let columnWidth = max(.zero, (availableWidth - BookclubSpace.stackSm * CGFloat(subviews.count - 1)) / CGFloat(subviews.count))
        let heights = subviews.map { $0.sizeThatFits(.init(width: columnWidth, height: nil)).height }
        return CGSize(width: availableWidth, height: heights.max() ?? .zero)
    }

    func placeSubviews(
        in bounds: CGRect,
        proposal: ProposedViewSize,
        subviews: Subviews,
        cache: inout ()
    ) {
        guard !subviews.isEmpty else { return }
        let stack = forceStack || bounds.width < minimumRowWidth

        if stack {
            var y = bounds.minY
            for subview in subviews {
                let height = subview.sizeThatFits(.init(width: bounds.width, height: nil)).height
                subview.place(
                    at: CGPoint(x: bounds.minX, y: y),
                    anchor: .topLeading,
                    proposal: .init(width: bounds.width, height: height)
                )
                y += height + BookclubSpace.stackSm
            }
            return
        }

        let columnWidth = max(.zero, (bounds.width - BookclubSpace.stackSm * CGFloat(subviews.count - 1)) / CGFloat(subviews.count))
        let heights = subviews.map { $0.sizeThatFits(.init(width: columnWidth, height: nil)).height }
        for index in subviews.indices {
            let visualIndex = layoutDirection == .rightToLeft ? subviews.count - index - 1 : index
            let x = bounds.minX + CGFloat(visualIndex) * (columnWidth + BookclubSpace.stackSm)
            subviews[index].place(
                at: CGPoint(x: x, y: bounds.minY),
                anchor: .topLeading,
                proposal: .init(width: columnWidth, height: heights[index])
            )
        }
    }
}

private struct ReactionsRowView: View {
    let row: ReactionProjection
    let scope: ReactionsScope
    let copy: BookclubCopy
    let onAudience: () -> Void
    let onDelete: () -> Void
    let onHide: () -> Void
    let onReport: () -> Void
    let canMutateViewer: Bool
    let viewerName: String?
    let viewerImage: String?
    @State private var isShowingOwnerActions = false

    private var viewerCanMutate: Bool {
        guard canMutateViewer else { return false }
        guard scope == .club else { return true }
        return row.isViewer && row.viewerIdentityKnown && row.audience != nil
    }

    private var isOwned: Bool { scope == .yours || row.isViewer }
    private var canOpenOwnerActions: Bool {
        viewerCanMutate && isOwned && !row.profileRestricted && !row.notesRestricted
    }

    private var displayedAuthorName: String {
        guard scope == .club else { return copy.reactionsYou }
        if row.profileRestricted { return copy.clubMemberRestrictedFallback }
        if row.isViewer { return copy.reactionsYou }
        return row.authorName ?? copy.clubMemberFallback
    }

    private var memberIdentityName: String {
        if scope == .club {
            if row.profileRestricted {
                return displayedAuthorName
            }
            if let authorName = row.authorName, !authorName.isEmpty {
                return authorName
            }
            if row.isViewer {
                return viewerName ?? displayedAuthorName
            }
            return displayedAuthorName
        }
        return viewerName ?? displayedAuthorName
    }

    private var accent: BookclubAccent { BookclubAccent.forKey(memberIdentityName) }

    private var rowAccessibilityLabel: String {
        copy.reactionsRowAccessibilityLabel(
            author: displayedAuthorName,
            reaction: row.reaction.displayName(copy: copy),
            page: row.page.map(copy.reactionsPage) ?? copy.reactionsWholeBook
        )
    }

    private var rowAccessibilityValue: String {
        var values = [row.text?.isEmpty == false ? copy.reactionsCommentaryPresent : copy.reactionsCommentaryAbsent]
        if let audience = row.audience {
            values.append(audienceLabel(audience))
        }
        return values.joined(separator: ", ")
    }

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.zero) {
            if isOwned { Spacer(minLength: BookclubSpace.zero) }
            VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.s1) {
                authorStrip
                reactionBody()
            }
            .padding(BookclubReactionsPageMetric.messageCardInset)
            .frame(maxWidth: BookclubSpace.s6 * 12, alignment: isOwned ? .trailing : .leading)
            .background(accent.messageFill)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.reactionMessage, style: .continuous))
        }
        .frame(maxWidth: .infinity, alignment: isOwned ? .trailing : .leading)
        .padding(.vertical, BookclubSpace.s1)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(rowAccessibilityLabel)
        .accessibilityValue(rowAccessibilityValue)
        .contentShape(Rectangle())
        .onTapGesture {
            guard canOpenOwnerActions else { return }
            isShowingOwnerActions = true
        }
        .accessibilityActions {
            if canOpenOwnerActions {
                Button(copy.reactionsMoreActions) { isShowingOwnerActions = true }
            }
        }
        .confirmationDialog(
            copy.reactionsMoreActions,
            isPresented: $isShowingOwnerActions,
            titleVisibility: .visible
        ) {
            if row.audience != nil {
                Button(copy.reactionsChangePrivacy, action: onAudience)
            }
            if scope == .club, row.isViewer {
                Button(copy.reactionsHide, action: onHide)
            }
            Button(copy.reactionsDeleteAction, role: .destructive, action: onDelete)
            Button(copy.bookCancel, role: .cancel) { }
        }
        .accessibilityActions {
            if canOpenOwnerActions {
                Button(copy.reactionsMoreActions) { isShowingOwnerActions = true }
            } else if scope == .club, !row.isViewer, row.viewerIdentityKnown, row.membershipID != nil {
                Button(copy.reactionsReport, action: onReport)
            }
        }
    }

    @ViewBuilder
    private func reactionBody() -> some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            if isOwned { Spacer(minLength: BookclubSpace.zero) }
            HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                ReactionGlyph(kind: row.reaction)
                VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.micro) {
                    Text(row.reaction.displayName(copy: copy))
                        .bookclubText(.headlineSm)
                        .foregroundStyle(accent.ink)
                        .multilineTextAlignment(isOwned ? .trailing : .leading)
                        .fixedSize(horizontal: false, vertical: true)
                    if let text = row.text, !text.isEmpty {
                        Text(text)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(accent.ink)
                            .multilineTextAlignment(isOwned ? .trailing : .leading)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                .frame(minWidth: BookclubReactionsPageMetric.minimumTextColumn, maxWidth: .infinity, alignment: isOwned ? .trailing : .leading)
            }
        }
    }

    @ViewBuilder
    private var authorStrip: some View {
        if row.isViewer || scope == .yours {
            HStack(spacing: BookclubSpace.stackSm) {
                Spacer(minLength: BookclubSpace.zero)
                Text(displayedAuthorName)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(accent.ink)
                    .fixedSize(horizontal: false, vertical: true)
                    .multilineTextAlignment(.trailing)
                BookclubAvatar(
                    remoteImage: row.profileRestricted ? nil : (isOwned ? (viewerImage?.bookclubImage ?? row.authorImage?.bookclubImage) : row.authorImage?.bookclubImage),
                    remoteURL: row.profileRestricted ? nil : (isOwned ? (viewerImage?.bookclubImageURL ?? row.authorImage?.bookclubImageURL) : row.authorImage?.bookclubImageURL),
                    name: memberIdentityName,
                    size: BookclubSpace.avatarDefault
                )
            }
            .frame(maxWidth: .infinity, alignment: .trailing)
        } else {
            HStack(spacing: BookclubSpace.stackSm) {
                BookclubAvatar(
                    remoteImage: row.profileRestricted ? nil : row.authorImage?.bookclubImage,
                    remoteURL: row.profileRestricted ? nil : row.authorImage?.bookclubImageURL,
                    name: memberIdentityName,
                    size: BookclubSpace.avatarDefault
                )
                Text(displayedAuthorName)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(accent.ink)
                    .fixedSize(horizontal: false, vertical: true)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if row.viewerIdentityKnown && row.membershipID != nil {
                    Button(action: onReport) {
                        Image(systemName: "flag")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(accent.ink)
                            .frame(width: BookclubReactionsPageMetric.rowActionPaint, height: BookclubReactionsPageMetric.rowActionPaint)
                            .frame(width: BookclubReactionsPageMetric.rowActionBox, height: BookclubReactionsPageMetric.rowActionBox)
                    }
                    .buttonStyle(BookclubPressStyle(scale: 0.9))
                    .accessibilityLabel(copy.reactionsReport)
                }
            }
        }
    }

    private func audienceLabel(_ audience: UserBookAnnotationAudience) -> String {
        switch audience.visibility {
        case .allClubs: copy.bookNoteAudienceAllClubs
        case .private, .unknown: copy.bookNoteAudiencePrivate
        case .club: copy.bookNoteAudiencePerClub
        }
    }
}

private struct ReactionGlyph: View {
    let kind: ReactionKind

    private var markColor: Color {
        if case .unknown = kind { return BookclubColor.onSurfaceVariant }
        return kind.accent.ink
    }

    var body: some View {
        Image(systemName: kind.symbolName)
            .bookclubIcon(BookclubIcon.lg)
            .foregroundStyle(markColor)
            .frame(width: BookclubReactionsPageMetric.reactionGlyphMark, height: BookclubReactionsPageMetric.reactionGlyphMark)
            .frame(width: BookclubReactionsPageMetric.reactionGlyphBox, height: BookclubReactionsPageMetric.reactionGlyphBox)
            .accessibilityHidden(true)
    }
}

private struct ReactionsLoadingState: View {
    let copy: BookclubCopy
    let isClub: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.zero) {
            ForEach(0..<2, id: \.self) { _ in
                Rectangle().fill(BookclubColor.outlineVariant).frame(height: BookclubRadius.hairline)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineLg)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
                .frame(minHeight: BookclubReactionsPageMetric.groupHeaderMinHeight)
                ReactionsLoadingRow(isClub: isClub)
                ReactionsLoadingRow(isClub: isClub)
            }
        }
        .bookclubSkeleton(label: copy.reactionsLoading)
    }
}

private struct ReactionsLoadingRow: View {
    let isClub: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if isClub {
                HStack(spacing: BookclubSpace.stackSm) {
                    Circle()
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.avatarDefault, height: BookclubSpace.avatarDefault)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
            }
            HStack(spacing: BookclubSpace.stackSm) {
                Circle().fill(BookclubColor.surfaceContainerHigh).frame(width: BookclubReactionsPageMetric.reactionGlyphBox, height: BookclubReactionsPageMetric.reactionGlyphBox)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineSm)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .frame(minHeight: isClub ? BookclubReactionsPageMetric.clubRowMinHeight : BookclubReactionsPageMetric.yoursRowMinHeight)
    }
}

private struct ReactionsExactPageEmpty: View {
    let copy: BookclubCopy
    let page: Int
    let clear: () -> Void

    var body: some View {
        BookclubEmptyState(
            title: copy.reactionsEmptyTitle,
            message: copy.reactionsNoPage(page),
            glyph: "face.smiling",
            accent: .amber
        ) {
            ReactionsShowAllAction(copy: copy, action: clear)
        }
        .padding(.top, BookclubSpace.pageSection)
    }
}

private struct ReactionsShowAllAction: View {
    let copy: BookclubCopy
    let action: () -> Void

    var body: some View {
        Button(copy.reactionsShowAll, action: action)
            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
    }
}

private struct ReactionsJumpPageSheet: View {
    let copy: BookclubCopy
    let totalPages: Int
    let initialPage: Int?
    let onJump: (Int) -> Void
    let onShowAll: () -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var value = ""

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.stackMd) {
            Text(copy.reactionsJumpToPage)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            Text(copy.reactionsJumpBody(totalPages))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            TextField("", text: $value)
                .keyboardType(.numberPad)
                .textFieldStyle(.roundedBorder)
                .accessibilityLabel(copy.reactionsPagePlaceholder)
            HStack(spacing: BookclubSpace.stackSm) {
                Button(copy.bookCancel) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                Button(copy.reactionsJump) {
                    guard let page = Int(value), page >= 0, page <= totalPages else { return }
                    onJump(page)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .disabled(Int(value) == nil || Int(value)! < 0 || Int(value)! > totalPages)
            }
            if initialPage != nil {
                ReactionsShowAllAction(copy: copy) {
                    onShowAll()
                    dismiss()
                }
            }
        }
        .onAppear { value = initialPage.map(String.init) ?? "" }
    }
}

private struct ReactionsClubPicker: View {
    let copy: BookclubCopy
    let options: [ClubBookAudienceOption]
    let onSelect: (ClubBookAudienceOption) -> Void
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.stackMd) {
            Text(copy.reactionsChooseClub)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            ForEach(options) { option in
                Button { onSelect(option) } label: {
                    HStack {
                        Text(option.clubName).bookclubText(.bodyMd)
                        Spacer()
                        Image(systemName: "chevron.right").bookclubIcon(BookclubIcon.sm)
                    }
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(minHeight: BookclubSpace.controlHeight)
                }
                .buttonStyle(BookclubPressStyle())
            }
            Button(copy.bookCancel) { dismiss() }
                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
        }
    }
}

private struct ReactionsAudiencePicker: View {
    let copy: BookclubCopy
    let options: [ClubBookAudienceOption]
    let isLoading: Bool
    let isApplying: Bool
    let onApply: (UserBookAnnotationAudience) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var selection: UserBookAnnotationAudience

    init(
        copy: BookclubCopy,
        initialSelection: UserBookAnnotationAudience,
        options: [ClubBookAudienceOption],
        isLoading: Bool,
        isApplying: Bool,
        onApply: @escaping (UserBookAnnotationAudience) -> Void
    ) {
        self.copy = copy
        self.options = options
        self.isLoading = isLoading
        self.isApplying = isApplying
        self.onApply = onApply
        _selection = State(initialValue: initialSelection)
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.stackMd) {
            Text(copy.bookNoteAudienceTitle)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            audienceButton(.allClubs, label: copy.bookNoteAudienceAllClubs, icon: "globe")
            audienceButton(.private, label: copy.bookNoteAudiencePrivate, icon: "lock.fill")
            audienceButton(.club, label: copy.bookNoteAudiencePerClub, icon: "person.2.fill")

            if case .club = selection.visibility {
                if isLoading {
                    BookclubNotice(text: copy.bookNoteAudienceLoading, leading: .progress)
                } else if options.isEmpty {
                    BookclubNotice(text: copy.bookNoteAudienceNoClubs, isError: true)
                } else {
                    VStack(spacing: BookclubSpace.zero) {
                        ForEach(options) { option in
                            Toggle(isOn: Binding(
                                get: { selection.clubBookIDs.contains(option.clubBookID) },
                                set: { isOn in toggle(option, isOn: isOn) }
                            )) {
                                Text(option.clubName).bookclubText(.bodyMd)
                            }
                            .frame(minHeight: BookclubSpace.controlHeight)
                        }
                    }
                }
            }

            HStack(spacing: BookclubSpace.stackSm) {
                Button(copy.bookCancel) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                Button(copy.bookNoteAudienceDone) {
                    guard selection.isValid else { return }
                    onApply(selection)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, isLoading: isApplying))
                .disabled(isApplying || !selection.isValid || isLoading)
            }
        }
    }

    private func audienceButton(_ kind: UserBookAnnotationVisibility, label: String, icon: String) -> some View {
        Button {
            switch kind {
            case .allClubs: selection = .allClubs
            case .private: selection = .private
            case .club: selection = UserBookAnnotationAudience.perClubDraft(from: selection)
            case .unknown: break
            }
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: icon).bookclubIcon(BookclubIcon.md)
                Text(label).bookclubText(.bodyMd)
                Spacer()
                if selection.visibility == kind { Image(systemName: "checkmark").bookclubIcon(BookclubIcon.sm) }
            }
            .foregroundStyle(BookclubColor.onSurface)
            .frame(minHeight: BookclubSpace.controlHeight)
        }
        .buttonStyle(BookclubPressStyle())
    }

    private func toggle(_ option: ClubBookAudienceOption, isOn: Bool) {
        var IDs = Set(selection.clubBookIDs)
        if isOn { IDs.insert(option.clubBookID) } else { IDs.remove(option.clubBookID) }
        selection = .selectedClubs(Array(IDs))
    }

    private var perClub: UserBookAnnotationVisibility { .club }
}

enum PageReactionComposerStep: Int, CaseIterable, Hashable, Sendable {
    case audience, pages, compose, review
}

enum PageReactionComposerAudience: Hashable, Sendable {
    case onlyYou, everyone, personalized
}

enum PageReactionComposerMediaKind: Hashable, Sendable {
    case image, gif
}

/// Seeded state is used by the deterministic native view renders and keeps those renders
/// on the production composer instead of maintaining a second mock screen.
struct PageReactionComposerSeed: Sendable {
    var step: PageReactionComposerStep = .audience
    var audience: PageReactionComposerAudience = .onlyYou
    var selectedClubBookIDs: Set<String> = []
    var startPage = ""
    var text = ""
    var mediaData: Data?
    var mediaKind: PageReactionComposerMediaKind?
    var mediaMIME = ""
    var altText = ""

    init(
        step: PageReactionComposerStep = .audience,
        audience: PageReactionComposerAudience = .onlyYou,
        selectedClubBookIDs: Set<String> = [],
        startPage: String = "",
        text: String = "",
        mediaData: Data? = nil,
        mediaKind: PageReactionComposerMediaKind? = nil,
        mediaMIME: String = "",
        altText: String = ""
    ) {
        self.step = step
        self.audience = audience
        self.selectedClubBookIDs = selectedClubBookIDs
        self.startPage = startPage
        self.text = text
        self.mediaData = mediaData
        self.mediaKind = mediaKind
        self.mediaMIME = mediaMIME
        self.altText = altText
    }
}

/// Native, content-driven PageReaction composer. The order is intentionally fixed: audience,
/// page, content, then review/publish. Historical ranges remain readable in the feed, while new
/// creation always submits one page and omits `bookPageEnd`.
struct PageReactionComposerSheet: View {
  let copy: BookclubCopy
  let audienceOptions: [ClubBookAudienceOption]
    let audienceOptionsLoading: Bool
    let audienceOptionsLoaded: Bool
    let audienceOptionsError: String?
    let onRetryAudience: () -> Void
    let isSaving: Bool
    let errorMessage: String?
    let pageCount: Int
    let onPublish: (Int, PageReactionContent, PageReactionVisibility, [String]) -> Void

    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @State private var step: PageReactionComposerStep
    @State private var audience: PageReactionComposerAudience
    @State private var selectedClubBookIDs = Set<String>()
    @State private var startPage = ""
    @State private var text = ""
    @State private var mediaData: Data?
    @State private var mediaKind: PageReactionComposerMediaKind?
    @State private var mediaMIME = ""
    @State private var altText = ""
    @State private var photoItem: PhotosPickerItem?
    @State private var isImportingGIF = false
    @State private var isLoadingMedia = false
    @State private var mediaLoadGeneration = 0
    @State private var mediaError: String?
    @State private var didSubmit = false
    @State private var isShowingPersonalizedClubPicker = false
    @State private var personalizedClubPickerDetent: PresentationDetent = .large
    @State private var personalizedClubDraft = Set<String>()
    @FocusState private var focusedField: Field?

    private enum Field { case text, altText }
    private typealias Step = PageReactionComposerStep
    private typealias AudienceChoice = PageReactionComposerAudience
    private typealias MediaKind = PageReactionComposerMediaKind
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    init(
        copy: BookclubCopy,
        audienceOptions: [ClubBookAudienceOption],
        audienceOptionsLoading: Bool,
        audienceOptionsLoaded: Bool,
        audienceOptionsError: String?,
        onRetryAudience: @escaping () -> Void,
        isSaving: Bool,
        errorMessage: String?,
        pageCount: Int,
        seed: PageReactionComposerSeed = PageReactionComposerSeed(),
        onPublish: @escaping (Int, PageReactionContent, PageReactionVisibility, [String]) -> Void
    ) {
        self.copy = copy
        self.audienceOptions = audienceOptions
        self.audienceOptionsLoading = audienceOptionsLoading
        self.audienceOptionsLoaded = audienceOptionsLoaded
        self.audienceOptionsError = audienceOptionsError
        self.onRetryAudience = onRetryAudience
        self.isSaving = isSaving
        self.errorMessage = errorMessage
        self.pageCount = pageCount
        self.onPublish = onPublish
        _step = State(initialValue: seed.step)
        _audience = State(initialValue: seed.audience == .personalized && audienceOptionsLoaded && audienceOptions.isEmpty ? .onlyYou : seed.audience)
        _selectedClubBookIDs = State(initialValue: seed.selectedClubBookIDs)
        _startPage = State(initialValue: seed.startPage)
        _text = State(initialValue: seed.text)
        _mediaData = State(initialValue: seed.mediaData)
        _mediaKind = State(initialValue: seed.mediaKind)
        _mediaMIME = State(initialValue: seed.mediaMIME)
        _altText = State(initialValue: seed.altText)
    }

    private var parsedStartPage: Int? { Int(startPage.trimmingCharacters(in: .whitespacesAndNewlines)) }
    private func limitedToUnicodeScalars(_ value: String, limit: Int) -> String {
        var result = ""
        var count = 0
        for character in value {
            let scalarCount = character.unicodeScalars.count
            guard count + scalarCount <= limit else { break }
            result.append(character)
            count += scalarCount
        }
        return result
    }
    private func isSingleRGIEmoji(_ value: String) -> Bool {
        guard value.count == 1, let character = value.first else { return false }
        let scalars = character.unicodeScalars
        guard scalars.contains(where: { $0.properties.isEmoji }) else { return false }
        return scalars.count > 1 || scalars.first?.properties.isEmojiPresentation == true
    }

    private func normalizedPhoto(_ data: Data) -> (data: Data, mime: String, kind: MediaKind)? {
        let detectedMIME = detectedImageMIME(data)
        if detectedMIME == "image/gif" {
            return data.count <= 1_000_000 ? (data, "image/gif", .gif) : nil
        }
        if data.count <= 1_000_000,
           let detectedMIME,
           detectedMIME == "image/jpeg" || detectedMIME == "image/png" || detectedMIME == "image/webp" {
            return (data, detectedMIME, .image)
        }
        // The API accepts jpeg/png/webp/gif. PhotosPicker commonly supplies HEIC, so normalize
        // that valid image to JPEG instead of sending bytes with a misleading MIME type. Large
        // JPEG/PNG selections follow this path too, so the size limit is applied to the final
        // encoded payload rather than rejecting an otherwise usable camera photo up front.
        guard let image = UIImage(data: data),
              let jpeg = boundedJPEGData(image) else { return nil }
        return jpeg.count <= 1_000_000 ? (jpeg, "image/jpeg", .image) : nil
    }

    private func detectedImageMIME(_ data: Data) -> String? {
        if data.count >= 6 {
            let header = String(decoding: data.prefix(6), as: UTF8.self)
            if header == "GIF87a" || header == "GIF89a" { return "image/gif" }
        }
        if data.starts(with: [0xFF, 0xD8, 0xFF]) { return "image/jpeg" }
        if data.starts(with: [0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]) { return "image/png" }
        if data.count >= 12,
           String(decoding: data.prefix(4), as: UTF8.self) == "RIFF",
           String(decoding: data[8..<12], as: UTF8.self) == "WEBP" {
            return "image/webp"
        }
        return nil
    }

    private func boundedJPEGData(_ image: UIImage) -> Data? {
        var candidate = image
        let maximumDimension: CGFloat = 2048
        let largestSide = max(image.size.width, image.size.height)
        if largestSide > maximumDimension {
            let scale = maximumDimension / largestSide
            let size = CGSize(width: image.size.width * scale, height: image.size.height * scale)
            candidate = UIGraphicsImageRenderer(size: size).image { _ in
                image.draw(in: CGRect(origin: .zero, size: size))
            }
        }
        var quality: CGFloat = 0.82
        while quality >= 0.36 {
            if let data = candidate.jpegData(compressionQuality: quality), data.count <= 1_000_000 {
                return data
            }
            quality -= 0.08
        }
        return candidate.jpegData(compressionQuality: 0.30)
    }
    private var selectedVisibility: PageReactionVisibility {
        switch audience {
        case .onlyYou: .private
        case .everyone: .allClubs
        case .personalized: .club
        }
    }
    private var eligibleClubBookIDs: Set<String> { Set(audienceOptions.map(\.clubBookID)) }
    private var validSelectedClubBookIDs: Set<String> {
        selectedClubBookIDs.intersection(eligibleClubBookIDs)
    }
    private var selectedClubNames: String {
        audienceOptions
            .filter { validSelectedClubBookIDs.contains($0.clubBookID) }
            .map(\.clubName)
            .joined(separator: ", ")
    }
    private var selectedClubIDs: [String] {
        audience == .personalized ? validSelectedClubBookIDs.sorted() : []
    }
    private var audienceIsValid: Bool {
        switch audience {
        case .onlyYou, .everyone:
            return true
        case .personalized:
            return audienceOptionsLoaded &&
                !audienceOptionsLoading &&
                audienceOptionsError == nil &&
                !validSelectedClubBookIDs.isEmpty
        }
    }
    private var pageIsValid: Bool {
        guard let start = parsedStartPage, start > 0, start <= pageCount else { return false }
        return true
    }
    private var content: PageReactionContent? {
        if let mediaData, let mediaKind {
            let trimmedAlt = altText.trimmingCharacters(in: .whitespacesAndNewlines)
            guard !trimmedAlt.isEmpty, mediaData.count <= 1_000_000 else { return nil }
            let dataURL = "data:\(mediaMIME.isEmpty ? (mediaKind == .gif ? "image/gif" : "image/jpeg") : mediaMIME);base64,\(mediaData.base64EncodedString())"
            let trimmedText = text.trimmingCharacters(in: .whitespacesAndNewlines)
            let sharedCaption: String? = trimmedText.isEmpty ? nil : trimmedText
            switch mediaKind {
            case .image: return .image(dataURL: dataURL, altText: trimmedAlt, caption: sharedCaption)
            case .gif: return .gif(dataURL: dataURL, altText: trimmedAlt, caption: sharedCaption)
            }
        }
        let trimmedText = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedText.isEmpty else { return nil }
        return isSingleRGIEmoji(trimmedText) ? .emoji(trimmedText) : .text(trimmedText)
    }
    private var canContinue: Bool {
        switch step {
        case .audience:
            audienceIsValid
        case .pages: pageIsValid
        case .compose: content != nil && !isLoadingMedia
        case .review: audienceIsValid && content != nil && pageIsValid && !isSaving && !didSubmit && !isLoadingMedia
        }
    }
    private var progressLabel: String { "\(step.rawValue + 1) / \(Step.allCases.count)" }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            showsTopScrim: false
        ) {
            composerHeader
            if !dynamicTypeSize.isAccessibilitySize {
                composerArtwork
            }

            if let errorMessage { BookclubNotice(text: errorMessage, isError: true) }
            if let mediaError { BookclubNotice(text: mediaError, isError: true) }

            switch step {
            case .audience: audienceStep
            case .pages: pagesStep
            case .compose: composeStep
            case .review: reviewStep
            }

        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            actionBar
                .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                .padding(.top, BookclubSpace.s1)
                .padding(.bottom, BookclubSpace.s2)
                .background(BookclubColor.surface)
                .overlay(alignment: .top) {
                    Rectangle().fill(BookclubColor.outlineVariant).frame(height: BookclubRadius.hairline)
                }
        }
        .disabled(isSaving)
        .interactiveDismissDisabled(isSaving)
        .onChange(of: isSaving) { _, saving in if !saving { didSubmit = false } }
        .onChange(of: text) { _, value in text = limitedToUnicodeScalars(value, limit: 280) }
        .onChange(of: altText) { _, value in altText = limitedToUnicodeScalars(value, limit: 300) }
        .onChange(of: audienceOptionsLoaded) { _, loaded in
            if loaded && audienceOptions.isEmpty && audience == .personalized {
                audience = .onlyYou
                selectedClubBookIDs.removeAll()
            }
            if loaded {
                selectedClubBookIDs = validSelectedClubBookIDs
                personalizedClubDraft = validSelectedClubBookIDs
            }
        }
        .onChange(of: audienceOptions) { _, _ in
            selectedClubBookIDs = validSelectedClubBookIDs
            personalizedClubDraft = validSelectedClubBookIDs
        }
        .fileImporter(isPresented: $isImportingGIF, allowedContentTypes: [.gif], allowsMultipleSelection: false) { result in
            guard case let .success(urls) = result, let url = urls.first else {
                // Cancelling the picker leaves the current draft and media intact.
                return
            }
            let accessed = url.startAccessingSecurityScopedResource()
            defer { if accessed { url.stopAccessingSecurityScopedResource() } }
            guard let data = try? Data(contentsOf: url, options: .mappedIfSafe) else {
                mediaError = copy.reactionsMediaLoadFailed
                return
            }
            guard data.count <= 1_000_000 else {
                mediaError = copy.reactionsMediaTooLarge
                return
            }
            guard detectedImageMIME(data) == "image/gif" else {
                mediaError = copy.reactionsMediaLoadFailed
                return
            }
            mediaLoadGeneration += 1
            isLoadingMedia = false
            mediaData = nil
            mediaKind = nil
            mediaMIME = ""
            mediaData = data
            mediaKind = .gif
            mediaMIME = "image/gif"
            mediaError = nil
        }
        .onChange(of: photoItem) { _, item in
            mediaLoadGeneration += 1
            let generation = mediaLoadGeneration
            mediaData = nil
            mediaKind = nil
            mediaMIME = ""
            mediaError = nil
            guard let item else {
                isLoadingMedia = false
                return
            }
            isLoadingMedia = true
            Task { @MainActor in
                defer {
                    if generation == mediaLoadGeneration { isLoadingMedia = false }
                }
                guard let data = try? await item.loadTransferable(type: Data.self) else {
                    guard generation == mediaLoadGeneration else { return }
                    mediaError = copy.reactionsMediaLoadFailed
                    return
                }
                guard let normalized = normalizedPhoto(data), normalized.data.count <= 1_000_000 else {
                    guard generation == mediaLoadGeneration else { return }
                    mediaError = data.count > 1_000_000 ? copy.reactionsMediaTooLarge : copy.reactionsMediaLoadFailed
                    return
                }
                guard generation == mediaLoadGeneration else { return }
                mediaData = normalized.data
                mediaKind = normalized.kind
                mediaMIME = normalized.mime
                mediaError = nil
            }
        }
        .sheet(isPresented: $isShowingPersonalizedClubPicker) {
            PageReactionPersonalizedClubPicker(
                copy: copy,
                options: audienceOptions,
                initialSelection: personalizedClubDraft,
                isLoading: audienceOptionsLoading,
                loaded: audienceOptionsLoaded,
                errorMessage: audienceOptionsError,
                onRetry: onRetryAudience
            ) { selection in
                selectedClubBookIDs = selection.intersection(eligibleClubBookIDs)
                audience = .personalized
            }
            .bookclubSheet([.medium, .large], selection: $personalizedClubPickerDetent)
        }
    }

    @ViewBuilder
    private var actionBar: some View {
        Button {
            if step == .review {
                guard canContinue, let page = parsedStartPage, let content else { return }
                didSubmit = true
                onPublish(page, content, selectedVisibility, selectedClubIDs)
            } else {
                step = Step(rawValue: step.rawValue + 1) ?? .review
            }
        } label: {
            Text(step == .review ? copy.reactionsReviewPublish : copy.reactionsContinue)
        }
        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSaving))
        .disabled(!canContinue)
    }

    @ViewBuilder
    private var composerArtwork: some View {
        // Purely decorative masthead. The marks are scattered like a printed
        // motif — varied in size, tilt and weight of colour, and never boxed —
        // so the band reads as artwork, not as a row of tappable reactions.
        let marks: [(symbol: String, accent: BookclubAccent, x: CGFloat, y: CGFloat, size: CGFloat, angle: Double, opacity: Double)] = [
            ("sparkles", .amber, 0.15, 0.34, BookclubIcon.xl, -14, 0.95),
            ("hands.clap.fill", .clay, 0.41, 0.70, BookclubIcon.lg, 10, 0.75),
            ("exclamationmark", .sunset, 0.66, 0.27, BookclubIcon.md, -6, 0.65),
            ("questionmark", .moss, 0.87, 0.58, BookclubIcon.lg, 15, 0.90)
        ]
        GeometryReader { proxy in
            ZStack {
                LinearGradient(
                    colors: [
                        BookclubAccent.amber.fill,
                        BookclubAccent.sunset.fill,
                        BookclubAccent.moss.fill
                    ],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )

                Circle()
                    .fill(BookclubAccent.amber.fill)
                    .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.s6 * 2)
                    .blur(radius: BookclubSpace.s2)
                    .offset(x: -BookclubSpace.s6, y: -BookclubSpace.s3)
                Circle()
                    .fill(BookclubAccent.moss.fill)
                    .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.s6 * 2)
                    .blur(radius: BookclubSpace.s2)
                    .offset(x: BookclubSpace.s6, y: BookclubSpace.s3)

                ForEach(Array(marks.enumerated()), id: \.offset) { item in
                    Image(systemName: item.element.symbol)
                        .font(.system(size: item.element.size, weight: .medium))
                        .foregroundStyle(item.element.accent.ink.opacity(item.element.opacity))
                        .rotationEffect(.degrees(item.element.angle))
                        .position(
                            x: proxy.size.width * item.element.x,
                            y: proxy.size.height * item.element.y
                        )
                }
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: BookclubSpace.s6 * 2)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .accessibilityHidden(true)
    }

    @ViewBuilder
    private var composerHeader: some View {
        if dynamicTypeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                    if step != .audience { backButton }
                    Spacer(minLength: BookclubSpace.zero)
                    Text(progressLabel)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                    dismissButton
                }
                Text(copy.reactionsComposerTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } else {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                if step != .audience { backButton }
                Text(copy.reactionsComposerTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                Spacer()
                Text(progressLabel)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                dismissButton
            }
        }
    }

    private var backButton: some View {
        Button {
            step = Step(rawValue: step.rawValue - 1) ?? .audience
        } label: {
            Image(systemName: "chevron.left")
                .bookclubIcon(BookclubIcon.md)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsBack)
    }

    private var dismissButton: some View {
        Button { dismiss() } label: {
            Image(systemName: "xmark")
                .bookclubIcon(BookclubIcon.md)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.bookCancel)
    }

    @ViewBuilder
    private var audienceStep: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsAudienceStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            audienceOption(.onlyYou, title: copy.reactionsAudienceOnlyYou, body: copy.reactionsAudienceOnlyYouBody, icon: "lock.fill", accent: .clay)
            audienceOption(.everyone, title: copy.reactionsAudienceEveryone, body: copy.reactionsAudienceEveryoneBody, icon: "globe", accent: .moss)
            if !audienceOptionsLoaded || !audienceOptions.isEmpty {
                audienceOption(
                    .personalized,
                    title: copy.reactionsAudiencePersonalized,
                    body: copy.reactionsAudiencePersonalizedBody,
                    icon: "person.2.fill",
                    accent: .amber
                )
            }
            if audienceOptionsLoading {
                BookclubNotice(text: copy.bookNoteAudienceLoading, leading: .progress)
            } else if let audienceOptionsError {
                BookclubNotice(text: audienceOptionsError, isError: true)
                Button(copy.reactionsAudienceRetry, action: onRetryAudience)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: false))
            } else if audienceOptionsLoaded && audienceOptions.isEmpty {
                BookclubNotice(text: copy.reactionsAudienceNoEligibleClubs)
            }
            if audience == .personalized, !selectedClubNames.isEmpty {
                Text(selectedClubNames)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubAccent.amber.ink)
                    .lineLimit(2)
                    .accessibilityLabel(selectedClubNames)
            }
        }
    }

    private func audienceOption(
        _ choice: AudienceChoice,
        title: String,
        body: String,
        icon: String,
        accent: BookclubAccent
    ) -> some View {
        Button {
            if choice == .personalized {
                personalizedClubDraft = validSelectedClubBookIDs
                personalizedClubPickerDetent = .large
                isShowingPersonalizedClubPicker = true
            } else {
                audience = choice
                selectedClubBookIDs.removeAll()
            }
        } label: {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title).bookclubText(.bodyMd).fontWeight(.medium)
                    Text(body).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Spacer()
                Image(systemName: audience == choice ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
                    .foregroundStyle(audience == choice ? accent.ink : BookclubColor.outline)
            }
            .foregroundStyle(BookclubColor.onSurface)
            .padding(BookclubSpace.s2)
            .background(audience == choice ? accent.fill : BookclubColor.surfaceContainerLowest)
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(audience == choice ? accent.ink : BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityAddTraits(audience == choice ? .isSelected : [])
    }

    @ViewBuilder
    private var pagesStep: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsPagesStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            Text(copy.reactionsPageBounds(pageCount))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            pageField(label: copy.reactionsPagePlaceholder, text: $startPage, accent: .amber, prominent: true)
            if !startPage.isEmpty && !pageIsValid {
                Text(copy.reactionsPageInvalid).bookclubText(.labelSm).foregroundStyle(BookclubColor.error)
            }
        }
    }

    private func pageField(
        label: String,
        text: Binding<String>,
        accent: BookclubAccent,
        prominent: Bool = false
    ) -> some View {
        ReactionPageNumberField(label: label, accent: accent, prominent: prominent, text: text)
            .frame(maxWidth: .infinity)
    }

    @ViewBuilder
    private var composeStep: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsComposeStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                TextField(
                    mediaData == nil ? copy.reactionsComposePlaceholder : copy.reactionsMediaCaption,
                    text: $text,
                    axis: .vertical
                )
                .lineLimit(3...8)
                .textFieldStyle(.plain)
                .bookclubText(.bodyLg)
                .focused($focusedField, equals: .text)
                Divider()
                HStack(spacing: BookclubSpace.s1) {
                    composerToolButtons
                    Spacer(minLength: BookclubSpace.zero)
                }
            }
            .padding(BookclubSpace.s2)
            .background(BookclubColor.surfaceContainerLowest)
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            if mediaData != nil {
                mediaPreview
                Text(copy.reactionsMediaAltText)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
                TextField(copy.reactionsMediaAltText, text: $altText)
                    .textFieldStyle(.roundedBorder)
                    .focused($focusedField, equals: .altText)
            }
            if isLoadingMedia {
                BookclubNotice(text: copy.reactionsMediaLoading, leading: .progress)
            }
        }
    }

    @ViewBuilder
    private var mediaPreview: some View {
        if let mediaData {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                PageReactionMediaView(data: mediaData, animated: mediaKind == .gif && !reduceMotion)
                    .frame(maxWidth: .infinity, minHeight: 80, maxHeight: BookclubSpace.s6 * 5, alignment: .leading)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                    .accessibilityLabel(altText.isEmpty ? copy.reactionsMediaAltText : altText)
                Button {
                    mediaLoadGeneration += 1
                    isLoadingMedia = false
                    self.mediaData = nil
                    mediaKind = nil
                    mediaMIME = ""
                    photoItem = nil
                    mediaError = nil
                } label: {
                    Image(systemName: "xmark.circle.fill").bookclubIcon(BookclubIcon.md)
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(copy.reactionsRemoveMedia)
            }
        }
    }

    @ViewBuilder
    private var composerToolButtons: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: BookclubSpace.s1) {
                imageTool
                gifTool
            }
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                imageTool
                gifTool
            }
        }
    }

    private var imageTool: some View {
        PhotosPicker(selection: $photoItem, matching: .images) {
            Label {
                Text(copy.reactionsAddImage).lineLimit(1)
            } icon: {
                Image(systemName: "photo")
                    .font(.system(size: BookclubIcon.md, weight: .medium))
            }
            .frame(minHeight: BookclubSpace.tapTarget)
            .padding(.horizontal, BookclubSpace.s2)
            .foregroundStyle(BookclubAccent.lagoon.ink)
            .background(BookclubAccent.lagoon.fill, in: Capsule())
            .contentShape(Capsule())
        }
        .bookclubText(.labelSm)
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsAddImage)
    }

    private var gifTool: some View {
        Button { isImportingGIF = true } label: {
            Label {
                Text(copy.reactionsAddGIF).lineLimit(1)
            } icon: {
                Image(systemName: "play.rectangle")
                    .font(.system(size: BookclubIcon.md, weight: .medium))
            }
            .frame(minHeight: BookclubSpace.tapTarget)
            .padding(.horizontal, BookclubSpace.s2)
            .foregroundStyle(BookclubAccent.sunset.ink)
            .background(BookclubAccent.sunset.fill, in: Capsule())
            .contentShape(Capsule())
        }
        .bookclubText(.labelSm)
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsAddGIF)
    }

    @ViewBuilder
    private var reviewStep: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.reactionsReviewStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            reviewSection(title: copy.reactionsAudienceStep, value: audienceSummary, step: .audience)
            reviewSection(
                title: copy.reactionsPagesStep,
                value: parsedStartPage.map(copy.reactionsPage) ?? copy.reactionsPagesStep,
                step: .pages
            )
            if let content {
                reviewContentSection(content)
            }
        }
    }

    private func reviewSection(title: String, value: String, step: Step) -> some View {
        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Text(title).bookclubText(.labelBold).foregroundStyle(BookclubColor.onSurfaceVariant)
                Text(value).bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurface)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            Button(copy.reactionsEdit) { self.step = step }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                .accessibilityLabel("\(copy.reactionsEdit) \(title)")
        }
        .padding(BookclubSpace.s2)
        .background(BookclubColor.surfaceContainer)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }

    private func reviewContentSection(_ content: PageReactionContent) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Text(copy.reactionsComposeStep)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Button(copy.reactionsEdit) { step = .compose }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                    .accessibilityLabel("\(copy.reactionsEdit) \(copy.reactionsComposeStep)")
            }
            contentSummary(content)
        }
        .padding(BookclubSpace.s2)
        .background(BookclubColor.surfaceContainer)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }

    private func contentAccessibilitySummary(_ content: PageReactionContent) -> String {
        switch content {
        case .text(let value), .emoji(let value): return value
        case .image(_, let altText, let caption), .gif(_, let altText, let caption):
            return caption.map { "\($0) — \(altText)" } ?? altText
        }
    }

    private var audienceSummary: String {
        switch audience {
        case .onlyYou: copy.reactionsAudienceOnlyYou
        case .everyone: copy.reactionsAudienceEveryone
        case .personalized:
            selectedClubNames.isEmpty
                ? copy.reactionsAudiencePersonalized
                : "\(copy.reactionsAudiencePersonalized): \(selectedClubNames)"
        }
    }

    @ViewBuilder
    private func contentSummary(_ content: PageReactionContent) -> some View {
        switch content {
        case let .text(value): Text(value).bookclubText(.bodyLg).foregroundStyle(BookclubColor.onSurface)
        case let .emoji(value): Text(value).font(.system(size: BookclubIcon.lg))
        case let .image(_, altText, caption), let .gif(_, altText, caption):
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                if let mediaData {
                    PageReactionMediaView(
                        data: mediaData,
                        animated: mediaKind == .gif && !reduceMotion
                    )
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .frame(maxHeight: BookclubSpace.s6 * 5)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                    .accessibilityLabel(altText)
                }
                if let caption, !caption.isEmpty {
                    Text(caption)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Text(copy.reactionsMediaAltText)
                    .bookclubText(.labelSm)
                    .fontWeight(.semibold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                Text(altText)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
        }
    }
}

private struct ReactionPageNumberField: View {
    let label: String
    let accent: BookclubAccent
    let prominent: Bool
    @Binding var text: String
    @FocusState private var isFocused: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(alignment: .center, spacing: BookclubSpace.micro) {
                Image(systemName: prominent ? "book.closed.fill" : "book.closed")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(accent.ink)
                Text(label)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            TextField("", text: $text)
            .bookclubText(prominent ? .displayLg : .headlineLg)
            .foregroundStyle(BookclubColor.onSurface)
            .keyboardType(.numberPad)
            .textContentType(.none)
            .focused($isFocused)
            .onAppear {
                if text.isEmpty { text = "1" }
                isFocused = true
            }
            .accessibilityLabel(label)
            .multilineTextAlignment(.leading)
            .frame(maxWidth: .infinity, minHeight: prominent ? BookclubSpace.s6 * 2 : BookclubSpace.s6 + BookclubSpace.s2, alignment: .leading)
            .padding(.horizontal, BookclubSpace.s2)
            .submitLabel(.next)
        }
        .padding(BookclubSpace.s2)
        .background(accent.fill)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(BookclubShadow.clubReactionCard)
    }
}

struct PageReactionPersonalizedClubPicker: View {
    let copy: BookclubCopy
    let options: [ClubBookAudienceOption]
    let isLoading: Bool
    let loaded: Bool
    let errorMessage: String?
    let onRetry: () -> Void
    let onDone: (Set<String>) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var selection: Set<String>

    init(
        copy: BookclubCopy,
        options: [ClubBookAudienceOption],
        initialSelection: Set<String>,
        isLoading: Bool,
        loaded: Bool,
        errorMessage: String?,
        onRetry: @escaping () -> Void,
        onDone: @escaping (Set<String>) -> Void
    ) {
        self.copy = copy
        self.options = options
        self.isLoading = isLoading
        self.loaded = loaded
        self.errorMessage = errorMessage
        self.onRetry = onRetry
        self.onDone = onDone
        _selection = State(initialValue: initialSelection.intersection(Set(options.map(\.clubBookID))))
    }

    private var validSelection: Set<String> {
        selection.intersection(Set(options.map(\.clubBookID)))
    }

    private var canApply: Bool {
        loaded && !isLoading && errorMessage == nil && !validSelection.isEmpty
    }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            showsTopScrim: false
        ) {
            Text(copy.reactionsAudiencePersonalized)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            Text(copy.reactionsAudiencePersonalizedBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            if isLoading {
                BookclubNotice(text: copy.bookNoteAudienceLoading, leading: .progress)
            } else if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
                Button(copy.reactionsAudienceRetry, action: onRetry)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: false))
            } else if loaded && options.isEmpty {
                BookclubNotice(text: copy.reactionsAudienceNoEligibleClubs)
            } else {
                ForEach(options.sorted { $0.clubName.localizedCaseInsensitiveCompare($1.clubName) == .orderedAscending }) { option in
                    clubOption(option)
                }
            }
        }
        .safeAreaInset(edge: .bottom, spacing: BookclubSpace.zero) {
            HStack(spacing: BookclubSpace.stackSm) {
                Button(copy.bookCancel) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                Button(copy.bookNoteAudienceDone) {
                    guard canApply else { return }
                    onDone(validSelection)
                    dismiss()
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .disabled(!canApply)
            }
            .padding(.horizontal, BookclubSpace.pageHorizontalInset)
            .padding(.top, BookclubSpace.s1)
            .padding(.bottom, BookclubSpace.s2)
            .background(BookclubColor.surface)
            .overlay(alignment: .top) {
                Rectangle().fill(BookclubColor.outlineVariant).frame(height: BookclubRadius.hairline)
            }
        }
        .onChange(of: options) { _, currentOptions in
            selection.formIntersection(Set(currentOptions.map(\.clubBookID)))
        }
    }

    private func clubOption(_ option: ClubBookAudienceOption) -> some View {
        let isSelected = selection.contains(option.clubBookID)
        return Button {
            if isSelected {
                selection.remove(option.clubBookID)
            } else {
                selection.insert(option.clubBookID)
            }
        } label: {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Image(systemName: "person.2.fill")
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
                Text(option.clubName)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(isSelected ? BookclubAccent.amber.ink : BookclubColor.outline)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
            }
            .padding(BookclubSpace.s2)
            .background(isSelected ? BookclubAccent.amber.fill : BookclubColor.surfaceContainerLowest)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(isSelected ? BookclubAccent.amber.ink : BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(option.clubName)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}
