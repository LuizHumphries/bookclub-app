import Foundation

/// The library filter. Want-to-read is the API's no-record state: adding a UserBook puts it
/// here until the reader opens a first reading record.
///
/// The case order is the chip order, and it is the order a book moves through: not opened
/// yet is behind the two live states because a reader comes here to find what they were
/// already reading.
enum LibraryFilter: String, CaseIterable, Hashable, Identifiable, Sendable {
    case reading
    case paused
    case onTheGo = "on_the_go"
    case wantToRead = "want_to_read"
    case finished
    case all

    var id: String { rawValue }

    /// The one status predicate. The Library list and the Home stat counts both read it,
    /// so a tile can never promise a different number of books than its filter shows.
    func matches(_ entry: LibraryBook) -> Bool {
        switch self {
        case .all: return true
        case .reading: return entry.status == .reading || entry.status == .unknown
        case .paused: return entry.status == .paused
        case .onTheGo: return LibraryFilter.reading.matches(entry) || LibraryFilter.paused.matches(entry)
        case .wantToRead: return entry.isWantToRead
        case .finished: return entry.isFinished
        }
    }
}

enum LibrarySortOption: String, CaseIterable, Hashable, Identifiable, Sendable {
    case latestActivity
    case dateAdded
    case titleAZ
    case titleZA

    var id: String { rawValue }
}

enum LibraryGenreFilter: Hashable, Sendable {
    case all
    case unknown
    /// The value is the normalized category key, not its localized/display label.
    case category(String)
}

struct LibraryCategoryOption: Identifiable, Hashable, Sendable {
    let key: String
    let label: String
    var id: String { key }

    /// The filter's genre list. The key stays the normalized English subject the API
    /// sent, because it is what a saved filter and a book's own categories are matched
    /// on; only the label is localized, and it sorts in the reader's language.
    static func options(
        fromRawCategories categories: [String],
        copy: BookclubCopy
    ) -> [LibraryCategoryOption] {
        let options = Dictionary(grouping: categories, by: libraryNormalizedKey)
            .compactMap { key, values -> LibraryCategoryOption? in
                guard let raw = values.sorted().first else { return nil }
                return LibraryCategoryOption(key: key, label: copy.libraryCategoryLabel(for: raw))
            }
        return options.sorted { left, right in
            left.label == right.label
                ? left.key < right.key
                : left.label.localizedCaseInsensitiveCompare(right.label) == .orderedAscending
        }
    }
}

enum LibraryDateFilter: Hashable, Sendable {
    case all
    case year(Int)
    case custom(start: Date, end: Date)

    var isCustom: Bool {
        if case .custom = self { return true }
        return false
    }

    func matches(_ date: Date?, calendar: Calendar = .current) -> Bool {
        guard case .all = self else {
            guard let date else { return false }
            switch self {
            case .all:
                return true
            case let .year(year):
                return calendar.component(.year, from: date) == year
            case let .custom(start, end):
                let startDay = calendar.startOfDay(for: start)
                let endDay = calendar.startOfDay(for: end)
                guard let exclusiveEnd = calendar.date(byAdding: .day, value: 1, to: endDay) else {
                    return false
                }
                return date >= startDay && date < exclusiveEnd
            }
        }
        return true
    }
}
