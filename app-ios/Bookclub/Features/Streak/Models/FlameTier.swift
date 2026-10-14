import Foundation
import Observation

/// The API-owned flame tier. The client only maps it to tokens; thresholds live in the API.
enum FlameTier: String, Sendable, CaseIterable {
    case none, ember, flame, blaze, inferno, legend

    /// An unknown future tier degrades to `none` rather than failing the Home page.
    init(wire: String?) {
        self = wire.flatMap(FlameTier.init(rawValue:)) ?? .none
    }
}

extension FlameTier: Decodable {
    init(from decoder: any Decoder) throws {
        self.init(wire: try? decoder.singleValueContainer().decode(String.self))
    }
}
