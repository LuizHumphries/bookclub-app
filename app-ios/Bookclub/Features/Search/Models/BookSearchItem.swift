import Foundation
import Observation

/// One row of `GET /v1/books/search`. The endpoint answers with local catalogue rows and
/// Google Books rows in the same list, told apart by `source`.
///
/// Only the fields the screen draws are decoded; the response carries ISBNs, categories
/// and a description that nothing on this screen shows yet.
struct BookSearchItem: Identifiable, Equatable, Sendable, Decodable {
    /// Present only for rows the API already stores. Google Books rows arrive with
    /// `externalId` and no `id`, so identity falls back to that.
    let bookID: String?
    let source: Source
    let externalId: String?
    let title: String
    let subtitle: String?
    let authors: [String]
    let pageCount: Int?
    let publisher: String
    let coverImageUrl: String?
    let averageRating: Rating?
    let ratingsCount: Int?
    let description: String?
    let publishedDate: String?
    let mainCategory: String?
    let categories: [String]
    let language: String?
    let isbn10: String?
    let isbn13: String?
    /// Bookclub readers' own rating. Absent when nobody has rated the book; the API never
    /// sends a zero-voter value, so presence alone decides whether the element is drawn.
    var communityRating: CommunityRating?
    /// Whether the API already stores this row. Older payloads omit it, which reads as
    /// "unknown", not "stored": community notes are only offered when it is true.
    let existsLocally: Bool?

    enum Source: Equatable, Decodable, Sendable {
        case googleBooks
        case openLibrary
        case manual
        case unknown(String)

        var isProvider: Bool {
            switch self {
            case .googleBooks, .openLibrary: true
            case .manual, .unknown: false
            }
        }

        /// Provider rows only; a manual or unrecognised source never reaches a write body.
        static func isProvider(wireValue: String) -> Bool {
            Source(wireValue: wireValue).isProvider
        }

        init(wireValue: String) {
            switch wireValue {
            case "google_books": self = .googleBooks
            case "open_library": self = .openLibrary
            case "manual": self = .manual
            default: self = .unknown(wireValue)
            }
        }

        var rawValue: String {
            switch self {
            case .googleBooks: "google_books"
            case .openLibrary: "open_library"
            case .manual: "manual"
            case let .unknown(value): value
            }
        }

        init(from decoder: any Decoder) throws {
            self.init(wireValue: try decoder.singleValueContainer().decode(String.self))
        }
    }

    var id: String { bookID ?? externalId ?? title }

    var readableDescription: String? {
        BookDescriptionFormatter.plainText(from: description)
    }

    var authorLine: String {
        authors.isEmpty ? publisher : authors.joined(separator: ", ")
    }

    func matchesAuthor(_ author: String) -> Bool {
        let expected = Self.normalizedAuthor(author)
        guard !expected.isEmpty else { return false }
        return authors.contains { Self.normalizedAuthor($0) == expected }
    }

    var publishedYear: String? {
        guard let publishedDate, publishedDate.count >= 4 else { return nil }
        return String(publishedDate.prefix(4))
    }

    var isbnLine: String? {
        let values = [isbn13, isbn10].compactMap { $0 }.filter { !$0.isEmpty }
        return values.isEmpty ? nil : values.joined(separator: " / ")
    }

    /// Google serves cover art over http on some rows, which App Transport Security
    /// drops. Upgrading the scheme is the difference between art and a typeset fallback.
    var coverURL: URL? {
        guard let coverImageUrl, !coverImageUrl.isEmpty else { return nil }
        if coverImageUrl.hasPrefix("http://") {
            return URL(string: "https://" + coverImageUrl.dropFirst("http://".count))
        }
        return URL(string: coverImageUrl)
    }

    /// The write endpoints re-resolve the book through its provider, so only provider
    /// rows can be added. A manual row — one someone typed into the catalogue by hand —
    /// cannot be added through them.
    var isAddable: Bool {
        source.isProvider && !(externalId ?? "").isEmpty
    }

    private static func normalizedAuthor(_ author: String) -> String {
        author
            .folding(
                options: [.caseInsensitive, .diacriticInsensitive],
                locale: Locale(identifier: "en_US_POSIX")
            )
            .unicodeScalars
            .filter(CharacterSet.alphanumerics.contains)
            .map(String.init)
            .joined()
    }

    /// The API sends this as a number for its own rows and as a string for Google's.
    struct Rating: Hashable, Sendable, Decodable {
        let value: Double

        init(from decoder: any Decoder) throws {
            let container = try decoder.singleValueContainer()
            if let number = try? container.decode(Double.self) {
                value = number
            } else if let text = try? container.decode(String.self), let parsed = Double(text) {
                value = parsed
            } else {
                throw DecodingError.typeMismatch(
                    Double.self,
                    .init(codingPath: decoder.codingPath, debugDescription: "Rating was neither number nor numeric string")
                )
            }
        }
    }

    private enum CodingKeys: String, CodingKey {
        case bookID = "id"
        case source
        case externalId
        case title
        case subtitle
        case authors
        case pageCount
        case publisher
        case coverImageUrl
        case averageRating
        case ratingsCount
        case description
        case publishedDate
        case mainCategory
        case categories
        case language
        case isbn10
        case isbn13
        case communityRating
        case existsLocally
    }

    init(from decoder: any Decoder) throws {
        let container = try decoder.container(keyedBy: CodingKeys.self)
        bookID = try container.decodeIfPresent(String.self, forKey: .bookID)
        source = try container.decode(Source.self, forKey: .source)
        externalId = try container.decodeIfPresent(String.self, forKey: .externalId)
        title = try container.decode(String.self, forKey: .title)
        subtitle = try container.decodeIfPresent(String.self, forKey: .subtitle)
        authors = try container.decodeIfPresent([String].self, forKey: .authors) ?? []
        pageCount = try container.decodeIfPresent(Int.self, forKey: .pageCount)
        publisher = try container.decodeIfPresent(String.self, forKey: .publisher) ?? ""
        coverImageUrl = try container.decodeIfPresent(String.self, forKey: .coverImageUrl)
        averageRating = try container.decodeIfPresent(Rating.self, forKey: .averageRating)
        ratingsCount = try container.decodeIfPresent(Int.self, forKey: .ratingsCount)
        description = try container.decodeIfPresent(String.self, forKey: .description)
        publishedDate = try container.decodeIfPresent(String.self, forKey: .publishedDate)
        mainCategory = try container.decodeIfPresent(String.self, forKey: .mainCategory)
        categories = try container.decodeIfPresent([String].self, forKey: .categories) ?? []
        language = try container.decodeIfPresent(String.self, forKey: .language)
        isbn10 = try container.decodeIfPresent(String.self, forKey: .isbn10)
        isbn13 = try container.decodeIfPresent(String.self, forKey: .isbn13)
        communityRating = try container.decodeIfPresent(CommunityRating.self, forKey: .communityRating)
        existsLocally = try container.decodeIfPresent(Bool.self, forKey: .existsLocally)
    }

    /// Same row with another community rating, used when a fresher read of the book
    /// supersedes what a cached search page said.
    func replacingCommunityRating(_ rating: CommunityRating?) -> BookSearchItem {
        var copy = self
        copy.communityRating = rating
        return copy
    }
}

extension BookSearchItem {
    /// A library book shown on the shared book-details page. The row is already stored, so
    /// the community notes and the "added" state resolve from its id.
    init(book: APIBook) {
        bookID = book.id
        source = Source(wireValue: book.source)
        externalId = book.externalId
        title = book.title
        subtitle = book.subtitle
        authors = book.authors
        pageCount = book.pageCount > 0 ? book.pageCount : nil
        publisher = book.publisher
        coverImageUrl = book.coverImageUrl
        averageRating = book.averageRating
        ratingsCount = book.ratingsCount
        description = book.description
        publishedDate = book.publishedDate
        mainCategory = book.mainCategory
        categories = book.categories
        language = book.language
        isbn10 = book.isbn10
        isbn13 = book.isbn13
        communityRating = book.communityRating
        existsLocally = true
    }
}
