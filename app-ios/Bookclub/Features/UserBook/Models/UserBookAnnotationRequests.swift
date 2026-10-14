import Foundation

struct CreateAnnotationRequest: Encodable {
    let kind: UserBookAnnotationKind
    let text: String?
    let reaction: String?
    let visibility: String
    let clubBookIds: [String]
    let page: Int?
    let readingRecordId: String?
    let sharedWithCommunity: Bool?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case kind, text, reaction, visibility, clubBookIds, page, readingRecordId, sharedWithCommunity, clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(kind.rawValue, forKey: .kind)
        try container.encodeIfPresent(text, forKey: .text)
        try container.encodeIfPresent(reaction, forKey: .reaction)
        try container.encode(visibility, forKey: .visibility)
        try container.encode(clubBookIds, forKey: .clubBookIds)
        try container.encodeIfPresent(page, forKey: .page)
        try container.encodeIfPresent(readingRecordId, forKey: .readingRecordId)
        try container.encodeIfPresent(sharedWithCommunity, forKey: .sharedWithCommunity)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

/// A PATCH field has three meanings in the annotation contract. `omit` leaves the
/// server value untouched, `null` clears it, and `value` replaces it. Keeping this
/// distinction in the typed service prevents reaction management from smuggling a
/// sentinel string (or accidentally clearing commentary while changing audience).
enum AnnotationPatch<Value: Encodable>: Encodable {
    case omit
    case null
    case value(Value)

    func encode(to encoder: any Encoder) throws {
        switch self {
        case .omit:
            // The enclosing request owns the keyed container and intentionally does
            // not call this case. Encoding it directly is a programmer error.
            var container = encoder.singleValueContainer()
            try container.encodeNil()
        case .null:
            var container = encoder.singleValueContainer()
            try container.encodeNil()
        case let .value(value):
            try value.encode(to: encoder)
        }
    }
}

struct UpdateAnnotationRequest: Encodable {
    let text: AnnotationPatch<String>
    let reaction: AnnotationPatch<String>
    let visibility: String?
    let clubBookIds: [String]?
    let sharedWithCommunity: Bool?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case text, reaction, visibility, clubBookIds, sharedWithCommunity, clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(clientMutationId, forKey: .clientMutationId)
        switch text {
        case .omit: break
        case .null: try container.encodeNil(forKey: .text)
        case let .value(value): try container.encode(value, forKey: .text)
        }
        switch reaction {
        case .omit: break
        case .null: try container.encodeNil(forKey: .reaction)
        case let .value(value): try container.encode(value, forKey: .reaction)
        }
        try container.encodeIfPresent(visibility, forKey: .visibility)
        try container.encodeIfPresent(clubBookIds, forKey: .clubBookIds)
        try container.encodeIfPresent(sharedWithCommunity, forKey: .sharedWithCommunity)
    }
}
