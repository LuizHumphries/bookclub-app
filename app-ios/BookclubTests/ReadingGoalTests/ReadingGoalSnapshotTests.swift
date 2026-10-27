import XCTest
@testable import Bookclub

final class ReadingGoalSnapshotTests: XCTestCase {
    func testDecodesGoalWithPaceAndReachedState() throws {
        let json = """
        {"year":2026,"targetBooks":12,"finishedCount":12,
         "pace":{"expectedBooks":9.4,"actualBooks":12,"asOf":"2026-10-25"},
         "reachedAt":"2026-10-20T12:00:00Z","plannedAndFinished":2,
         "finishedBooks":{"items":[{"readingRecordId":"r1","userBookId":"u1","bookId":"b1","title":"T","coverImageUrl":null}],
                          "page":1,"limit":20,"hasNextPage":true},
         "plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}
        """
        let snapshot = try JSONDecoder().decode(ReadingGoalSnapshot.self, from: Data(json.utf8))

        XCTAssertTrue(snapshot.hasGoal)
        XCTAssertTrue(snapshot.isReached)
        XCTAssertEqual(snapshot.pace?.difference, 2)
        XCTAssertEqual(snapshot.finishedBooks.items.first?.id, "r1")
        XCTAssertTrue(snapshot.finishedBooks.hasNextPage)
    }

    func testNoGoalHasNoTargetOrPace() throws {
        let json = """
        {"year":2027,"targetBooks":null,"finishedCount":0,"pace":null,"reachedAt":null,"plannedAndFinished":0,
         "finishedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false},
         "plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}
        """
        let snapshot = try JSONDecoder().decode(ReadingGoalSnapshot.self, from: Data(json.utf8))
        XCTAssertFalse(snapshot.hasGoal)
        XCTAssertFalse(snapshot.isReached)
        XCTAssertNil(snapshot.pace)
    }

    func testAddingAnUnfinishedBookMakesACompletedGoalInProgress() throws {
        let json = """
        {"year":2026,"targetBooks":2,"finishedCount":1,"pace":null,"reachedAt":"2026-01-01T12:00:00Z","plannedAndFinished":0,
         "goalBooks":[{"userBookId":"u1","bookId":"b1","title":"Read","coverImageUrl":null,"finishedInGoalYear":true},
                      {"userBookId":"u2","bookId":"b2","title":"To read","coverImageUrl":null,"finishedInGoalYear":false}],
         "finishedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":true},
         "plannedBooks":{"items":[],"page":1,"limit":20,"hasNextPage":false}}
        """
        let snapshot = try JSONDecoder().decode(ReadingGoalSnapshot.self, from: Data(json.utf8))
        XCTAssertFalse(snapshot.isReached)
        XCTAssertEqual(snapshot.goalBooks?.filter(\.finishedInGoalYear).map(\.title), ["Read"])
        XCTAssertEqual(snapshot.goalBooks?.filter { !$0.finishedInGoalYear }.map(\.title), ["To read"])
    }

    func testPaceDifferenceRoundsDownAndCanBeNegative() {
        XCTAssertEqual(ReadingGoalPace(expectedBooks: 9.9, actualBooks: 12, asOf: "").difference, 2)
        XCTAssertEqual(ReadingGoalPace(expectedBooks: 10, actualBooks: 10, asOf: "").difference, 0)
        XCTAssertEqual(ReadingGoalPace(expectedBooks: 10.5, actualBooks: 10, asOf: "").difference, -1)
    }

    func testPutRequestEncodesOnlyTheTarget() throws {
        let data = try JSONEncoder().encode(PutReadingGoalRequest(targetBooks: 0))
        XCTAssertEqual(try JSONSerialization.jsonObject(with: data) as? [String: Int], ["targetBooks": 0])
    }
}
