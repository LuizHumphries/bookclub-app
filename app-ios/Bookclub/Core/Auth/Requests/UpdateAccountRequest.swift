import Foundation
import Observation

/// `name` is omitted when only the photo changes. `image` is double-optional so a
/// `nil` value can be sent deliberately to remove the current profile image.
struct UpdateAccountRequest: Encodable {
    let name: String?
    let image: String??

    private enum CodingKeys: String, CodingKey {
        case name, image
    }

    func encode(to encoder: any Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encodeIfPresent(name, forKey: .name)
        if let image {
            try container.encode(image, forKey: .image)
        }
    }
}
