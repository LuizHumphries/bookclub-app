import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct APIClubReading: Decodable, Hashable, Sendable, Identifiable {
    let id: String
    let clubMembershipId: String
    let clubBookId: String
    let sharedReadingRoundId: String?
    let lifecycle: String?
    let trackedPages: Int?
    let outcome: String?
    let startedAt: String?
    let resolvedAt: String?

    private enum CodingKeys: String, CodingKey { case id, clubMembershipId, clubBookId, sharedReadingRoundId, lifecycle, trackedPages, outcome, startedAt, resolvedAt }

    init(id: String, clubMembershipId: String, clubBookId: String, trackedPages: Int?, outcome: String?, startedAt: String?, resolvedAt: String?, sharedReadingRoundId: String? = nil, lifecycle: String? = nil) {
        self.id = id; self.clubMembershipId = clubMembershipId; self.clubBookId = clubBookId
        self.sharedReadingRoundId = sharedReadingRoundId; self.lifecycle = lifecycle
        self.trackedPages = trackedPages; self.outcome = outcome
        self.startedAt = startedAt; self.resolvedAt = resolvedAt
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        id = try c.decode(String.self, forKey: .id)
        clubMembershipId = try c.decode(String.self, forKey: .clubMembershipId)
        clubBookId = try c.decode(String.self, forKey: .clubBookId)
        sharedReadingRoundId = try c.decodeIfPresent(String.self, forKey: .sharedReadingRoundId)
        lifecycle = try c.decodeIfPresent(String.self, forKey: .lifecycle)
        trackedPages = try c.decodeIfPresent(Int.self, forKey: .trackedPages)
        outcome = try c.decodeIfPresent(String.self, forKey: .outcome)
        startedAt = try c.decodeIfPresent(String.self, forKey: .startedAt)
        resolvedAt = try c.decodeIfPresent(String.self, forKey: .resolvedAt)
    }
}

struct APIClubReadingsResponse: Decodable, Sendable {
    let readings: [APIClubReading]
}
