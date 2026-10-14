import Foundation

struct UserBookAnnotationAudience: Hashable, Sendable {
    let visibility: UserBookAnnotationVisibility
    let clubBookIDs: [String]

    init(
        visibility: UserBookAnnotationVisibility,
        clubBookIDs: [String] = []
    ) {
        self.visibility = visibility
        self.clubBookIDs = Array(Set(clubBookIDs)).sorted()
    }

    static let allClubs = UserBookAnnotationAudience(visibility: .allClubs)
    static let `private` = UserBookAnnotationAudience(visibility: .private)

    static func selectedClubs(_ clubBookIDs: [String]) -> UserBookAnnotationAudience {
        UserBookAnnotationAudience(visibility: .club, clubBookIDs: clubBookIDs)
    }

    /// Starts the per-club audience editor without changing the current
    /// annotation value until the editor is applied. Existing per-club IDs are preserved;
    /// other audiences intentionally start with no Club targets selected.
    static func perClubDraft(from audience: UserBookAnnotationAudience) -> UserBookAnnotationAudience {
        switch audience.visibility {
        case .club: audience
        case .allClubs, .private, .unknown: .selectedClubs([])
        }
    }

    var isValid: Bool {
        switch visibility {
        case .allClubs, .private: clubBookIDs.isEmpty
        case .club: !clubBookIDs.isEmpty
        case .unknown: false
        }
    }

    var mutationKey: String {
        "\(visibility.rawValue):\(clubBookIDs.sorted().joined(separator: ","))"
    }
}
