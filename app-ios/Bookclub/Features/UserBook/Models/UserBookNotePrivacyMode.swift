import Foundation

/// The notes-section policy is presentation state, not a server audience.
///
/// `perClub` deliberately carries no ClubBook IDs. Those IDs belong only to an
/// annotation's explicit `club` audience and are selected in the per-note editor.
enum UserBookNotePrivacyMode: Hashable, Sendable {
    case allClubs
    case allPrivate
    case perClub

    /// The safe audience to use when creating a new annotation under this policy.
    /// Per-club notes must not accidentally become visible to every Club before a
    /// reader has chosen explicit ClubBook targets.
    var defaultNewNoteAudience: UserBookAnnotationAudience {
        switch self {
        case .allClubs: .allClubs
        case .allPrivate, .perClub: .private
        }
    }
}
