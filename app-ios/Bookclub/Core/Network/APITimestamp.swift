import Foundation

/// The API sends timestamps with or without fractional seconds. One formatter handles
/// only one of those, so both are kept.
enum APITimestamp {
    /// Formatters are read-only after this closure and `ISO8601DateFormatter` parses on
    /// the calling thread, so sharing one is safe — the compiler cannot see that.
    nonisolated(unsafe) private static let withFraction: ISO8601DateFormatter = {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        return formatter
    }()

    nonisolated(unsafe) private static let plain = ISO8601DateFormatter()

    static func parse(_ text: String?) -> Date? {
        guard let text else { return nil }
        return withFraction.date(from: text) ?? plain.date(from: text)
    }
}
