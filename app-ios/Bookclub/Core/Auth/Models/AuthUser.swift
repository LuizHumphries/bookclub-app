import Foundation
import Observation

struct AuthUser: Decodable, Equatable {
    let id: String?
    let name: String?
    let email: String?
    let emailVerified: Bool?
    /// Always null since uploads were removed; kept so older payloads still decode.
    let image: String?
    var avatarPreset: String? = nil

    var displayName: String {
        if let name, !name.isEmpty { return name }
        return email ?? "Bookclub reader"
    }
}
