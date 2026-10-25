import Foundation

struct CreateAnnotationRequest: Encodable {
    let kind: UserBookAnnotationKind
    let text: String
    let visibility: String
    let clubBookIds: [String]
    let sharedWithCommunity: Bool?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case kind, text, visibility, clubBookIds, sharedWithCommunity, clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(kind.rawValue, forKey: .kind)
        try container.encode(text, forKey: .text)
        try container.encode(visibility, forKey: .visibility)
        try container.encode(clubBookIds, forKey: .clubBookIds)
        try container.encodeIfPresent(sharedWithCommunity, forKey: .sharedWithCommunity)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

/// PATCH carries only what the Review editor owns: the text and the anonymous-sharing switch.
/// Visibility is never re-sent, so editing cannot change who can see the Review.
struct UpdateAnnotationRequest: Encodable {
    let text: String?
    let sharedWithCommunity: Bool?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case text, sharedWithCommunity, clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(clientMutationId, forKey: .clientMutationId)
        try container.encodeIfPresent(text, forKey: .text)
        try container.encodeIfPresent(sharedWithCommunity, forKey: .sharedWithCommunity)
    }
}
