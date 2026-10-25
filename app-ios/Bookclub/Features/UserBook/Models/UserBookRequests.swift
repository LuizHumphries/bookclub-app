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

/// `rating` and `plannedYear` are optional on the wire, and omitting one leaves it alone.
/// Sending either as an explicit `null` clears it, so the encoder has to tell "absent"
/// and "null" apart — which `encodeIfPresent` cannot.
struct UpdateUserBookRequest: Encodable {
    var rating: Double?? = nil
    var plannedYear: Int?? = nil
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case rating, plannedYear, clientMutationId
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(clientMutationId, forKey: .clientMutationId)
        if let rating {
            try container.encode(rating, forKey: .rating)
        }
        if let plannedYear {
            try container.encode(plannedYear, forKey: .plannedYear)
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
