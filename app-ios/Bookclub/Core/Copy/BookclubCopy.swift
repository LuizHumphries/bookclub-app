import Foundation
import SwiftUI

/// Every user-facing string in the app.
///
/// Rules, from `design-system/foundations.md` and the copy pass:
/// - Sentence case. Second person. Buttons name the action in 1–3 words.
/// - Errors say what to do next, never just what failed.
/// - A field's label is persistent; the placeholder is an example, never a repeat
///   of the label.
/// - The reader's own collection is a **library** (`biblioteca`), never a "shelf".
struct BookclubCopy {
    let language: AppLanguage

    func localized(_ english: String, _ portuguese: String) -> String {
        language == .englishUS ? english : portuguese
    }
}
