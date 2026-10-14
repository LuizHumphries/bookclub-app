import Foundation
import XCTest
@testable import Bookclub

extension HomeTests {
    func testHomeClubCardSeparatesClosedAndOpenNoBookStates() {
        let reading = ClubReading(
            book: BookSummary(
                id: contractFixtureUUID(40),
                title: "The visible book",
                author: "A Reader",
                coverURL: nil,
                pageCount: 240
            ),
            targetPage: 240,
            readerPage: 80
        )
        let owner = makeTestMembership(role: "owner")
        let blockedOwner = makeTestMembership(role: "owner", state: "blocked")
        let member = makeTestMembership(role: "member")
        let closedOwner = ClubSummary(
            apiClub: makeTestClub(
                state: .closed,
                viewerMembership: owner,
                availableActions: [.reopen]
            ),
            memberCount: 3,
            reading: reading
        )
        let closedMember = ClubSummary(
            apiClub: makeTestClub(
                state: .closed,
                viewerMembership: member,
                availableActions: [.reopen]
            ),
            memberCount: 3,
            reading: nil
        )
        let closedBlockedOwner = ClubSummary(
            apiClub: makeTestClub(
                state: .closed,
                viewerMembership: blockedOwner,
                availableActions: [.reopen]
            ),
            memberCount: 3,
            reading: nil
        )
        let closedOwnerWithoutAction = ClubSummary(
            apiClub: makeTestClub(state: .closed, viewerMembership: owner),
            memberCount: 3,
            reading: nil
        )
        let openWithoutBook = ClubSummary(
            apiClub: makeTestClub(state: .open, viewerMembership: member),
            memberCount: 3,
            reading: nil
        )
        let openWithBook = ClubSummary(
            apiClub: makeTestClub(state: .open, viewerMembership: member),
            memberCount: 3,
            reading: reading
        )

        XCTAssertEqual(HomeClubCardContent.resolve(closedOwner), .closed(canReopen: true))
        XCTAssertEqual(HomeClubCardContent.resolve(closedMember), .closed(canReopen: false))
        XCTAssertEqual(HomeClubCardContent.resolve(closedBlockedOwner), .closed(canReopen: false))
        XCTAssertEqual(HomeClubCardContent.resolve(closedOwnerWithoutAction), .closed(canReopen: false))
        XCTAssertEqual(HomeClubCardContent.resolve(openWithoutBook), .noBook)
        XCTAssertEqual(HomeClubCardContent.resolve(openWithBook), .reading)
    }

    func testHomeGreetingUsesActiveReadingAndFallsBackForWantToRead() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)
        let active = makeLibraryEntry(id: "active", status: .reading)
        let wantToRead = makeLibraryEntry(id: "next", status: nil)

        XCTAssertEqual(
            homeGreetingText(copy: english, readings: [active], hour: 20),
            "Back to A book?"
        )
        XCTAssertEqual(
            homeGreetingText(copy: portuguese, readings: [active], hour: 20),
            "Voltar para A book?"
        )
        XCTAssertEqual(
            homeGreetingText(copy: english, readings: [wantToRead], hour: 8),
            "Good morning"
        )
        XCTAssertEqual(
            homeGreetingText(copy: portuguese, readings: [wantToRead], hour: 14),
            "Boa tarde"
        )
    }

    func testHomeReadingProjectionPagesAllReadingThenPausedThenOneWantToRead() {
        let readings = [
            makeLibraryEntry(id: "reading-1", status: .reading),
            makeLibraryEntry(id: "reading-2", status: .reading),
            makeLibraryEntry(id: "paused-1", status: .paused),
            makeLibraryEntry(id: "finished", status: .completed),
            makeLibraryEntry(id: "abandoned", status: .abandoned),
            makeLibraryEntry(id: "want-1", status: nil),
            makeLibraryEntry(id: "want-2", status: nil),
        ]

        XCTAssertEqual(
            LibraryStore(books: readings).homeReadings.map(\.id),
            ["reading-1", "reading-2"]
        )

        let pausedOnly = readings.filter { $0.status != .reading }
        XCTAssertEqual(
            LibraryStore(books: pausedOnly).homeReadings.map(\.id),
            ["paused-1"]
        )

        let wantOnly = readings.filter { $0.status == nil }
        XCTAssertEqual(
            LibraryStore(books: wantOnly).homeReadings.map(\.id),
            ["want-1"]
        )
    }

    func testHomeClubsKeepBehindClubFirstAndPageRemainingOrder() {
        let behind = ClubSummary(
            id: "club-behind", name: "Behind", memberCount: 2, isOwner: false,
            reading: ClubReading(
                book: BookSummary(id: "book-behind", title: "Behind", author: "Author", coverURL: nil, pageCount: 100),
                targetPage: 80, readerPage: 20
            )
        )
        let first = ClubSummary(
            id: "club-first", name: "First", memberCount: 2, isOwner: false,
            reading: ClubReading(
                book: BookSummary(id: "book-first", title: "First", author: "Author", coverURL: nil, pageCount: 100),
                targetPage: 80, readerPage: 80
            )
        )
        let last = ClubSummary(
            id: "club-last", name: "Last", memberCount: 2, isOwner: false,
            reading: nil
        )

        let store = LibraryStore(clubs: [first, last, behind])
        XCTAssertEqual(store.homeClubs.map(\.id), ["club-behind", "club-first", "club-last"])
        XCTAssertEqual(store.focusClub?.id, "club-behind")
    }

    func testHomeStatCountsAgreeWithTheLibraryListForEveryTappableTile() {
        let books = [
            makeLibraryEntry(id: "r", status: .reading),
            makeLibraryEntry(id: "u", status: .unknown),
            makeLibraryEntry(id: "p", status: .paused),
            makeLibraryEntry(id: "w1", status: nil),
            makeLibraryEntry(id: "w2", status: nil),
            makeLibraryEntry(id: "f", status: .completed),
            makeLibraryEntry(id: "a", status: .abandoned)
        ]
        let store = LibraryStore(books: books)
        let counts = HomeStatCounts(books: books)

        XCTAssertEqual(counts.onTheGo, store.entries(for: .onTheGo).count)
        XCTAssertEqual(counts.wantToRead, store.entries(for: .wantToRead).count)
        XCTAssertEqual(counts.finished, store.entries(for: .finished).count)
        XCTAssertEqual(Set(store.entries(for: .onTheGo).map(\.id)), ["r", "u", "p"])
        XCTAssertEqual(counts.onTheGo, 3)
        XCTAssertEqual(counts.wantToRead, 2)
        XCTAssertEqual(counts.finished, 1)
    }

    func testOnTheGoChipFollowsPausedAndStaysOutOfThePreferredOrder() {
        XCTAssertEqual(
            LibraryFilter.allCases,
            [.reading, .paused, .onTheGo, .wantToRead, .finished, .all]
        )
        let store = LibraryStore(books: [makeLibraryEntry(id: "paused", status: .paused)])
        XCTAssertEqual(store.preferredLibraryFilter, .paused)
    }

    func testHomeStatRouteSetsTheLibraryFilterInTheSameTransition() {
        var navigation = AppShellNavigationState()
        XCTAssertFalse(navigation.isLibraryFilterRequested)

        navigation.navigate(.library(filter: .onTheGo))

        XCTAssertEqual(navigation.selectedTab, .library)
        XCTAssertEqual(navigation.libraryFilter, .onTheGo)
        XCTAssertTrue(navigation.isLibraryFilterRequested)
        XCTAssertTrue(navigation.path.isEmpty)
    }

    func testBookPageJumpsUseTheOrderedOffsetsAndClampToBookBounds() {
        XCTAssertEqual(bookPageJumpOffsets, [-10, -5, -1, 1, 5, 10])
        XCTAssertEqual(clampedBookPage(from: 3, by: -10, maximum: 100), 0)
        XCTAssertEqual(clampedBookPage(from: 96, by: 10, maximum: 100), 100)
        XCTAssertEqual(clampedBookPage(from: 0, by: -1, maximum: 0), 0)
    }

    func testBookScreenClubConnectionIncludesPausedBookOutsideHomeFocus() {
        let focus = makeLibraryEntry(id: "focus", status: .reading)
        let paused = makeLibraryEntry(id: "paused", status: .paused)
        let club = ClubSummary(
            id: "club-reading",
            name: "Thursday readers",
            memberCount: 4,
            isOwner: false,
            reading: ClubReading(
                book: BookSummary(focus.book),
                targetPage: 100,
                readerPage: 12
            ),
            bookConnections: [
                ClubBookConnection(
                    bookID: focus.book.id,
                    externalID: focus.book.externalId,
                    hasViewerReading: true
                ),
                ClubBookConnection(
                    bookID: paused.book.id,
                    externalID: paused.book.externalId,
                    hasViewerReading: true
                )
            ]
        )
        let store = LibraryStore(books: [focus, paused], clubs: [club])

        XCTAssertEqual(store.connectedClub(for: paused)?.id, club.id)
    }

    func testBookScreenClubConnectionDoesNotTreatClubOriginWantToReadAsConnected() {
        let clubBook = ClubBookConnection(
            bookID: "catalogue-club",
            externalID: "provider-shared",
            hasViewerReading: false
        )
        let club = ClubSummary(
            id: "club-want",
            name: "Thursday readers",
            memberCount: 4,
            isOwner: false,
            reading: nil,
            bookConnections: [clubBook]
        )
        let clubOrigin = makeLibraryEntry(
            id: "club-origin",
            status: nil,
            externalID: "provider-shared",
            bookID: "catalogue-personal",
            origin: "club"
        )
        let personalOrigin = makeLibraryEntry(
            id: "personal-origin",
            status: nil,
            externalID: "provider-shared",
            bookID: "catalogue-personal",
            origin: "personal"
        )
        let store = LibraryStore(clubs: [club])

        XCTAssertNil(store.connectedClub(for: clubOrigin))
        XCTAssertNil(store.connectedClub(for: personalOrigin))
    }
}
