import Foundation

/// When "Share with community" exists and what it may hold. The server stays the
/// authority (a private note can never be shared and the server clears the flag when a
/// note turns private); these rules keep the UI from offering or sending the impossible.
enum CommunityShareRules {
    /// A new note created under this policy lands in All clubs only for `allClubs`;
    /// `perClub` notes start private until clubs are picked, and `allPrivate` is private.
    static func isOffered(forNewNoteIn mode: UserBookNotePrivacyMode) -> Bool {
        UserBookAnnotationVisibility.isSharable(mode.defaultNewNoteAudience.visibility)
    }

    /// A saved note offers the switch for All clubs and Per club audiences, never Private.
    static func isOffered(for annotation: APIUserBookAnnotation) -> Bool {
        annotation.canShareWithCommunity
    }

    /// What the draft switch holds after the policy changes: cleared the moment the
    /// policy stops offering it, so a hidden "on" can never be submitted.
    static func draft(_ current: Bool, afterChangingTo mode: UserBookNotePrivacyMode) -> Bool {
        current && isOffered(forNewNoteIn: mode)
    }
}

extension UserBookAnnotationVisibility {
    static func isSharable(_ visibility: UserBookAnnotationVisibility) -> Bool {
        switch visibility {
        case .allClubs, .club: true
        case .private, .unknown: false
        }
    }
}

// MARK: - State
