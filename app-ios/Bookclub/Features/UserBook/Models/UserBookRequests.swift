import Foundation

struct ProgressRequest: Encodable {
    let page: Int
    let readAt: String?
    let readAtPrecision: String?
    let clientMutationId: String

    init(page: Int, readAt: PartialDate?, clientMutationId: String) {
        self.page = page
        self.readAt = readAt?.wireValue
        self.readAtPrecision = readAt?.precision.rawValue
        self.clientMutationId = clientMutationId
    }
}

/// Both fields are optional on the wire, and omitting one leaves it alone. Sending
/// `rating: nil` explicitly is how a reader takes a rating back off, so the encoder has
/// to tell "absent" and "null" apart — which `encodeIfPresent` cannot.
struct UpdateUserBookRequest: Encodable {
    let rating: Double??
    let notes: [String]?
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case rating, notes, clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(clientMutationId, forKey: .clientMutationId)
        try container.encodeIfPresent(notes, forKey: .notes)
        if let rating {
            try container.encode(rating, forKey: .rating)
        }
    }
}

struct StartReadingRequest: Encodable {
    /// `live` means the reader is starting the book now. `historical` is for a book they
    /// finished before the app existed, which nothing here offers yet.
    let entryMode = "live"
    let clientMutationId: String
}

// MARK: PageReaction transport
