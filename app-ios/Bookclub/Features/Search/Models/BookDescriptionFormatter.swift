import Foundation
import Observation

enum BookDescriptionFormatter {
    /// Google Books descriptions are plain text for some records and HTML fragments
    /// for others. Convert both to the same readable copy before SwiftUI sees them.
    static func plainText(from rawValue: String?) -> String? {
        guard let rawValue else { return nil }
        let trimmed = rawValue.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }

        let decoded: String
        if let data = trimmed.data(using: .utf8),
           let attributed = try? NSAttributedString(
               data: data,
               options: [
                   .documentType: NSAttributedString.DocumentType.html,
                   .characterEncoding: String.Encoding.utf8.rawValue
               ],
               documentAttributes: nil
           ) {
            decoded = attributed.string
        } else {
            decoded = trimmed.replacingOccurrences(
                of: "<[^>]*>",
                with: "",
                options: .regularExpression
            )
        }

        let paragraphs = decoded
            .replacingOccurrences(of: "\u{00A0}", with: " ")
            .components(separatedBy: .newlines)
            .map { paragraph in
                paragraph
                    .replacingOccurrences(
                        of: "[\\t ]+",
                        with: " ",
                        options: .regularExpression
                    )
                    .trimmingCharacters(in: .whitespacesAndNewlines)
            }
            .filter { !$0.isEmpty }

        let result = paragraphs.joined(separator: "\n\n")
        return result.isEmpty ? nil : result
    }
}
