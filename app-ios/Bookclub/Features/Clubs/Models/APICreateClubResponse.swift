import Foundation
import Observation
import SwiftUI
import UIKit

/// `createClub` legitimately omits `availableActions`; every other required
/// Club key has the same strict/nullability rules as `APIClubSuccessResponse`.
struct APICreateClubResponse: Decodable {
    let id: String
    let name: String
    let description: String?
    let avatarPreset: String?
    let state: ClubState
    let allowsReadingImport: Bool
    let readingMode: String?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: String?
    let closedAt: String?
    let createdAt: String
    let updatedAt: String
    let viewerMembership: APIClubViewerMembershipResponse
    let isRestricted: Bool

    private enum CodingKeys: String, CodingKey {
        case id, name, description, avatarPreset, state
        case allowsReadingImport
        case readingMode, sharedReadingDurationDays, lateJoinPolicy
        case closedAt, createdAt, updatedAt, viewerMembership, isRestricted
    }

    init(from decoder: Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        id = try container.decode(String.self, forKey: .id)
        name = try container.decode(String.self, forKey: .name)
        // `createClub` omits only `availableActions`; every other property is still a
        // required response key, including keys whose value is allowed to be null.
        let decodedDescription = try container.decode(String?.self, forKey: .description)
        let decodedPreset = try container.decodeIfPresent(String.self, forKey: .avatarPreset)
        state = try container.decode(ClubState.self, forKey: .state)
        allowsReadingImport = try container.decode(Bool.self, forKey: .allowsReadingImport)
        readingMode = try container.decodeIfPresent(String.self, forKey: .readingMode)
        sharedReadingDurationDays = try container.decodeIfPresent(Int.self, forKey: .sharedReadingDurationDays)
        lateJoinPolicy = try container.decodeIfPresent(String.self, forKey: .lateJoinPolicy)
        closedAt = try container.decode(String?.self, forKey: .closedAt)
        createdAt = try container.decode(String.self, forKey: .createdAt)
        updatedAt = try container.decode(String.self, forKey: .updatedAt)
        viewerMembership = try container.decode(APIClubViewerMembershipResponse.self, forKey: .viewerMembership)
        let restricted = try container.decodeIfPresent(Bool.self, forKey: .isRestricted) ?? false
        description = restricted ? nil : decodedDescription
        avatarPreset = restricted ? nil : decodedPreset
        isRestricted = restricted
    }

    func asAPIClub() -> APIClub {
        APIClub(
            id: id,
            name: name,
            description: description,
            avatarPreset: avatarPreset,
            state: state,
            allowsReadingImport: allowsReadingImport,
            readingMode: readingMode,
            sharedReadingDurationDays: sharedReadingDurationDays,
            lateJoinPolicy: lateJoinPolicy,
            closedAt: closedAt,
            createdAt: createdAt,
            updatedAt: updatedAt,
            viewerMembership: viewerMembership.asAPIClubMembership(),
            availableActions: [],
            isRestricted: isRestricted
        )
    }
}
