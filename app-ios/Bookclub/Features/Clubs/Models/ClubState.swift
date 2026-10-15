import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

enum ClubState: String, Hashable, Sendable {
    case open
    case closed
    case unknown

    /// Unknown is intentionally read-only. A new server state can stay browsable
    /// without silently making every existing mutation control writable.
    var isReadOnly: Bool {
        self != .open
    }
}

extension ClubState: Decodable {
    init(from decoder: any Decoder) throws {
        let raw = try decoder.singleValueContainer().decode(String.self)
        self = ClubState(rawValue: raw) ?? .unknown
    }
}
