import Foundation
import SwiftUI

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
