import Foundation
import Observation
import SwiftUI

/// The API's verdict on whether a claimed past day became an activity day
/// (`activityDayReason` on `POST /v1/reading-records/{id}/progress`). Unknown future values
/// degrade to `.unknown`, whose copy claims nothing about the streak.
enum ActivityDayReason: String, Sendable, CaseIterable {
    case counted
    case noAdvancement = "no_advancement"
    case partialDate = "partial_date"
    case outsideWindow = "outside_window"
    case notAdjacent = "not_adjacent"
    case unknown

    init(wire: String?) {
        self = wire.flatMap(ActivityDayReason.init(rawValue:)) ?? .unknown
    }
}

extension ActivityDayReason: Decodable {
    init(from decoder: any Decoder) throws {
        self.init(wire: try? decoder.singleValueContainer().decode(String.self))
    }
}
