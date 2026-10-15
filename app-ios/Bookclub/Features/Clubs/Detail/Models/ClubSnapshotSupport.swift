import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// The result of one club-list request. The summaries are the projection shown in the
/// list; snapshots are the detail data that may be cached only after the caller has
/// validated that this request still belongs to the current LibraryStore generation.
struct ClubSummaryFetch: Sendable {
    let summaries: [ClubSummary]
    let snapshots: [String: ClubSnapshot]
}

enum ClubLateJoinPolicy: String, CaseIterable, Codable, Hashable, Identifiable, Sendable {
    case waitForNext = "wait_for_next"
    case joinCurrent = "join_current"
    var id: String { rawValue }
}
