import Foundation

extension SafetyReportTarget: Identifiable {
    var id: String {
        switch self {
        case let .sharedNote(club, book, member, annotation): "shared-note:\(club):\(book):\(member):\(annotation)"
        case let .pageReaction(club, book, member, reaction): "page-reaction:\(club):\(book):\(member):\(reaction)"
        case let .memberProfile(club, member): "member:\(club):\(member)"
        case let .clubDetails(club): "club:\(club)"
        case let .communityNote(book, note): "community-note:\(book):\(note)"
        }
    }
}
