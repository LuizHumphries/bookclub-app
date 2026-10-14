import Foundation

/// A catalogue book. The same shape arrives inside a `UserBook` and inside a
/// `ReadingRecord`, so it is decoded once.
struct APIBook: Decodable, Hashable, Sendable {
    let id: String
    let source: String
    let externalId: String?
    let title: String
    let subtitle: String?
    let description: String?
    let authors: [String]
    let pageCount: Int
    let publisher: String
    let publishedDate: String?
    let mainCategory: String?
    let categories: [String]
    let coverImageUrl: String?
    let language: String?
    let averageRating: BookSearchItem.Rating?
    let ratingsCount: Int?
    /// Bookclub readers' rating of this book, absent until someone has rated it.
    var communityRating: CommunityRating? = nil
    var isbn10: String? = nil
    var isbn13: String? = nil

    var authorLine: String {
        authors.isEmpty ? publisher : authors.joined(separator: ", ")
    }

    /// Google serves some rows over http, which App Transport Security drops. Same
    /// upgrade the search rows do — without it a book loses its art on the way in.
    var coverURL: URL? {
        guard let coverImageUrl, !coverImageUrl.isEmpty else { return nil }
        if coverImageUrl.hasPrefix("http://") {
            return URL(string: "https://" + coverImageUrl.dropFirst("http://".count))
        }
        return URL(string: coverImageUrl)
    }

    /// The year alone. `publishedDate` arrives as `2019`, `2019-04` or `2019-04-23`
    /// depending on what Google knows, and no screen here shows more than the year.
    var publishedYear: String? {
        guard let publishedDate, publishedDate.count >= 4 else { return nil }
        return String(publishedDate.prefix(4))
    }
}
