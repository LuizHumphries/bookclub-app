import Foundation

/// The server's age projection from `getSession`, `setBirthMonth` and `recordAgeSignal`.
/// The client renders it and never computes an age: every rule stays on the server.
struct AccountAge: Decodable, Equatable, Sendable {
    let ageStatus: String
    let ageBand: String
    let ageAssurance: String?
    let canPurchase: Bool
    let purchaseBlockReason: String?

    /// True until the account has a stored birth month. Only `setBirthMonth` is accepted
    /// by the server in this state, so the app blocks on the confirmation sheet.
    var requiresBirthDate: Bool { ageStatus == "required" }
    /// 16–17 accounts get protective defaults from the server.
    var isMinor: Bool { ageBand == "16_17" }
}

struct AccountAgeEnvelope: Decodable {
    let age: AccountAge
}

struct BirthMonthRequest: Encodable {
    let birthYear: Int
    let birthMonth: Int
}

struct AgeSignalRequest: Encodable {
    let source: String
    let result: String
}
