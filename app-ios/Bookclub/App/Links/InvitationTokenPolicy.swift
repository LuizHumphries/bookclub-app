import Foundation
import Observation
import SwiftUI

enum InvitationTokenPolicy {
    static let minimumLength = 32
    static let maximumLength = 256

    static func isValid(_ token: String) -> Bool {
        guard (minimumLength...maximumLength).contains(token.count) else {
            return false
        }

        return token.unicodeScalars.allSatisfy { scalar in
            switch scalar.value {
            case 48...57, 65...90, 97...122, 45, 95:
                return true
            default:
                return false
            }
        }
    }

    /// Manual paste may contain harmless surrounding whitespace. URL parsing never
    /// trims, because accepting a transformed link would make the URL grammar differ
    /// from the backend route grammar.
    static func normalizedManualValue(_ rawValue: String) -> String? {
        let value = rawValue.trimmingCharacters(in: .whitespacesAndNewlines)
        return isValid(value) ? value : nil
    }
}
