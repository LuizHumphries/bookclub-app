import Foundation
import Observation
import SwiftUI
import UIKit

/// One public annotation returned by `listClubBookAnnotations`. The endpoint carries
/// author/profile and restriction metadata, but deliberately does not repeat the
/// member's rating or club progress; ClubService joins it to `APIClubBookShared`.
struct APIClubBookAnnotation: Decodable, Hashable, Sendable, Identifiable {
    struct Author: Decodable, Hashable, Sendable {
        struct Profile: Decodable, Hashable, Sendable {
            let userId: String
            let displayName: String
            let avatarPreset: String?
        }

        let membershipId: String
        let profile: Profile?
    }

    let annotationId: String
    let author: Author
    let text: String?
    let reaction: String?
    let page: Int?
    let totalPagesSnapshot: Int?
    let createdAt: String
    let updatedAt: String
    let visibility: String
    let notesRestricted: Bool
    let profileRestricted: Bool
    /// Absent on older payloads, which only ever carried notes.
    var kind: UserBookAnnotationKind? = nil

    var id: String { annotationId }

    var isReview: Bool { kind == .review }

    var membershipId: String { author.membershipId }

    var user: APIClubUser {
        guard !profileRestricted, let profile = author.profile else {
            return APIClubUser(
                id: author.profile?.userId ?? "restricted-\(author.membershipId)",
                name: nil,
                avatarPreset: nil,
                isRestricted: true
            )
        }
        return APIClubUser(
            id: profile.userId,
            name: profile.displayName,
            avatarPreset: profile.avatarPreset
        )
    }
}

struct APIClubBookAnnotationsPage: Decodable, Sendable {
    let items: [APIClubBookAnnotation]
    let page: Int
    let hasNextPage: Bool
}
