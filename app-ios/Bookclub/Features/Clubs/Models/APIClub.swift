import Foundation
import Observation
import SwiftUI
import UIKit

/// Normalized club state used by the UI. Endpoint decoders below keep the
/// transport-required fields strict before converting into this optional view
/// model, because `createClub` has a different projection from every other
/// Club response.
struct APIClub: Hashable, Sendable, Identifiable {
    let id: String
    let name: String
    let description: String?
    /// One of `AvatarPreset.keys`; nil renders initials.
    let avatarPreset: String?
    let state: ClubState
    let allowsReadingImport: Bool?
    let readingMode: String?
    let sharedReadingDurationDays: Int?
    let lateJoinPolicy: String?
    let closedAt: String?
    let createdAt: String?
    let updatedAt: String?
    let viewerMembership: APIClubMembership?
    let availableActions: [ClubAction]
    let isRestricted: Bool

    init(
        id: String,
        name: String,
        description: String?,
        avatarPreset: String?,
        state: ClubState,
        allowsReadingImport: Bool? = nil,
        readingMode: String? = nil,
        sharedReadingDurationDays: Int? = nil,
        lateJoinPolicy: String? = nil,
        closedAt: String?,
        createdAt: String?,
        updatedAt: String?,
        viewerMembership: APIClubMembership?,
        availableActions: [ClubAction],
        isRestricted: Bool = false
    ) {
        self.id = id
        self.name = name
        self.description = description
        self.avatarPreset = avatarPreset
        self.state = state
        self.allowsReadingImport = allowsReadingImport
        self.readingMode = readingMode
        self.sharedReadingDurationDays = sharedReadingDurationDays
        self.lateJoinPolicy = lateJoinPolicy
        self.closedAt = closedAt
        self.createdAt = createdAt
        self.updatedAt = updatedAt
        self.viewerMembership = viewerMembership
        self.availableActions = availableActions
        self.isRestricted = isRestricted
    }

    var avatarID: String { isRestricted ? "" : id }

    /// Localized read-only identity; never use this value in mutation payloads.
    func visibleName(restrictedFallback: String) -> String {
        isRestricted ? restrictedFallback : name
    }
}
