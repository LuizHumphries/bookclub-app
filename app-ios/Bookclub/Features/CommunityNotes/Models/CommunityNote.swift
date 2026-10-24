import Foundation
import Observation

/// One anonymous note on a book. There is deliberately no author, avatar or club here:
/// the API does not send them and the screen must not invent them. `text` is nil when the
/// note is restricted, which the screen shows as a neutral placeholder.
struct CommunityNote: Equatable, Identifiable, Sendable, Decodable {
    let noteID: String
    let text: String?
    let restricted: Bool
    let createdAt: String
    let updatedAt: String
    /// Reviews (migrated notes read as reviews), newest first; the kind only drives a label.
    let kind: UserBookAnnotationKind

    var id: String { noteID }

    init(
        noteID: String,
        text: String?,
        restricted: Bool,
        createdAt: String,
        updatedAt: String,
        kind: UserBookAnnotationKind = .review
    ) {
        self.noteID = noteID
        self.text = text
        self.restricted = restricted
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.kind = kind
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        noteID = try c.decode(String.self, forKey: .noteID)
        text = try c.decodeIfPresent(String.self, forKey: .text)
        restricted = try c.decode(Bool.self, forKey: .restricted)
        createdAt = try c.decode(String.self, forKey: .createdAt)
        updatedAt = try c.decode(String.self, forKey: .updatedAt)
        kind = try c.decodeIfPresent(UserBookAnnotationKind.self, forKey: .kind) ?? .review
    }

    private enum CodingKeys: String, CodingKey {
        case noteID = "noteId", text, restricted, createdAt, updatedAt, kind
    }
}
