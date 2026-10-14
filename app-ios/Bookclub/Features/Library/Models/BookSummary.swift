import Foundation

struct BookSummary: Identifiable, Hashable, Sendable {
    let id: String
    let title: String
    let author: String
    /// Google Books supplies these. Nil forever for a book Google has no art for —
    /// `BookclubCover` typesets a fallback.
    let coverURL: URL?
    let pageCount: Int?

    init(id: String, title: String, author: String, coverURL: URL?, pageCount: Int?) {
        self.id = id
        self.title = title
        self.author = author
        self.coverURL = coverURL
        self.pageCount = pageCount
    }

    init(_ book: APIBook) {
        self.init(
            id: book.id,
            title: book.title,
            author: book.authorLine,
            coverURL: book.coverURL,
            pageCount: book.pageCount > 0 ? book.pageCount : nil
        )
    }
}
