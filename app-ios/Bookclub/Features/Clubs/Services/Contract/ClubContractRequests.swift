import Foundation

struct ContractMutationRequest: Encodable {
    let clientMutationId: String
}

struct PastReadMemberCompletionRequest: Encodable {
    let selection: String
    let notReadMembershipIds: [String]

    private enum CodingKeys: String, CodingKey {
        case selection, notReadMembershipIds
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(selection, forKey: .selection)
        if selection == "some_not_read" {
            try container.encode(notReadMembershipIds, forKey: .notReadMembershipIds)
        }
    }
}

struct PastReadClubBookRequest: Encodable {
    let source: String
    let externalId: String
    let readOn: PartialDate?
    let memberCompletion: PastReadMemberCompletionRequest
    let rereadMembershipIds: [String]
    let clientMutationId: String

    private enum CodingKeys: String, CodingKey {
        case source, externalId, readOn, readOnPrecision, memberCompletion, rereadMembershipIds, clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encode(source, forKey: .source)
        try container.encode(externalId, forKey: .externalId)
        try container.encodeIfPresent(readOn?.wireValue, forKey: .readOn)
        try container.encodeIfPresent(readOn?.precision.rawValue, forKey: .readOnPrecision)
        try container.encode(memberCompletion, forKey: .memberCompletion)
        if !rereadMembershipIds.isEmpty {
            try container.encode(rereadMembershipIds, forKey: .rereadMembershipIds)
        }
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}

struct ResolvePastReadReviewRequest: Encodable {
    let outcome: String
    let clientMutationId: String
}

struct ContractOwnershipPreviewRequest: Encodable {
    let candidateMembershipId: String
}

struct ContractOwnershipTransferRequest: Encodable {
    let candidateMembershipId: String
    let clientMutationId: String
}
