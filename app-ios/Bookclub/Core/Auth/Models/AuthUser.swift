import Foundation
import Observation

struct AuthUser: Decodable, Equatable {
    let id: String?
    let name: String?
    let email: String?
    let emailVerified: Bool?
    let image: String?

    var displayName: String {
        if let name, !name.isEmpty { return name }
        return email ?? "Bookclub reader"
    }
}
