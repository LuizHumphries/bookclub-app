import SwiftUI

enum ClubVaultAccessibilityFocus: Hashable {
    case personalProgress
    case bookState
}

/// The local sheet identity is intentionally made from the current UserBook and
/// ClubBook. The sheet is a child of the vault, so saving never changes the route or
/// the scroll position behind it.
struct ClubVaultNoteContext: Identifiable {
    let book: APIClubBook
    let userBookID: String
    let clubID: String
    let clubBookID: String
    let clubName: String?
    let kind: UserBookAnnotationKind
    /// The reader's existing review, when this sheet edits it instead of creating one.
    let editing: APIUserBookAnnotation?
    let initialRating: Double?
    let audienceOptions: [ClubBookAudienceOption]
    let initialAudience: UserBookAnnotationAudience

    var id: String { "\(userBookID):\(clubBookID):\(kind.rawValue)" }
}

/// A Club-local note starts scoped to this Club only when the server has confirmed
/// that this concrete ClubBook is an eligible audience target. Otherwise the safe
/// Library default remains all clubs; a closed/restricted/unknown Club must not be
/// smuggled into an explicit audience just because the reader is viewing its cache.
func clubVaultDefaultNoteAudience(
    options: [ClubBookAudienceOption],
    currentClubBookID: String
) -> UserBookAnnotationAudience {
    options.contains(where: { $0.clubBookID == currentClubBookID })
        ? .selectedClubs([currentClubBookID])
        : .allClubs
}
