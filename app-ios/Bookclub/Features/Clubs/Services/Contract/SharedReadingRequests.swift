import Foundation

struct APISharedReadingRoundsPage: Decodable, Sendable {
    let rounds: [APISharedReadingRound]
    let page: Int
    let limit: Int
    let hasNextPage: Bool
}

struct APISharedReadingPollsPage: Decodable, Sendable {
    let polls: [APISharedReadingPoll]
    let page: Int
    let limit: Int
    let hasNextPage: Bool
}

struct APIClubInvitationsPage: Decodable, Sendable {
    let invitations: [APIClubInvitation]
    let page: Int
    let limit: Int
    let hasNextPage: Bool
}

struct SharedReadingPollCreateRequest: Encodable {
    let clubBookIds: [String]
    let clientMutationId: String
}

struct SharedReadingPollVoteRequest: Encodable {
    let clubBookId: String
    let clientMutationId: String
}

struct SharedReadingRoundRequest: Encodable {
    let clubBookId: String
    let startsAt: String?
    let durationDays: Int?
    let clientMutationId: String
}

struct SharedReadingRoundPatchRequest: Encodable {
    let clubBookId: String?
    let startsAt: String?
    let durationDays: Int?
    let clientMutationId: String
}

struct SharedReadingExtendRequest: Encodable {
    let days: Int
    let clientMutationId: String
}

enum SharedReadingRoundAction: String {
    case start
    case finalize
}

struct PendingClubReadingSelectionRequest: Encodable {
    let selection: String
    let readingRecordId: String?
    let clientMutationId: String
    private enum CodingKeys: String, CodingKey { case selection, readingRecordId, clientMutationId }
    func encode(to encoder: Encoder) throws {
        var c = encoder.container(keyedBy: CodingKeys.self)
        try c.encode(selection, forKey: .selection)
        try c.encodeIfPresent(readingRecordId, forKey: .readingRecordId)
        try c.encode(clientMutationId, forKey: .clientMutationId)
    }
}
