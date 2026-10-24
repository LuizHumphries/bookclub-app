import Foundation
import Observation

/// `name` is omitted when only the avatar changes. `avatarPreset` is double-optional so a `nil`
/// value is sent deliberately as JSON null, which switches the account back to initials.
struct UpdateAccountRequest: Encodable {
    let name: String?
    let avatarPreset: String??

    private enum CodingKeys: String, CodingKey {
        case name, avatarPreset
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encodeIfPresent(name, forKey: .name)
        if let avatarPreset {
            try container.encode(avatarPreset, forKey: .avatarPreset)
        }
    }
}
