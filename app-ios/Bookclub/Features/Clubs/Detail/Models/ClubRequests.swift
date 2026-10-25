import Foundation
import Observation
import SwiftUI
import UIKit

struct ClubMutationRequest: Encodable {
    let name: String
    let description: String?
    let avatarPreset: String?
    let clientMutationId: String
    let allowsReadingImport: Bool?
    let readingMode: String?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: String?

    init(name: String, description: String?, avatarPreset: String?, clientMutationId: String, readingMode: String? = nil, sharedReadingDurationDays: Int? = nil, lateJoinPolicy: String? = nil, allowsReadingImport: Bool? = nil) {
        self.name = name
        self.description = description
        self.avatarPreset = avatarPreset
        self.clientMutationId = clientMutationId
        self.allowsReadingImport = allowsReadingImport
        self.readingMode = readingMode
        self.sharedReadingDurationDays = sharedReadingDurationDays
        self.lateJoinPolicy = lateJoinPolicy
    }
}

struct ClubBookMutationRequest: Encodable {
    let source: String
    let externalId: String
    let clientMutationId: String
}

struct ClubInvitationRequest: Encodable {
    let clientMutationId: String
}

struct ClubCommandRequest: Encodable {
    let clientMutationId: String
}

struct ClubUpdateRequest: Encodable {
    let name: String?
    let description: String??
    let avatarPreset: String??
    let allowsReadingImport: Bool?
    let readingMode: ClubReadingMode?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: ClubLateJoinPolicy?
    let clientMutationId: String

    init(name: String?, description: String??, avatarPreset: String??, allowsReadingImport: Bool?, clientMutationId: String, readingMode: ClubReadingMode? = nil, sharedReadingDurationDays: Int? = nil, lateJoinPolicy: ClubLateJoinPolicy? = nil) {
        self.name = name; self.description = description; self.avatarPreset = avatarPreset
        self.allowsReadingImport = allowsReadingImport
        self.clientMutationId = clientMutationId; self.readingMode = readingMode
        self.sharedReadingDurationDays = sharedReadingDurationDays; self.lateJoinPolicy = lateJoinPolicy
    }

    private enum CodingKeys: String, CodingKey {
        case name
        case description
        case avatarPreset
        case allowsReadingImport
        case readingMode, sharedReadingDurationDays, lateJoinPolicy
        case clientMutationId
    }

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encodeIfPresent(name, forKey: .name)
        if let description {
            try container.encode(description, forKey: .description)
        }
        if let avatarPreset {
            try container.encode(avatarPreset, forKey: .avatarPreset)
        }
        try container.encodeIfPresent(allowsReadingImport, forKey: .allowsReadingImport)
        try container.encodeIfPresent(readingMode, forKey: .readingMode)
        try container.encodeIfPresent(sharedReadingDurationDays, forKey: .sharedReadingDurationDays)
        try container.encodeIfPresent(lateJoinPolicy, forKey: .lateJoinPolicy)
        try container.encode(clientMutationId, forKey: .clientMutationId)
    }
}
