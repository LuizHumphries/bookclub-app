import Foundation

/// How a note's audience reads and looks: chip text, glyph and accent.
extension UserBookAnnotationAudience {
    var privacySymbol: String {
        switch visibility {
        case .allClubs: "globe"
        case .private, .unknown: "lock.fill"
        case .club: "person.2.fill"
        }
    }

    /// The audience colours the note: moss for All clubs, amber for chosen clubs, cobalt
    /// for private. The note text carries the colour; the audience control stays quiet.
    var noteAccent: BookclubAccent {
        switch visibility {
        case .allClubs: .moss
        case .private, .unknown: .cobalt
        case .club: .amber
        }
    }
}

extension BookclubCopy {
    func noteAudienceChipLabel(audience: UserBookAnnotationAudience, shared: Bool) -> String {
        let base: String
        switch audience.visibility {
        case .allClubs: base = bookNoteAudienceAllClubs
        case .private, .unknown: base = bookNoteAudienceOnlyMe
        case .club:
            base = audience.clubBookIDs.count == 1
                ? bookNoteAudienceOneClub
                : bookNoteAudienceCount(audience.clubBookIDs.count)
        }
        let isPrivate: Bool
        switch audience.visibility {
        case .private, .unknown: isPrivate = true
        case .allClubs, .club: isPrivate = false
        }
        return shared && !isPrivate ? base + bookNoteAudienceAnonymousSuffix : base
    }
}
