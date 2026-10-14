import SwiftUI
import XCTest
@testable import Bookclub

@MainActor
enum SnapFix {
    static let ts = "2026-08-16T19:30:00Z"

    static func book(id: String, title: String, author: String, pages: Int) -> APIBook {
        APIBook(
            id: id, source: "google_books", externalId: id, title: title, subtitle: nil,
            description: nil, authors: [author], pageCount: pages, publisher: "Companhia",
            publishedDate: "1913", mainCategory: nil, categories: [], coverImageUrl: nil,
            language: "pt", averageRating: nil, ratingsCount: nil
        )
    }

    static func entry(id: String, book: APIBook, page: Int, status: ReadingStatus?, rating: Double? = nil, notes: [String] = []) -> LibraryBook {
        LibraryBook(
            userBook: APIUserBook(id: id, origin: "personal", rating: rating, notes: notes, createdAt: ts, updatedAt: ts, book: book),
            record: status.map { status in
                APIReadingRecord(
                    id: "r-" + id, userBookId: id, status: status, currentPage: page,
                    totalPagesSnapshot: book.pageCount, startedAt: ts,
                    completedAt: status == .completed ? ts : nil, updatedAt: ts, book: book)
            }
        )
    }

    static var books: [LibraryBook] {
        let a = book(id: "b1", title: "Orgulho e preconceito", author: "Jane Austen", pages: 424)
        let b = book(id: "b2", title: "O retrato de Dorian Gray", author: "Oscar Wilde", pages: 288)
        let c = book(id: "b3", title: "Frankenstein", author: "Mary Shelley", pages: 280)
        let d = book(id: "b4", title: "A bailarina e o mar", author: "Clarice Lispector", pages: 192)
        return [
            entry(id: "u1", book: a, page: 132, status: .reading, rating: 4, notes: ["Elizabeth diz o que pensa.", "Cap. 34 relido."]),
            entry(id: "u2", book: b, page: 96, status: .reading),
            entry(id: "u3", book: c, page: 280, status: .completed, rating: 5),
            entry(id: "u4", book: d, page: 0, status: nil),
            entry(id: "u5", book: book(id: "b5", title: "Dom Casmurro", author: "Machado de Assis", pages: 256), page: 40, status: .paused),
        ]
    }

    static var clubs: [ClubSummary] {
        let dorian = book(id: "b2", title: "O retrato de Dorian Gray", author: "Oscar Wilde", pages: 288)
        return [
            ClubSummary(
                id: "c1", name: "Classicos as quintas", memberCount: 7, isOwner: true,
                reading: ClubReading(book: BookSummary(dorian), targetPage: 180, readerPage: 96, readerCount: 3),
                description: "Um capitulo por quinta-feira.", bookCount: 4),
            ClubSummary(id: "c2", name: "Turma da tarde", memberCount: 4, isOwner: false, reading: nil),
        ]
    }

    static var fullStore: LibraryStore { LibraryStore(books: books, clubs: clubs) }
    static var emptyStore: LibraryStore { LibraryStore() }
    static var singleStore: LibraryStore { LibraryStore(books: [books[0], books[2]], clubs: [clubs[0]]) }
}

@MainActor
struct SnapStreakService: StreakFetching {
    func getStats() async throws -> ReadingStreakStats {
        ReadingStreakStats(timeZone: "UTC", asOfDate: "2026-10-14", currentStreak: 12, longestStreak: 30, flameTier: .none)
    }
    func getCalendar(from: CalendarDay, to: CalendarDay) async throws -> ReadingCalendarResponse {
        let json = """
        {"days":[{"date":"2026-10-01","books":[{"bookId":"b1","title":"Orgulho","coverUrl":null}],"moreCount":0,"pagesAdvanced":20},
        {"date":"2026-10-02","books":[{"bookId":"b1","title":"Orgulho","coverUrl":null}],"moreCount":0,"pagesAdvanced":12},
        {"date":"2026-10-03","books":[{"bookId":"b1","title":"Orgulho","coverUrl":null},{"bookId":"b2","title":"Dorian","coverUrl":null}],"moreCount":1,"pagesAdvanced":33},
        {"date":"2026-10-13","books":[{"bookId":"b2","title":"Dorian","coverUrl":null}],"moreCount":0,"pagesAdvanced":8}]}
        """
        return try JSONDecoder().decode(ReadingCalendarResponse.self, from: Data(json.utf8))
    }
}

@MainActor
struct SnapBadgesService: BadgesFetching {
    let response: BadgesResponse
    func getBadges() async throws -> BadgesResponse { response }
    @MainActor static func store(_ name: String = "partialEarned") async throws -> BadgesStore {
        let url = URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent().deletingLastPathComponent().deletingLastPathComponent()
            .deletingLastPathComponent()
            .appendingPathComponent("fixtures/product/badges-response.json")
        struct Doc: Decodable { let responses: [String: BadgesResponse] }
        let doc = try JSONDecoder().decode(Doc.self, from: Data(contentsOf: url))
        let store = BadgesStore(service: SnapBadgesService(response: doc.responses[name]!))
        await store.refresh()
        return store
    }
}
