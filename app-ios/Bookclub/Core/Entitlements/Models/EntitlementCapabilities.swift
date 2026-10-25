import Foundation

/// The UI consumes effective flags and limits, never entitlement history or product tiers.
struct EntitlementCapabilities: Decodable, Equatable, Sendable {
    struct Account: Decodable, Equatable, Sendable { let limits: AccountCapacityLimits }
    let perks: EntitlementPerks
    let account: Account
    let clubs: [EntitledClubCapacity]
}

enum EntitlementPerk { case advancedStats, retrospectiva, libraryImport }

struct EntitlementPerks: Decodable, Equatable, Sendable {
    let advancedStats: Bool
    let retrospectiva: Bool
    let libraryImport: Bool
}

struct AccountCapacityLimits: Decodable, Equatable, Sendable {
    let maxOpenOwnedClubs: Int
    let maxTotalMemberships: Int
}

struct ClubCapacityLimits: Decodable, Equatable, Sendable {
    let maxMembershipsPerClub: Int
    let maxAvailableClubBooks: Int
}

struct EntitledClubCapacity: Decodable, Equatable, Sendable {
    let clubId: String
    let limits: ClubCapacityLimits
}

import SwiftUI
private struct AccountCapacityLimitsKey: EnvironmentKey { static let defaultValue: AccountCapacityLimits? = nil }
extension EnvironmentValues {
    var accountCapacityLimits: AccountCapacityLimits? {
        get { self[AccountCapacityLimitsKey.self] }
        set { self[AccountCapacityLimitsKey.self] = newValue }
    }
}
