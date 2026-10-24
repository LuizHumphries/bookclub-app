import XCTest
@testable import Bookclub

final class BookSourceTests: XCTestCase {
    private func item(source: String, externalId: String? = "x1") throws -> BookSearchItem {
        let id = externalId.map { #","externalId":"\#($0)""# } ?? ""
        let json = #"{"source":"\#(source)","title":"T"\#(id)}"#
        return try JSONDecoder().decode(BookSearchItem.self, from: Data(json.utf8))
    }

    private func encoded(_ value: some Encodable) throws -> [String: Any] {
        let data = try JSONEncoder().encode(value)
        return try XCTUnwrap(JSONSerialization.jsonObject(with: data) as? [String: Any])
    }

    func testSourceDecodesProvidersAndKeepsUnknownValues() throws {
        XCTAssertEqual(try item(source: "google_books").source, .googleBooks)
        XCTAssertEqual(try item(source: "open_library").source, .openLibrary)
        XCTAssertEqual(try item(source: "manual").source, .manual)
        XCTAssertEqual(try item(source: "future").source, .unknown("future"))
    }

    func testOnlyProviderRowsWithAnExternalIDAreAddable() throws {
        XCTAssertTrue(try item(source: "google_books").isAddable)
        XCTAssertTrue(try item(source: "open_library").isAddable)
        XCTAssertFalse(try item(source: "manual").isAddable)
        XCTAssertFalse(try item(source: "future").isAddable)
        XCTAssertFalse(try item(source: "open_library", externalId: nil).isAddable)
    }

    func testWriteBodiesSendBackTheDecodedSource() throws {
        let row = try item(source: "open_library")
        let user = try encoded(AddUserBookRequest(
            source: row.source.rawValue, externalId: "x1", clientMutationId: "m1"
        ))
        XCTAssertEqual(user["source"] as? String, "open_library")
        let club = try encoded(ClubBookMutationRequest(
            source: row.source.rawValue, externalId: "x1", clientMutationId: "m1"
        ))
        XCTAssertEqual(club["source"] as? String, "open_library")
    }

    func testAPIBookSourceMapsToTheSameWireValue() {
        for wire in ["google_books", "open_library", "manual"] {
            XCTAssertEqual(BookSearchItem.Source(wireValue: wire).rawValue, wire)
        }
        XCTAssertTrue(BookSearchItem.Source.isProvider(wireValue: "open_library"))
        XCTAssertFalse(BookSearchItem.Source.isProvider(wireValue: "manual"))
    }

    func testAttributionListHasOneLinePerProviderPresent() throws {
        let items = [
            try item(source: "open_library"), try item(source: "google_books"),
            try item(source: "open_library"), try item(source: "manual")
        ]
        XCTAssertEqual(BookSourceAttributionList.sources(in: items), [.openLibrary, .googleBooks])
    }

    func testAttributionCopyNamesTheProvider() {
        let copy = BookclubCopy(language: .portugueseBR)
        XCTAssertEqual(BookSourceAttribution.text(for: .googleBooks, copy: copy), "Dados: Google Books")
        XCTAssertEqual(BookSourceAttribution.text(for: .openLibrary, copy: copy), "Dados: Open Library")
        XCTAssertNil(BookSourceAttribution.text(for: .manual, copy: copy))
    }
}
