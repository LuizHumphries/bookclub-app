import Foundation
import SwiftUI

private struct ReactionsFeedSectionKey: Hashable {
    let page: Int?
    let end: Int?
}

func reactionFeedSectionRows(
    _ section: ReactionsFeedSection,
    isExpanded: Bool
) -> [APIPageReaction] {
    isExpanded ? section.pageRows : []
}

func orderedReactionsFeedSections(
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
        sectionsByKey[key] = ReactionsFeedSection(
            page: key.page,
            pageEnd: key.end,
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
