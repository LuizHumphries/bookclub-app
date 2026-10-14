import Foundation
import SwiftUI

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
