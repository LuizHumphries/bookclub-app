import XCTest
@testable import Bookclub

final class LibraryPlannedYearTests: XCTestCase {
    func testFilterMatchesAnyNoneAndOneYear() {
        XCTAssertTrue(LibraryPlannedYearFilter.any.matches(nil))
        XCTAssertTrue(LibraryPlannedYearFilter.any.matches(2027))
        XCTAssertTrue(LibraryPlannedYearFilter.none.matches(nil))
        XCTAssertFalse(LibraryPlannedYearFilter.none.matches(2027))
        XCTAssertTrue(LibraryPlannedYearFilter.year(2027).matches(2027))
        XCTAssertFalse(LibraryPlannedYearFilter.year(2027).matches(2028))
        XCTAssertFalse(LibraryPlannedYearFilter.year(2027).matches(nil))
    }

    func testPlannedYearCountsAsAContentFilter() {
        var query = LibraryQuery()
        XCTAssertFalse(query.hasContentFilters)
        query.plannedYear = .year(2027)
        XCTAssertTrue(query.hasContentFilters)
        XCTAssertEqual(query.withoutContentFilters.plannedYear, .any)
    }

    func testUpdateRequestOmitsUntouchedFieldsAndSendsNullToClear() throws {
        func object(_ request: UpdateUserBookRequest) throws -> [String: Any] {
            try XCTUnwrap(JSONSerialization.jsonObject(with: JSONEncoder().encode(request)) as? [String: Any])
        }

        let set = try object(UpdateUserBookRequest(plannedYear: .some(2027), clientMutationId: "m1"))
        XCTAssertEqual(set["plannedYear"] as? Int, 2027)
        XCTAssertNil(set["rating"])

        let cleared = try object(UpdateUserBookRequest(plannedYear: .some(nil), clientMutationId: "m2"))
        XCTAssertTrue(cleared["plannedYear"] is NSNull)

        let rated = try object(UpdateUserBookRequest(rating: .some(4), clientMutationId: "m3"))
        XCTAssertNil(rated["plannedYear"])
    }
}
