import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// One member's public verdict on a club book: their stars, their notes, how far they
/// have got. Ratings and progress come from `listClubBookShared`; notes are merged from
/// the paginated `listClubBookAnnotations` projection below.
///
/// Three things the shape does not say and the screen depends on:
///
/// - The response is a **bare top-level array**, not an object with a key. Every other
///   club list arrives wrapped; this one does not, so it decodes as `[Self]`.
/// - **The viewer's metadata is not in it.** The endpoint answers member ratings and
///   progress without the viewer, while the separate annotations projection carries every
///   note the server authorizes in this ClubBook, including the viewer's shared notes.
/// - Only members with a ClubReading of this book appear in the metadata. Annotation-only
///   authors are joined by `ClubService.shared`, and `[]` means no member metadata rather
///   than no authorized notes.
///
/// It is ordered by the member's join date, which is stable across refreshes — a vault
/// that re-sorted itself by rating on every load would move a member's card out from
/// under a reader mid-scroll.
struct APIClubBookShared: Decodable, Hashable, Sendable, Identifiable {
    let membershipId: String
    let user: APIClubUser
    let rating: Double?
    let notes: [String]
    /// The source annotations are retained alongside the presentation strings so a
    /// report can carry the exact server annotation ID.
    let annotations: [APIClubBookAnnotation]
    let trackedPages: Int?
    let notesRestricted: Bool

    var id: String { membershipId }

    private enum CodingKeys: String, CodingKey {
        case membershipId, user, rating, notes, notesRestricted, trackedPages
    }

    init(
        membershipId: String,
        user: APIClubUser,
        rating: Double?,
        notes: [String],
        trackedPages: Int?,
        notesRestricted: Bool = false,
        annotations: [APIClubBookAnnotation] = []
    ) {
        self.membershipId = membershipId
        self.user = user
        self.rating = rating
        self.notes = notes
        self.annotations = annotations
        self.trackedPages = trackedPages
        self.notesRestricted = notesRestricted
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        membershipId = try container.decode(String.self, forKey: .membershipId)
        user = try container.decode(APIClubUser.self, forKey: .user)
        rating = try container.decode(Double?.self, forKey: .rating)
        let decodedNotes = try container.decodeIfPresent([String].self, forKey: .notes) ?? []
        let restricted = try container.decodeIfPresent(Bool.self, forKey: .notesRestricted) ?? false
        notes = restricted ? [] : decodedNotes
        annotations = []
        notesRestricted = restricted
        trackedPages = try container.decodeIfPresent(Int.self, forKey: .trackedPages)
    }
}
