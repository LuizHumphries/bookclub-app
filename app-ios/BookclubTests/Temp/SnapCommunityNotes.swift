import SwiftUI
import XCTest
@testable import Bookclub

@MainActor
final class SnapCommunityNotesTemp: XCTestCase {
    nonisolated private static func note(_ i: Int, kind: String, restricted: Bool = false, long: Bool = false) -> String {
        let text = restricted ? "null" : "\"" + (long ? String(repeating: "Uma resenha longa sobre o livro. ", count: 20) : "Nota numero \(i) sobre o livro.") + "\""
        return "{\"noteId\":\"\(kind)-\(i)\",\"text\":\(text),\"restricted\":\(restricted),\"createdAt\":\"2026-08-16T19:30:00Z\",\"updatedAt\":\"2026-08-16T19:30:00Z\",\"kind\":\"\(kind)\"}"
    }

    private func services(empty: Bool = false, fail: Bool = false) throws -> BookCommunityServices {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("token")
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        MockURLProtocol.requestHandler = { @Sendable request in
            let q = URLComponents(url: request.url!, resolvingAgainstBaseURL: false)!.queryItems ?? []
            let kind = q.first { $0.name == "kind" }?.value ?? "note"
            let page = Int(q.first { $0.name == "page" }?.value ?? "1") ?? 1
            if fail {
                return (HTTPURLResponse(url: request.url!, statusCode: 500, httpVersion: nil, headerFields: nil)!, Data("{}".utf8))
            }
            var items: [String] = []
            var total = 0
            if !empty {
                if kind == "review" {
                    items = [Self.note(1, kind: "review", long: true), Self.note(2, kind: "review")]
                    total = 2
                } else {
                    items = (1...5).map { Self.note($0 + (page - 1) * 5, kind: "note", restricted: $0 == 2) }
                    total = 12
                }
            }
            let body = "{\"page\":\(page),\"limit\":5,\"hasNextPage\":\(total > page * 5),\"total\":\(total),\"items\":[\(items.joined(separator: ","))]}"
            return (HTTPURLResponse(url: request.url!, statusCode: 200, httpVersion: nil, headerFields: nil)!, Data(body.utf8))
        }
        let client = APIClient(
            baseURL: URL(string: "https://example.com")!,
            session: URLSession(configuration: configuration),
            tokenStore: tokenStore
        )
        return BookCommunityServices(notes: BookSearchService(client: client), safety: ClubContractService(client: client))
    }

    private func run(_ name: String, mode: Int, tab: UserBookAnnotationKind = .note, empty: Bool = false, fail: Bool = false, settle: TimeInterval = 1.2) throws {
        CommunityNotesSnapHook.mode = mode
        CommunityNotesSnapHook.tab = tab
        let svc = try services(empty: empty, fail: fail)
        Snap.capture(name, size: CGSize(width: 390, height: 1000), settle: settle) { _, _ in
            CommunityNotesSection(bookID: "b1", services: svc)
                .padding(16)
        }
        CommunityNotesSnapHook.mode = 0
        CommunityNotesSnapHook.tab = .note
    }

    func testSnapshots() throws {
        CommunityNotesSnapHook.review = try JSONDecoder().decode(CommunityNote.self, from: Data(Self.note(9, kind: "review", long: true).utf8))
        try run("cn-inline-notes", mode: 0)
        try run("cn-inline-reviews", mode: 0, tab: .review)
        try run("cn-empty", mode: 0, empty: true)
        try run("cn-fail", mode: 0, fail: true)
        try run("cn-sheet-notes", mode: 1)
        try run("cn-sheet-reviews", mode: 1, tab: .review)
        try run("cn-review-sheet", mode: 2)
    }
}
