import Foundation
import Observation

struct AddUserBookRequest: Encodable {
    let source: String
    let externalId: String
    /// The server rejects a repeat of this value, so it is the reader's protection
    /// against a double tap landing two copies of the same book.
    let clientMutationId: String
}

/// Books search and "add to my library". Both endpoints are bearer-only, and the API —
/// never the app — holds the Google Books credentials.
@MainActor
final class BookSearchService {
    private let client: APIClient

    init(client: APIClient) {
        self.client = client
    }

    /// `limit` is capped at 40 by the contract; 20 is one comfortable screenful.
    func search(query: String, page: Int, limit: Int = 20) async throws -> BookSearchPage {
        try await client.get(
            path: "v1/books/search",
            query: [
                URLQueryItem(name: "query", value: query),
                URLQueryItem(name: "page", value: String(page)),
                URLQueryItem(name: "limit", value: String(limit))
            ],
            response: BookSearchPage.self,
            authenticated: true
        ).value
    }

    func communityNotes(
        bookID: String,
        page: Int,
        limit: Int = 20,
        kind: UserBookAnnotationKind? = nil
    ) async throws -> CommunityNotesPage {
        let safeID = bookID.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed.subtracting(CharacterSet(charactersIn: "/"))) ?? bookID
        return try await client.get(
            path: "v1/books/\(safeID)/community-notes",
            query: [
                URLQueryItem(name: "page", value: String(page)),
                URLQueryItem(name: "limit", value: String(limit))
            ] + (kind.map { [URLQueryItem(name: "kind", value: $0.rawValue)] } ?? []),
            cachePolicy: .reloadIgnoringLocalCacheData,
            response: CommunityNotesPage.self,
            authenticated: true
        ).value
    }

    /// `200` means the reader already had it, `201` that it was just created. Both answer
    /// with the user-book, which is what the shelf and the book screen need.
    func addToLibrary(source: String, externalId: String, mutationID: String) async throws -> APIUserBook {
        try await client.post(
            path: "v1/user-books",
            body: AddUserBookRequest(source: source, externalId: externalId, clientMutationId: mutationID),
            response: APIUserBook.self,
            authenticated: true
        ).value
    }
}

// MARK: - Screen state
