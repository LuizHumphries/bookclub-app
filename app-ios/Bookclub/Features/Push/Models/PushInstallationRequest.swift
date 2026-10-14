import Foundation

struct PushInstallationRequest: Encodable {
    let platform: String
    let firebaseInstallationId: String
    let clientMutationId: String
}
