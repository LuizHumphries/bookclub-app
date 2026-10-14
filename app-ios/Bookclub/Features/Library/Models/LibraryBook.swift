import Foundation

/// One book on the reader's shelf, with whatever progress it has.
///
/// `record` is nil for a book that was added and never opened. That is a real state, not
/// missing data: the API only creates a reading record when the reader starts reading.
struct LibraryBook: Identifiable, Hashable, Sendable {
    var userBook: APIUserBook
    var record: APIReadingRecord?
    /// All passes returned by the API, including the current one. A completed pass stays
    /// here when a reader starts another pass of the same book.
    var history: [APIReadingRecord] = []

    var id: String { userBook.id }
    var book: APIBook { userBook.book }
    var title: String { book.title }
    var author: String { book.authorLine }
    var coverURL: URL? { book.coverURL }
    var rating: Double? { userBook.rating }
    var noteAnnotations: [APIUserBookAnnotation] { userBook.annotations ?? [] }
    /// A reader may have at most one review per book; it is listed apart from the notes.
    var reviewAnnotation: APIUserBookAnnotation? { noteAnnotations.first { $0.kind == .review } }
    var notes: [String] {
        if let annotations = userBook.annotations {
            return annotations.filter { $0.kind == .note }.compactMap(\.text)
        }
        return userBook.notes ?? []
    }
    var notesLoaded: Bool { userBook.annotations != nil || userBook.notes != nil }

    /// The record's snapshot wins: a catalogue correction must not move the finish line
    /// out from under a reader who has been counting towards it.
    var pageCount: Int { record?.pageCount ?? book.pageCount }
    var currentPage: Int { record?.currentPage ?? 0 }
    var status: ReadingStatus? { record?.status }
    var hasStarted: Bool { record != nil }
    /// The API represents a book that has not been opened with no reading record. The
    /// product names that state explicitly so it can be filtered and shown consistently.
    var isWantToRead: Bool { record == nil }
    var isFinished: Bool { record?.status == .completed }

    /// All category keys belong to the Book, never to a selected reading record.
    var categoryKeys: Set<String> {
        Set(book.categories.compactMap { category in
            let trimmed = category.trimmingCharacters(in: .whitespacesAndNewlines)
            return trimmed.isEmpty ? nil : libraryNormalizedKey(trimmed)
        })
    }

    func categoryOptions(copy: BookclubCopy) -> [LibraryCategoryOption] {
        let trimmed = book.categories.compactMap { value -> String? in
            let value = value.trimmingCharacters(in: .whitespacesAndNewlines)
            return value.isEmpty ? nil : value
        }
        return LibraryCategoryOption.options(fromRawCategories: trimmed, copy: copy)
    }

    /// The date used by the library date filter. A completed current record uses its
    /// selected completion instant; every other current status uses the UserBook's
    /// creation instant. Older completed passes are deliberately not scanned.
    var selectedLibraryDate: Date? {
        if record?.status == .completed {
            return APITimestamp.parse(record?.completedAt)
        }
        return APITimestamp.parse(userBook.createdAt)
    }

    var previousReadings: [APIReadingRecord] {
        readingRecords.filter { $0.id != record?.id }
    }

    private var readingRecords: [APIReadingRecord] {
        var records = history
        if let record, !records.contains(where: { $0.id == record.id }) {
            records.append(record)
        }
        return records.sorted {
            (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                > (APITimestamp.parse($1.updatedAt) ?? .distantPast)
        }
    }

    /// Clamped, because a corrected page count can leave a record past its own end.
    var fraction: Double {
        guard pageCount > 0 else { return 0 }
        return min(1, max(0, Double(currentPage) / Double(pageCount)))
    }

    /// When this book last moved, for ordering the shelf. Progress is newer news than
    /// the copy itself, so the record wins when there is one.
    var lastActivity: Date? {
        ([userBook.updatedAt] + history.map(\.updatedAt) + [record?.updatedAt].compactMap { $0 })
            .compactMap(APITimestamp.parse)
            .max()
    }

    /// Ready to be picked up: reading, paused, or never opened. Finished and abandoned
    /// books are done — Home does not offer them back.
    var isOpen: Bool {
        switch status {
        case .none, .reading, .paused, .unknown: true
        case .completed, .abandoned: false
        }
    }
}
