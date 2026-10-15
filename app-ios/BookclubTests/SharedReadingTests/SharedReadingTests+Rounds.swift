import Foundation
import XCTest
@testable import Bookclub

extension SharedReadingTests {
    func testClubBookStateDecodesKnownAndUnknownValues() throws {
        let decoder = JSONDecoder()

        XCTAssertEqual(
            try decoder.decode(ClubBookState.self, from: Data(#""available""#.utf8)),
            .available
        )
        XCTAssertEqual(
            try decoder.decode(ClubBookState.self, from: Data(#""archived""#.utf8)),
            .archived
        )
        XCTAssertEqual(
            try decoder.decode(ClubBookState.self, from: Data(#""past_read""#.utf8)),
            .pastRead
        )
        XCTAssertEqual(
            try decoder.decode(ClubBookState.self, from: Data(#""future_state""#.utf8)),
            .unknown("future_state")
        )
    }

    func testSharedReadingRoundStatePreservesUnknownValues() throws {
        let decoder = JSONDecoder()
        let encoder = JSONEncoder()

        let state = try decoder.decode(
            SharedReadingRoundState.self,
            from: Data(#""future_state""#.utf8)
        )

        XCTAssertEqual(state, .unknown("future_state"))
        XCTAssertEqual(try encoder.encode(state), Data(#""future_state""#.utf8))
    }

    func testSharedReadingDrawLandsOnEveryPossibleWinner() throws {
        let books = (1...5).map { "book-\($0)" }
        for winner in books {
            let plan = try XCTUnwrap(SharedReadingDrawPlan(bookIDs: books, winnerID: winner))
            XCTAssertGreaterThan(plan.landingIndex, books.count)
            XCTAssertEqual(plan.bookID(at: plan.landingIndex), winner)
            XCTAssertEqual(plan.winnerID, winner)
            XCTAssertEqual(plan.bookID(at: plan.landingIndex + 1), books[(books.firstIndex(of: winner)! + 1) % books.count])
        }
        let only = try XCTUnwrap(SharedReadingDrawPlan(bookIDs: ["only"], winnerID: "only"))
        XCTAssertEqual(only.landingIndex, 0)
        XCTAssertNil(SharedReadingDrawPlan(bookIDs: [], winnerID: "missing"))
        XCTAssertNil(SharedReadingDrawPlan(bookIDs: books, winnerID: "missing"))
    }

    func testSharedReadingPollPreviewUsesTheExactStableContractShortlist() {
        let available = (1...5).map { makeTestClubBook(id: contractFixtureUUID($0), state: "available") }
        let archived = makeTestClubBook(id: contractFixtureUUID(99), state: "archived")
        let candidates = SharedReadingPollSelection.candidates(from: [archived, available[0]] + available)
        XCTAssertEqual(candidates.map(\.id), Array(available.prefix(4)).map(\.id))
        XCTAssertTrue(SharedReadingPollSelection.candidates(from: []).isEmpty)
        XCTAssertEqual(SharedReadingPollSelection.candidates(from: [available[0]]).count, 1)
    }

    func testSharedReadingPollStatePreservesUnknownValues() throws {
        let decoder = JSONDecoder()
        let encoder = JSONEncoder()

        let state = try decoder.decode(
            SharedReadingPollState.self,
            from: Data(#""future_state""#.utf8)
        )

        XCTAssertEqual(state, .unknown("future_state"))
        XCTAssertEqual(try encoder.encode(state), Data(#""future_state""#.utf8))
    }

    func testImmediateRoundGuidesOnlyItsPendingViewerToPersonalSelection() {
        let membershipID = contractFixtureUUID(30)
        let pending = makeClubReading(
            id: contractFixtureUUID(31),
            membershipID: membershipID,
            outcome: nil,
            lifecycle: "pending"
        )
        let active = makeSharedReadingRound(
            state: .active,
            readings: [pending]
        )
        let scheduled = makeSharedReadingRound(
            state: .scheduled,
            readings: [pending]
        )

        XCTAssertTrue(sharedReadingRoundNeedsParticipantSelection(active, viewerMembershipID: membershipID))
        XCTAssertFalse(sharedReadingRoundNeedsParticipantSelection(active, viewerMembershipID: contractFixtureUUID(32)))
        XCTAssertFalse(sharedReadingRoundNeedsParticipantSelection(scheduled, viewerMembershipID: membershipID))
        XCTAssertFalse(
            sharedReadingRoundNeedsParticipantSelection(
                makeSharedReadingRound(
                    state: .active,
                    readings: [makeClubReading(
                        id: contractFixtureUUID(31),
                        membershipID: membershipID,
                        outcome: "read",
                        lifecycle: "pending"
                    )]
                ),
                viewerMembershipID: membershipID
            )
        )
    }

    func testSharedReadingSelectionMutationIDIsStablePerIntentAndDifferentAcrossChoices() {
        let readingID = contractFixtureUUID(33)
        let recordID = contractFixtureUUID(34)

        XCTAssertEqual(
            sharedReadingSelectionMutationKey(
                readingID: readingID,
                selection: .importExisting,
                recordID: recordID
            ),
            sharedReadingSelectionMutationKey(
                readingID: readingID,
                selection: .importExisting,
                recordID: recordID
            )
        )
        XCTAssertNotEqual(
            sharedReadingSelectionMutationKey(
                readingID: readingID,
                selection: .startNew,
                recordID: nil
            ),
            sharedReadingSelectionMutationKey(
                readingID: readingID,
                selection: .importExisting,
                recordID: recordID
            )
        )
    }

    func testPendingClubReadingIsNotPresentedAsNotStarted() {
        let pending = ClubBookParticipationPresentation.resolve(
            bookState: .available,
            activeReading: nil,
            latestReading: makeClubReading(outcome: nil, lifecycle: "pending"),
            personalStatus: nil
        )

        XCTAssertEqual(pending.status, .pending)
        XCTAssertNil(pending.action)
    }

    func testSharedReadingClubBooksPrioritizesAnActiveSelectionOverAPoll() {
        let clubID = contractFixtureUUID(1)
        let scheduled = makeSharedReadingRound(
            id: contractFixtureUUID(2),
            clubID: clubID,
            bookID: contractFixtureUUID(3),
            state: .scheduled
        )
        let active = makeSharedReadingRound(
            id: contractFixtureUUID(4),
            clubID: clubID,
            bookID: contractFixtureUUID(5),
            state: .active
        )
        let poll = makeSharedReadingPoll(clubID: clubID)

        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [scheduled, active],
                polls: [poll],
                canManage: false,
                hasLoaded: true,
                isLoading: false,
                hasError: false
            ),
            .selected(roundID: active.id, clubBookID: active.clubBookId)
        )
    }

    func testSharedReadingClubBooksShowsRoleAppropriateEmptySelectionStates() {
        let poll = makeSharedReadingPoll()

        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [poll],
                canManage: false,
                hasLoaded: true,
                isLoading: false,
                hasError: false
            ),
            .voting(pollID: poll.id)
        )
        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [],
                canManage: true,
                hasLoaded: true,
                isLoading: false,
                hasError: false
            ),
            .managerSelection
        )
        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [],
                canManage: false,
                hasLoaded: true,
                isLoading: false,
                hasError: false
            ),
            .memberWaiting
        )
    }

    func testSharedReadingClubBooksFailsClosedUntilItsStateLoads() {
        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [],
                canManage: true,
                hasLoaded: false,
                isLoading: true,
                hasError: false
            ),
            .loading
        )
        XCTAssertEqual(
            SharedReadingClubBooksPresentation.resolve(
                rounds: [],
                polls: [],
                canManage: true,
                hasLoaded: false,
                isLoading: false,
                hasError: true
            ),
            .unavailable
        )
    }

    func testResolvedClubReadingKeepsItsOutcomeAndNeverOffersASecondClubUse() {
        for (rawOutcome, expectedStatus) in [
            ("read", ClubBookParticipationPresentation.Status.read),
            ("abandoned", .abandoned),
            ("withdrawn", .withdrawn),
            ("future_outcome", .unknownOutcome)
        ] {
            let presentation = ClubBookParticipationPresentation.resolve(
                bookState: .available,
                activeReading: nil,
                latestReading: makeClubReading(outcome: rawOutcome),
                personalStatus: .completed
            )

            XCTAssertEqual(presentation.status, expectedStatus, rawOutcome)
            XCTAssertNil(presentation.action, rawOutcome)
        }
    }

    func testSuspendedFreeChoiceReadingIsPausedAndResumable() {
        let suspended = makeClubReading(outcome: nil, lifecycle: "suspended")

        let presentation = ClubBookParticipationPresentation.resolve(
            bookState: .available,
            activeReading: nil,
            latestReading: suspended,
            personalStatus: .paused
        )

        XCTAssertEqual(presentation.status, .paused)
        XCTAssertEqual(presentation.action, .resume)
    }
}
