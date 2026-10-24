import Foundation
import Observation

/// `sign-in` and `auth/me` wrap the reader under a `user` key. Every
/// `AuthUser` field is optional, so decoding the envelope *as* the user succeeds and
/// yields nothing but nils — a signed-in reader with no name, no address and no
/// verification flag. Hence the wrapper.
struct AuthUserEnvelope: Decodable {
    let user: AuthUser
    /// Present on `auth/me`; sign-in does not carry it.
    let age: AccountAge?
}
