import Foundation

struct LibraryQuery: Hashable, Sendable {
    var sort: LibrarySortOption = .latestActivity
    var genre: LibraryGenreFilter = .all
    var date: LibraryDateFilter = .all
    var plannedYear: LibraryPlannedYearFilter = .any

    /// Sorting changes order only. Genre, date and planned year are the filters that can make
    /// an otherwise populated status view have no results.
    var hasContentFilters: Bool {
        genre != .all || date != .all || plannedYear != .any
    }

    var withoutContentFilters: LibraryQuery {
        var query = self
        query.genre = .all
        query.date = .all
        query.plannedYear = .any
        return query
    }

    static func categoryOptions(
        from books: [LibraryBook],
        copy: BookclubCopy
    ) -> [LibraryCategoryOption] {
        let categories = books.flatMap { $0.book.categories.compactMap { value -> String? in
            let trimmed = value.trimmingCharacters(in: .whitespacesAndNewlines)
            return trimmed.isEmpty ? nil : trimmed
        } }
        return LibraryCategoryOption.options(fromRawCategories: categories, copy: copy)
    }

    func applying(to books: [LibraryBook], filter: LibraryFilter, calendar: Calendar = .current) -> [LibraryBook] {
        let filtered = books.filter { entry in
            let statusMatches = filter.matches(entry)

            guard statusMatches else { return false }
            switch genre {
            case .all:
                break
            case .unknown:
                guard entry.categoryKeys.isEmpty else { return false }
            case let .category(key):
                guard entry.categoryKeys.contains(key) else { return false }
            }
            guard plannedYear.matches(entry.userBook.plannedYear) else { return false }
            return date.matches(entry.selectedLibraryDate, calendar: calendar)
        }

        return filtered.sorted { lhs, rhs in
            switch sort {
            case .latestActivity:
                return LibraryQuery.compareDates(lhs.lastActivity, rhs.lastActivity, descending: true, ids: (lhs.id, rhs.id))
            case .dateAdded:
                return LibraryQuery.compareDates(
                    APITimestamp.parse(lhs.userBook.createdAt),
                    APITimestamp.parse(rhs.userBook.createdAt),
                    descending: true,
                    ids: (lhs.id, rhs.id)
                )
            case .titleAZ:
                return LibraryQuery.compareText(lhs.title, rhs.title, descending: false, ids: (lhs.id, rhs.id))
            case .titleZA:
                return LibraryQuery.compareText(lhs.title, rhs.title, descending: true, ids: (lhs.id, rhs.id))
            }
        }
    }

    private static func compareDates(_ lhs: Date?, _ rhs: Date?, descending: Bool, ids: (String, String)) -> Bool {
        switch (lhs, rhs) {
        case let (left?, right?):
            if left != right { return descending ? left > right : left < right }
        case (_?, nil): return true
        case (nil, _?): return false
        case (nil, nil): break
        }
        return ids.0 < ids.1
    }

    private static func compareText(_ lhs: String, _ rhs: String, descending: Bool, ids: (String, String)) -> Bool {
        let left = libraryNormalizedKey(lhs)
        let right = libraryNormalizedKey(rhs)
        if left != right { return descending ? left > right : left < right }
        return ids.0 < ids.1
    }
}

func libraryNormalizedKey(_ value: String) -> String {
    let decomposed = value.decomposedStringWithCompatibilityMapping
    let withoutMarks = decomposed.unicodeScalars.filter { !CharacterSet.nonBaseCharacters.contains($0) }
    return String(String.UnicodeScalarView(withoutMarks))
        .folding(options: [.caseInsensitive], locale: Locale(identifier: "en_US_POSIX"))
        .split(whereSeparator: { $0.isWhitespace })
        .joined(separator: " ")
}

/// Filters the shelf by the year a Want-to-read book is planned for.
enum LibraryPlannedYearFilter: Hashable, Sendable {
    case any
    case none
    case year(Int)

    func matches(_ plannedYear: Int?) -> Bool {
        switch self {
        case .any: return true
        case .none: return plannedYear == nil
        case let .year(year): return plannedYear == year
        }
    }
}
