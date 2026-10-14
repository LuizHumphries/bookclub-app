import Foundation
import XCTest
@testable import Bookclub

extension SearchTests {
    func testBookSearchDescriptionRemovesHTMLMarkup() {
        let description = BookDescriptionFormatter.plainText(
            from: "<p>A <b>bold</b> idea.<br><i>Keep reading.</i></p>"
        )

        XCTAssertEqual(description, "A bold idea.\n\nKeep reading.")
    }

    func testSelectingAnotherTabClearsSearchBookDetailRoute() {
        var navigation = AppShellNavigationState(
            selectedTab: .search,
            path: [.searchBook("google-volume-id")]
        )

        navigation.selectTab(.library)

        XCTAssertEqual(navigation.selectedTab, .library)
        XCTAssertTrue(navigation.path.isEmpty)
    }

    func testSelectingCurrentTabReturnsToItsRoot() {
        var navigation = AppShellNavigationState(
            selectedTab: .clubs,
            path: [
                .club("club-id"),
                .sharedReading("club-id")
            ]
        )

        navigation.selectTab(.clubs)

        XCTAssertEqual(navigation.selectedTab, .clubs)
        XCTAssertTrue(navigation.path.isEmpty)
    }

    func testAuthorResultsMatchTheStructuredAuthorInsteadOfLooseSearchHits() throws {
        let matching = try makeSearchItem(
            externalID: "matching-author",
            authors: ["José Saramago"]
        )
        let unrelated = try makeSearchItem(
            externalID: "unrelated-author",
            authors: ["José Silva"]
        )

        XCTAssertTrue(matching.matchesAuthor("Jose Saramago"))
        XCTAssertFalse(unrelated.matchesAuthor("Jose Saramago"))
    }

    func testSearchRecognizesBooksAlreadyInLibraryAfterStoreRefresh() throws {
        let item = try makeSearchItem(externalID: "existing-book")
        let entry = makeLibraryEntry(id: "existing-book", status: nil)
        let store = LibraryStore(books: [entry])
        let model = SearchViewModel(libraryStore: store)

        XCTAssertTrue(model.isAdded(item))

        store.books = []
        XCTAssertFalse(model.isAdded(item))

        store.books = [entry]
        XCTAssertTrue(model.isAdded(item))
    }

    func testSearchMatchesLibraryByCatalogueBookID() throws {
        let item = try makeSearchItem(
            externalID: "search-external-id",
            bookID: "catalogue-book"
        )
        let entry = makeLibraryEntry(
            id: "user-book",
            status: nil,
            externalID: "library-external-id",
            bookID: "catalogue-book"
        )
        let model = SearchViewModel(libraryStore: LibraryStore(books: [entry]))

        XCTAssertTrue(model.isAdded(item))
    }

    func testSearchRetiresAddedOverlayAfterLibraryHandoffAndDeletion() throws {
        let item = try makeSearchItem(
            externalID: "existing-book",
            bookID: "catalogue-book"
        )
        let entry = makeLibraryEntry(
            id: "user-book",
            status: nil,
            externalID: "existing-book",
            bookID: "catalogue-book"
        )
        let store = LibraryStore()
        let model = SearchViewModel(libraryStore: store)
        model.addedIDs.insert(item.id)
        model.addedBook = entry.userBook
        _ = store.insert(entry.userBook)

        _ = model.consumeAddedBook()
        XCTAssertFalse(model.addedIDs.contains(item.id))
        XCTAssertTrue(model.isAdded(item))

        store.books = []
        XCTAssertFalse(model.isAdded(item))
    }

    func testSearchSerializesAddsUntilTheFirstBookIsHandedToShell() async throws {
        let first = try makeSearchItem(externalID: "first-book")
        let second = try makeSearchItem(externalID: "second-book")
        let firstGate = InvitationAcceptanceGate()
        let secondGate = InvitationAcceptanceGate()
        let requestCounter = RequestCounter()
        let requestStarted = expectation(description: "first add started")
        let secondRequestStarted = expectation(description: "second add started")
        let authService = try makeAuthService()

        MockURLProtocol.asyncRequestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/user-books")
            let requestNumber = await requestCounter.next()
            if requestNumber == 1 {
                requestStarted.fulfill()
                await firstGate.wait()
            } else {
                secondRequestStarted.fulfill()
                await secondGate.wait()
            }
            return (
                try Self.emptyResponse(for: request, status: 201),
                Self.userBookResponseData(
                    externalID: requestNumber == 1 ? "first-book" : "second-book"
                )
            )
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let model = SearchViewModel(service: BookSearchService(client: authService.apiClient))
        model.add(first, language: .englishUS)
        await fulfillment(of: [requestStarted], timeout: 1)

        XCTAssertTrue(model.isAdding(first))
        model.add(second, language: .englishUS)
        XCTAssertFalse(model.isAdding(second))
        XCTAssertTrue(model.isAddingAny)

        await firstGate.open()
        for _ in 0..<100 where model.addedBook == nil {
            try? await Task.sleep(for: .milliseconds(10))
        }

        let requestCount = await requestCounter.count()
        XCTAssertEqual(requestCount, 1)
        XCTAssertEqual(model.addedBook?.book.externalId, "first-book")
        XCTAssertTrue(model.isAddingAny)

        // A second tap stays blocked while the shell still owns the first handoff.
        model.add(second, language: .englishUS)
        XCTAssertFalse(model.isAdding(second))
        let requestCountBeforeConsumption = await requestCounter.count()
        XCTAssertEqual(requestCountBeforeConsumption, 1)

        // Simulate AppShell consuming its one-slot handoff. A new add is enabled only
        // after that slot is cleared.
        let handedOff = model.consumeAddedBook()
        XCTAssertEqual(handedOff?.book.externalId, "first-book")
        XCTAssertFalse(model.isAddingAny)
        model.add(second, language: .englishUS)
        await fulfillment(of: [secondRequestStarted], timeout: 1)
        XCTAssertTrue(model.isAdding(second))

        await secondGate.open()
        for _ in 0..<100 where model.addedBook == nil {
            try? await Task.sleep(for: .milliseconds(10))
        }
        XCTAssertEqual(model.addedBook?.book.externalId, "second-book")
        XCTAssertTrue(model.isAddingAny)
        _ = model.consumeAddedBook()
        XCTAssertFalse(model.isAddingAny)
    }

    func testSearchIgnoresOldFirstPageFailureAfterAReplacementQuery() async throws {
        let gateA = InvitationAcceptanceGate()
        let gateB = InvitationAcceptanceGate()
        let requestAStarted = expectation(description: "search A started")
        let requestBStarted = expectation(description: "search B started")
        let authService = try makeAuthService()

        MockURLProtocol.asyncRequestHandler = { request in
            let query = URLComponents(url: try XCTUnwrap(request.url), resolvingAgainstBaseURL: false)
                .flatMap { $0.queryItems?.first(where: { $0.name == "query" })?.value }
            switch query {
            case "old query":
                requestAStarted.fulfill()
                await gateA.wait()
                throw URLError(.notConnectedToInternet)
            case "new query":
                requestBStarted.fulfill()
                await gateB.wait()
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
                )
            default:
                XCTFail("Unexpected search query")
                return (
                    try Self.emptyResponse(for: request, status: 500),
                    Data()
                )
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let model = SearchViewModel(service: BookSearchService(client: authService.apiClient))
        model.term = "old query"
        model.submit(language: .englishUS)
        await fulfillment(of: [requestAStarted], timeout: 1)

        model.term = "new query"
        model.submit(language: .englishUS)
        await fulfillment(of: [requestBStarted], timeout: 1)
        XCTAssertTrue(model.isSearching)

        await gateA.open()
        try await Task.sleep(for: .milliseconds(50))
        XCTAssertTrue(model.isSearching)
        XCTAssertEqual(model.submittedTerm, "")
        XCTAssertNil(model.errorMessage)
        XCTAssertTrue(model.results.isEmpty)

        await gateB.open()
        for _ in 0..<100 where model.isSearching {
            try? await Task.sleep(for: .milliseconds(10))
        }
        XCTAssertFalse(model.isSearching)
        XCTAssertEqual(model.submittedTerm, "new query")
        XCTAssertNil(model.errorMessage)
    }
}
