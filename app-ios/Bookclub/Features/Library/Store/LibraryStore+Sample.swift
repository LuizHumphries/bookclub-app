import Foundation

#if DEBUG
extension LibraryStore {
    /// Sample content for design work. Launch with `BOOKCLUB_SAMPLE_DATA=1` to render
    /// the populated states without a signed-in session. Compiled out of release.
    static var launchOverride: LibraryStore? {
        guard ProcessInfo.processInfo.environment["BOOKCLUB_SAMPLE_DATA"] == "1" else {
            return nil
        }
        return sample
    }

    static var sample: LibraryStore {
        // One real cover URL, checked by eye. The rest fall back to the typeset cover,
        // which is what a book with no art shows anyway.
        let orgulho = debugBook(
            id: "b1", title: "Orgulho e preconceito", author: "Jane Austen", pages: 424,
            cover: "https://books.google.com/books/content"
                + "?printsec=frontcover&img=1&zoom=3&id=s1gVAAAAYAAJ"
        )
        let dorian = debugBook(
            id: "b2", title: "O retrato de Dorian Gray", author: "Oscar Wilde", pages: 288
        )
        let frankenstein = debugBook(
            id: "b3", title: "Frankenstein", author: "Mary Shelley", pages: 280
        )
        let bailarina = debugBook(
            id: "b4", title: "A bailarina e o mar", author: "Clarice Lispector", pages: 192
        )

        return LibraryStore(
            books: [
                debugEntry(
                    id: "u1", book: orgulho, page: 132, status: .reading, rating: 4,
                    notes: ["Elizabeth diz o que pensa e isso muda tudo.", "Cap. 34 relido duas vezes."]
                ),
                debugEntry(id: "u2", book: dorian, page: 96, status: .reading),
                debugEntry(id: "u3", book: frankenstein, page: 280, status: .completed, rating: 5),
                debugEntry(id: "u4", book: bailarina, page: 0, status: nil)
            ],
            clubs: [
                ClubSummary(
                    id: "c1", name: "Clássicos às quintas", memberCount: 7, isOwner: true,
                    reading: ClubReading(
                        book: BookSummary(dorian), targetPage: 180, readerPage: 96, readerCount: 3
                    ),
                    description: "Um capítulo por quinta-feira.", bookCount: 4
                ),
                ClubSummary(id: "c2", name: "Turma da tarde", memberCount: 4, isOwner: false, reading: nil)
            ]
        )
    }

    private static let debugTimestamp = "2026-08-16T19:30:00Z"

    private static func debugBook(
        id: String,
        title: String,
        author: String,
        pages: Int,
        cover: String? = nil
    ) -> APIBook {
        APIBook(
            id: id, source: "google_books", externalId: id, title: title, subtitle: nil,
            description: nil, authors: [author], pageCount: pages, publisher: "Companhia",
            publishedDate: "1913", mainCategory: nil, categories: [], coverImageUrl: cover,
            language: "pt", averageRating: nil, ratingsCount: nil
        )
    }

    private static func debugEntry(
        id: String,
        book: APIBook,
        page: Int,
        status: ReadingStatus?,
        rating: Double? = nil,
        notes: [String] = []
    ) -> LibraryBook {
        LibraryBook(
            userBook: APIUserBook(
                id: id, origin: "personal", rating: rating, notes: notes,
                createdAt: debugTimestamp, updatedAt: debugTimestamp, book: book
            ),
            record: status.map { status in
                APIReadingRecord(
                    id: "r-" + id, userBookId: id, status: status, currentPage: page,
                    totalPagesSnapshot: book.pageCount, startedAt: debugTimestamp,
                    completedAt: status == .completed ? debugTimestamp : nil,
                    updatedAt: debugTimestamp, book: book
                )
            }
        )
    }
}
#endif
