import Foundation
import XCTest
@testable import Bookclub

@MainActor
final class StreakDayLogTests: XCTestCase {
    private let today = CalendarDay(year: 2026, month: 10, day: 8)

    // MARK: Day classification

    func testDayKindFollowsTheSevenDayWindow() {
        func kind(_ day: Int, month: Int = 10) -> StreakDayKind {
            StreakDayKind.classify(CalendarDay(year: 2026, month: month, day: day), today: today)
        }
        XCTAssertEqual(kind(9), .future)
        XCTAssertEqual(kind(8), .today)
        XCTAssertEqual(kind(7), .catchUp)
        XCTAssertEqual(kind(1), .catchUp)          // exactly 7 days back
        XCTAssertEqual(kind(30, month: 9), .tooOld) // 8 days back
        XCTAssertFalse(StreakDayKind.future.isLoggable)
        XCTAssertTrue(StreakDayKind.tooOld.isLoggable)
    }

    func testWindowCrossesMonthAndYearBoundaries() {
        let newYear = CalendarDay(year: 2027, month: 1, day: 3)
        XCTAssertEqual(StreakDayKind.classify(CalendarDay(year: 2026, month: 12, day: 27), today: newYear), .catchUp)
        XCTAssertEqual(StreakDayKind.classify(CalendarDay(year: 2026, month: 12, day: 26), today: newYear), .tooOld)
    }

    // MARK: Validation

    func testValidationRequiresAPageAboveTheCurrentOneAndWithinTheTotal() {
        func check(_ input: String, _ mode: StreakDayLogMode = .newPage, current: Int = 100, total: Int = 300) -> StreakDayLogValidation {
            .validate(input: input, mode: mode, current: current, total: total)
        }
        XCTAssertEqual(check(""), .empty)
        XCTAssertEqual(check("  "), .empty)
        XCTAssertEqual(check("abc"), .invalid)
        XCTAssertEqual(check("-4"), .invalid)
        XCTAssertEqual(check("0"), .invalid)
        XCTAssertEqual(check("100"), .notHigher(current: 100))
        XCTAssertEqual(check("50"), .notHigher(current: 100))
        XCTAssertEqual(check("101"), .valid(page: 101))
        XCTAssertEqual(check("300"), .valid(page: 300))
        XCTAssertEqual(check("301"), .tooHigh(total: 300))
        XCTAssertEqual(check("301", total: 0), .valid(page: 301)) // unknown total
    }

    @MainActor
    func testInFlightGuardRejectsASecondSubmissionForTheSameBook() async throws {
        let guardian = StreakDayLogInFlight()
        var second: Error?
        _ = try await guardian.run("b1") {
            do { _ = try await guardian.run("b1") { 1 } } catch { second = error }
            _ = try await guardian.run("b2") { 2 }
            return 0
        }
        XCTAssertTrue(second is StreakDayLogInFlight.Busy)
        let again = try await guardian.run("b1") { 3 }
        XCTAssertEqual(again, 3)
    }

    func testHugePagesReadValuesDoNotTrap() {
        let huge = String(Int.max)
        XCTAssertEqual(StreakDayLogValidation.validate(input: huge, mode: .pagesRead, current: 100, total: 120), .invalid)
        XCTAssertEqual(StreakDayLogValidation.validate(input: huge, mode: .pagesRead, current: 100, total: 0), .invalid)
        XCTAssertEqual(StreakDayLogValidation.validate(input: "99999999999999999999", mode: .pagesRead, current: 100, total: 0), .invalid)
    }

    func testPagesReadModeAddsToTheCurrentPage() {
        func check(_ input: String) -> StreakDayLogValidation {
            .validate(input: input, mode: .pagesRead, current: 100, total: 120)
        }
        XCTAssertEqual(check("20"), .valid(page: 120))
        XCTAssertEqual(check("21"), .tooHigh(total: 120))
        XCTAssertEqual(check("5"), .valid(page: 105))
        XCTAssertEqual(check("0"), .invalid)
    }

    // MARK: Wire decoding

    func testActivityDayReasonDecodesEveryValueAndDegradesUnknown() throws {
        for reason in ActivityDayReason.allCases {
            let data = Data("\"\(reason.rawValue)\"".utf8)
            XCTAssertEqual(try JSONDecoder().decode(ActivityDayReason.self, from: data), reason)
        }
        XCTAssertEqual(try JSONDecoder().decode(ActivityDayReason.self, from: Data("\"brand_new\"".utf8)), .unknown)
        XCTAssertEqual(ActivityDayReason(wire: nil), .unknown)
    }

    func testEveryReasonHasDistinctLocalizedResultCopy() {
        for language in [AppLanguage.englishUS, .portugueseBR] {
            let copy = BookclubCopy(language: language)
            let messages = ActivityDayReason.allCases.map { copy.streakDayLogResult($0) }
            XCTAssertEqual(Set(messages).count, ActivityDayReason.allCases.count)
            XCTAssertFalse(messages.contains(""))
        }
    }

    // MARK: Model

    private func book(id: String, page: Int, total: Int = 300, status: ReadingStatus = .reading) -> LibraryBook {
        let apiBook = APIBook(
            id: "b-\(id)", source: "google_books", externalId: "x-\(id)", title: "Book \(id)", subtitle: nil,
            description: nil, authors: ["Author"], pageCount: total, publisher: "Pub", publishedDate: nil,
            mainCategory: nil, categories: [], coverImageUrl: nil, language: "en", averageRating: nil, ratingsCount: nil
        )
        let userBook = APIUserBook(
            id: id, origin: "personal", rating: nil, notes: [], createdAt: "2026-07-01T12:00:00Z",
            updatedAt: "2026-08-20T12:00:00Z", book: apiBook
        )
        let record = APIReadingRecord(
            id: "r-\(id)", userBookId: id, status: status, currentPage: page, totalPagesSnapshot: total,
            startedAt: "2026-08-01T12:00:00Z", completedAt: nil, updatedAt: "2026-08-20T12:00:00Z", book: apiBook
        )
        return LibraryBook(userBook: userBook, record: record, history: [record])
    }

    private final class Calls {
        var items: [(String, Int, PartialDate?)] = []
    }

    private func model(
        day: CalendarDay,
        books: [LibraryBook],
        calls: Calls = Calls(),
        reason: ActivityDayReason? = .counted
    ) -> StreakDayLogModel {
        StreakDayLogModel(day: day, today: today, books: books) { id, page, readAt in
            calls.items.append((id, page, readAt))
            return reason
        }
    }

    func testSingleBookIsPreselectedAndSeveralAreNot() {
        XCTAssertEqual(model(day: today, books: [book(id: "a", page: 10)]).selectedBookID, "a")
        XCTAssertNil(model(day: today, books: [book(id: "a", page: 10), book(id: "b", page: 5)]).selectedBookID)
    }

    func testTodaySubmitsAbsolutePageWithoutReadAt() async {
        let calls = Calls()
        let model = model(day: today, books: [book(id: "a", page: 10)], calls: calls)
        model.input = "25"
        XCTAssertTrue(model.canConfirm)
        await model.confirm()
        XCTAssertEqual(calls.items.count, 1)
        XCTAssertEqual(calls.items[0].0, "a")
        XCTAssertEqual(calls.items[0].1, 25)
        XCTAssertNil(calls.items[0].2)
        XCTAssertEqual(model.phase, .done(.counted))
    }

    func testPastDaySendsDayPrecisionLocalDate() async throws {
        let calls = Calls()
        let model = model(day: CalendarDay(year: 2026, month: 10, day: 6), books: [book(id: "a", page: 10)], calls: calls, reason: .notAdjacent)
        model.mode = .pagesRead
        model.input = "15"
        await model.confirm()
        XCTAssertEqual(calls.items[0].1, 25)
        let readAt = try XCTUnwrap(calls.items[0].2)
        XCTAssertEqual(readAt.wireValue, "2026-10-06")
        XCTAssertEqual(readAt.precision, .day)
        XCTAssertEqual(model.phase, .done(.notAdjacent))
    }

    func testFutureDayAndInvalidInputNeverSubmit() async {
        let calls = Calls()
        let future = model(day: CalendarDay(year: 2026, month: 10, day: 9), books: [book(id: "a", page: 10)], calls: calls)
        future.input = "20"
        XCTAssertFalse(future.canConfirm)
        await future.confirm()

        let invalid = model(day: today, books: [book(id: "a", page: 10)], calls: calls)
        invalid.input = "10"
        XCTAssertFalse(invalid.canConfirm)
        XCTAssertNotNil(invalid.visibleError)
        await invalid.confirm()
        XCTAssertTrue(calls.items.isEmpty)
    }

    func testSelectingAnotherBookClearsTheInputAndUsesItsPage() {
        let model = model(day: today, books: [book(id: "a", page: 10), book(id: "b", page: 200, total: 210)])
        model.select("a")
        model.input = "50"
        XCTAssertEqual(model.validation, .valid(page: 50))
        model.select("b")
        XCTAssertEqual(model.input, "")
        model.input = "50"
        XCTAssertEqual(model.validation, .notHigher(current: 200))
        model.input = "211"
        XCTAssertEqual(model.validation, .tooHigh(total: 210))
    }

    func testSheetOpenedBeforeProfileMidnightSendsTheSelectedDayAfterIt() async {
        // Profile UTC+14 (Pacific/Kiritimati); the device zone is irrelevant.
        let tz = "Pacific/Kiritimati"
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(secondsFromGMT: 0)!
        // 09:59 UTC Oct 7 = 23:59 Oct 7 profile time; 10:01 UTC = 00:01 Oct 8 profile time.
        let opened = utc.date(from: DateComponents(year: 2026, month: 10, day: 7, hour: 9, minute: 59))!
        let later = utc.date(from: DateComponents(year: 2026, month: 10, day: 7, hour: 10, minute: 1))!
        let openToday = CalendarDay(year: 2026, month: 10, day: 7)
        XCTAssertEqual(StreakDayLogClock.todayAtSubmit(openToday: openToday, profileTimeZone: tz, now: opened), openToday)
        var now = opened
        let calls = Calls()
        let model = StreakDayLogModel(
            day: openToday, today: openToday, books: [book(id: "a", page: 10)],
            todayAtSubmit: { StreakDayLogClock.todayAtSubmit(openToday: openToday, profileTimeZone: tz, now: now) }
        ) { id, page, readAt in calls.items.append((id, page, readAt)); return .counted }
        XCTAssertNil(model.readAt)
        now = later
        model.input = "20"
        await model.confirm()
        XCTAssertEqual(calls.items.first?.2, PartialDate(year: 2026, month: 10, day: 7, precision: .day))
    }

    func testTransportPageCap() {
        let max = StreakDayLogValidation.maxTransportPage
        func check(_ input: String, mode: StreakDayLogMode = .newPage, current: Int = 100) -> StreakDayLogValidation {
            .validate(input: input, mode: mode, current: current, total: 0)
        }
        XCTAssertEqual(check(String(max)), .valid(page: max))
        XCTAssertEqual(check("9007199254740992"), .invalid)
        XCTAssertEqual(check(String(max), mode: .pagesRead), .invalid)
        XCTAssertEqual(check("1", mode: .pagesRead, current: max), .invalid)
    }

    func testSelectIsIgnoredWhileSaving() async {
        var release: CheckedContinuation<Void, Never>?
        let model = StreakDayLogModel(
            day: today, today: today,
            books: [book(id: "a", page: 10), book(id: "b", page: 5)]
        ) { _, _, _ in
            await withCheckedContinuation { release = $0 }
            return .counted
        }
        model.select("a")
        model.input = "20"
        let task = Task { await model.confirm() }
        while model.phase != .saving { await Task.yield() }
        model.select("b")
        XCTAssertEqual(model.phase, .saving)
        XCTAssertEqual(model.selectedBookID, "a")
        release?.resume()
        await task.value
        XCTAssertEqual(model.phase, .done(.counted))
    }

    func testFailureReturnsToARetryableState() async {
        struct Boom: Error {}
        let model = StreakDayLogModel(day: today, today: today, books: [book(id: "a", page: 10)]) { _, _, _ in throw Boom() }
        model.input = "20"
        await model.confirm()
        XCTAssertEqual(model.phase, .failed)
        XCTAssertTrue(model.canConfirm)
    }

    // MARK: Request building

    func testProgressRequestBodyCarriesReadAtPrecisionAndMutationID() async throws {
        let configuration = URLSessionConfiguration.ephemeral
        configuration.protocolClasses = [MockURLProtocol.self]
        let tokens = InMemoryTokenStore()
        try tokens.save("day-log-test-token")
        let client = APIClient(
            baseURL: URL(string: "https://bookclub-api-staging.vercel.app")!,
            session: URLSession(configuration: configuration),
            tokenStore: tokens
        )
        let service = UserBookService(client: client)
        var bodies: [[String: Any]] = []
        MockURLProtocol.asyncRequestHandler = nil
        MockURLProtocol.requestHandler = { request in
            XCTAssertEqual(request.url?.path, "/v1/reading-records/r-1/progress")
            XCTAssertEqual(request.httpMethod, "POST")
            if let data = MockURLProtocol.bodyData(for: request),
               let object = try JSONSerialization.jsonObject(with: data) as? [String: Any] {
                bodies.append(object)
            }
            let json = """
            {"id":"r-1","userBookId":"u-1","entryMode":"live","origin":"direct","status":"reading",
            "confirmationPending":false,"currentPage":25,"totalPagesSnapshot":300,
            "startedAt":null,"pausedAt":null,"completedAt":null,"abandonedAt":null,"declaredCompletionDate":null,
            "createdAt":"2026-10-01T00:00:00Z","updatedAt":"2026-10-08T00:00:00Z",
            "declaredCompletionDatePrecision":"day",
            "book":{"id":"b","source":"google_books","externalId":"x","title":"T","authors":["A"],"pageCount":300,"publisher":"P",
            "categories":[],"language":"en"},
            "activityDayCounted":false,"activityDayReason":"not_adjacent"}
            """
            let response = HTTPURLResponse(url: request.url!, statusCode: 200, httpVersion: nil, headerFields: ["Content-Type": "application/json"])!
            return (response, Data(json.utf8))
        }
        defer { MockURLProtocol.requestHandler = nil }

        let past = PartialDate(year: 2026, month: 10, day: 6, precision: .day)
        let record = try await service.setPage(recordId: "r-1", page: 25, readAt: past, mutationID: "mutation-1")
        _ = try await service.setPage(recordId: "r-1", page: 25, readAt: nil, mutationID: "mutation-2")

        XCTAssertEqual(record.activityDayReason, .notAdjacent)
        XCTAssertEqual(record.activityDayCounted, false)
        XCTAssertEqual(bodies.count, 2)
        XCTAssertEqual(bodies[0]["page"] as? Int, 25)
        XCTAssertEqual(bodies[0]["readAt"] as? String, "2026-10-06")
        XCTAssertEqual(bodies[0]["readAtPrecision"] as? String, "day")
        XCTAssertEqual(bodies[0]["clientMutationId"] as? String, "mutation-1")
        // Today's entry omits the date entirely.
        XCTAssertNil(bodies[1]["readAt"])
        XCTAssertNil(bodies[1]["readAtPrecision"])
    }
}
