import Foundation

/// One previous reading, already localized.
struct PersonalBookHistoryItem: Identifiable {
    let id: String
    let period: String
    let detail: String
    let deleteLabel: String
}
