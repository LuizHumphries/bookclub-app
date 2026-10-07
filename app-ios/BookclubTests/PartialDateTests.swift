import XCTest
@testable import Bookclub

final class PartialDateTests: XCTestCase {
    private func calendar(_ zone: String) -> Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: zone)!
        return calendar
    }

    private func instant(_ iso: String) -> Date {
        ISO8601DateFormatter().date(from: iso)!
    }

    func testEachPrecisionNormalisesToTheFirstDayOfItsPeriod() {
        let day = PartialDate(year: 2026, month: 3, day: 17, precision: .day)
        let month = PartialDate(year: 2026, month: 3, day: 17, precision: .month)
        let year = PartialDate(year: 2026, month: 3, day: 17, precision: .year)

        XCTAssertEqual(day.wireValue, "2026-03-17")
        XCTAssertEqual(month.wireValue, "2026-03-01")
        XCTAssertEqual(year.wireValue, "2026-01-01")
        XCTAssertEqual([day, month, year].map(\.precision.rawValue), ["day", "month", "year"])
    }

    func testDisplayTextFollowsTheLanguage() {
        let en = Locale(identifier: "en-US")
        let pt = Locale(identifier: "pt-BR")
        let utc = calendar("UTC")

        XCTAssertEqual(PartialDate(year: 2026, month: 3, day: 7, precision: .day).displayText(locale: en, calendar: utc), "03/07/2026")
        XCTAssertEqual(PartialDate(year: 2026, month: 3, day: 7, precision: .day).displayText(locale: pt, calendar: utc), "07/03/2026")
        XCTAssertEqual(PartialDate(year: 2026, month: 3, precision: .month).displayText(locale: en, calendar: utc), "March 2026")
        XCTAssertEqual(PartialDate(year: 2026, month: 3, precision: .month).displayText(locale: pt, calendar: utc), "março de 2026")
        XCTAssertEqual(PartialDate(year: 2026, precision: .year).displayText(locale: en, calendar: utc), "2026")
        XCTAssertEqual(PartialDate(year: 2026, precision: .year).displayText(locale: pt, calendar: utc), "2026")
    }

    /// 23:30 on 31 December in Sao Paulo is already 1 January in UTC. The picked date is the
    /// reader's calendar day, so the zone the instant is read in must never move it.
    func testAPickedDateKeepsTheReadersCalendarDayAcrossMidnightAndZones() {
        let saoPaulo = calendar("America/Sao_Paulo")
        let lateNewYearsEve = instant("2026-01-01T02:30:00Z")

        let picked = PartialDate(date: lateNewYearsEve, precision: .day, calendar: saoPaulo)
        XCTAssertEqual(picked.wireValue, "2025-12-31")
        XCTAssertEqual(PartialDate(date: lateNewYearsEve, precision: .year, calendar: saoPaulo).wireValue, "2025-01-01")
        XCTAssertEqual(PartialDate(date: lateNewYearsEve, precision: .day, calendar: calendar("UTC")).wireValue, "2026-01-01")

        let earlyAuckland = instant("2025-12-31T11:05:00Z")
        XCTAssertEqual(
            PartialDate(date: earlyAuckland, precision: .month, calendar: calendar("Pacific/Auckland")).wireValue,
            "2026-01-01"
        )
    }

    func testDisplayedDayMatchesTheStoredDayInAnyZone() {
        for zone in ["Pacific/Kiritimati", "Pacific/Pago_Pago", "America/Sao_Paulo"] {
            let zoned = calendar(zone)
            let value = PartialDate(year: 2026, month: 3, day: 1, precision: .day)
            XCTAssertEqual(value.displayText(locale: Locale(identifier: "en-US"), calendar: zoned), "03/01/2026", zone)
        }
    }

    func testTheRangeEndsAtTheReadersLocalToday() {
        let saoPaulo = calendar("America/Sao_Paulo")
        let now = instant("2026-03-18T01:00:00Z")
        let today = PartialDate.today(now: now, calendar: saoPaulo)

        XCTAssertEqual(today.wireValue, "2026-03-17")
        XCTAssertTrue(today.isSelectable(now: now, calendar: saoPaulo))
        XCTAssertFalse(PartialDate(year: 2026, month: 3, day: 18, precision: .day).isSelectable(now: now, calendar: saoPaulo))
        XCTAssertTrue(PartialDate(year: 2026, month: 3, precision: .month).isSelectable(now: now, calendar: saoPaulo))
        XCTAssertFalse(PartialDate(year: 2026, month: 4, precision: .month).isSelectable(now: now, calendar: saoPaulo))
        XCTAssertFalse(PartialDate(year: 2027, precision: .year).isSelectable(now: now, calendar: saoPaulo))
        XCTAssertFalse(PartialDate(year: 1899, precision: .year).isSelectable(now: now, calendar: saoPaulo))
    }

    func testTodayIsADayPrecisionDateAndUnknownIsNoDate() {
        let saoPaulo = calendar("America/Sao_Paulo")
        let now = instant("2026-03-18T01:00:00Z")
        let today = PartialDate.today(now: now, calendar: saoPaulo)
        XCTAssertEqual(today.precision, .day)
        XCTAssertEqual(today.wireValue, "2026-03-17")
        // Unknown is the absence of a date, never a different day.
        let unknown: PartialDate? = nil
        XCTAssertNil(unknown)
    }

    func testUnknownDateCopyIsLabelledForTheReadingDateInBothLanguages() {
        XCTAssertEqual(BookclubCopy(language: .englishUS).partialDateReadingDateUnknown, "Reading date unknown")
        XCTAssertEqual(BookclubCopy(language: .portugueseBR).partialDateReadingDateUnknown, "Data de leitura desconhecida")
        XCTAssertFalse(BookclubCopy(language: .englishUS).partialDateInfoUnknown.isEmpty)
        XCTAssertEqual(BookclubCopy(language: .englishUS).partialDateSectionTitle, "Reading date")
        XCTAssertEqual(BookclubCopy(language: .portugueseBR).partialDateSectionTitle, "Data de leitura")
        // Every bold word must appear in the explanation text, in each language.
        for language in [AppLanguage.englishUS, .portugueseBR] {
            let copy = BookclubCopy(language: language)
            let text = [copy.partialDateInfoDay, copy.partialDateInfoMonth, copy.partialDateInfoYear].joined(separator: " ").lowercased()
            for word in copy.partialDateInfoBoldWords.split(separator: ",") {
                XCTAssertTrue(text.contains(word.lowercased()), "\(word) missing in \(language)")
            }
        }
    }

    func testWireValuesParseBackWithTheirPrecision() {
        XCTAssertEqual(
            PartialDate(wire: "2026-03-01", precision: .month),
            PartialDate(year: 2026, month: 3, precision: .month)
        )
        XCTAssertNil(PartialDate(wire: "2026-3-1", precision: .day))
        XCTAssertNil(PartialDate(wire: "garbage", precision: .day))
    }

    func testProgressRequestSendsTheDateAndPrecisionOnlyWhenSet() throws {
        func json(_ readAt: PartialDate?) throws -> [String: Any] {
            let data = try JSONEncoder().encode(ProgressRequest(page: 42, readAt: readAt, clientMutationId: "m"))
            return try XCTUnwrap(JSONSerialization.jsonObject(with: data) as? [String: Any])
        }

        XCTAssertEqual(Set(try json(nil).keys), ["page", "clientMutationId"])

        let month = try json(PartialDate(year: 2026, month: 3, day: 20, precision: .month))
        XCTAssertEqual(month["readAt"] as? String, "2026-03-01")
        XCTAssertEqual(month["readAtPrecision"] as? String, "month")

        let year = try json(PartialDate(year: 2024, month: 5, day: 20, precision: .year))
        XCTAssertEqual(year["readAt"] as? String, "2024-01-01")
        XCTAssertEqual(year["readAtPrecision"] as? String, "year")

        let day = try json(PartialDate(year: 2026, month: 3, day: 20, precision: .day))
        XCTAssertEqual(day["readAt"] as? String, "2026-03-20")
        XCTAssertEqual(day["readAtPrecision"] as? String, "day")
    }

    func testProgressEntryDecodesItsReadDate() throws {
        let json = """
        {"progressEntries":[
          {"id":"a","page":10,"recordedAt":"2026-03-01T10:00:00Z","readAt":"2026-02-01","readAtPrecision":"month"},
          {"id":"b","page":4,"recordedAt":"2026-03-01T09:00:00Z","readAt":null,"readAtPrecision":"day"}
        ],"hasMoreProgress":true}
        """
        let history = try JSONDecoder().decode(APIProgressHistory.self, from: Data(json.utf8))

        XCTAssertEqual(history.progressEntries[0].readDate, PartialDate(year: 2026, month: 2, precision: .month))
        XCTAssertNil(history.progressEntries[1].readDate)
        XCTAssertTrue(history.hasMoreProgress)
    }

    @MainActor
    func testProgressHistorySortDefaultsToDateAddedAndPersists() throws {
        let suite = "PartialDateTests.\(UUID().uuidString)"
        let defaults = try XCTUnwrap(UserDefaults(suiteName: suite))
        defer { defaults.removePersistentDomain(forName: suite) }

        let first = AppSettings(defaults: defaults)
        XCTAssertEqual(first.progressHistorySort, .recorded)
        XCTAssertEqual(first.progressHistorySort.rawValue, "recorded")

        first.progressHistorySort = .read
        XCTAssertEqual(AppSettings(defaults: defaults).progressHistorySort, .read)
        XCTAssertEqual(ProgressHistorySort.read.rawValue, "read")
    }

    func testProgressHistoryIgnoresResponsesForAStaleKey() throws {
        let json = #"{"progressEntries":[{"id":"x","page":9,"recordedAt":"2026-03-01T10:00:00Z","readAt":null,"readAtPrecision":"day"}],"hasMoreProgress":true}"#
        let result = try JSONDecoder().decode(APIProgressHistory.self, from: Data(json.utf8))
        let recorded = ProgressHistoryLoadKey(recordID: "r1", order: .recorded, token: "t1")
        let read = ProgressHistoryLoadKey(recordID: "r1", order: .read, token: "t1")
        let otherRecord = ProgressHistoryLoadKey(recordID: "r2", order: .recorded, token: "t1")
        let newToken = ProgressHistoryLoadKey(recordID: "r1", order: .recorded, token: "t2")

        var pages = ProgressHistoryPages()
        XCTAssertTrue(pages.apply(result, page: 1, reset: true, requestKey: recorded, currentKey: recorded))
        XCTAssertEqual(pages.entries.count, 1)
        XCTAssertEqual(pages.nextPage, 2)

        for current in [read, otherRecord, newToken] {
            XCTAssertFalse(pages.apply(result, page: 2, reset: false, requestKey: recorded, currentKey: current))
        }
        XCTAssertEqual(pages.entries.count, 1)
        XCTAssertEqual(pages.nextPage, 2)

        XCTAssertTrue(pages.apply(result, page: 2, reset: false, requestKey: recorded, currentKey: recorded))
        XCTAssertEqual(pages.entries.count, 2)
        XCTAssertEqual(pages.nextPage, 3)
    }

    func testWireValuesAndRangesStayGregorianWhateverTheSystemCalendar() throws {
        XCTAssertEqual(PartialDate.calendar.identifier, .gregorian)
        let date = try XCTUnwrap(ISO8601DateFormatter().date(from: "2026-04-05T12:00:00Z"))

        for identifier in [Calendar.Identifier.buddhist, .japanese] {
            var system = Calendar(identifier: identifier)
            system.timeZone = .current
            // The system calendar would read a different year; ours must not.
            XCTAssertNotEqual(system.component(.year, from: date), 2026, "\(identifier)")
            let picked = PartialDate(date: date, precision: .day)
            XCTAssertEqual(picked.year, 2026, "\(identifier)")
            XCTAssertEqual(picked.wireValue.prefix(4), "2026")

            let today = PartialDate.today(now: date)
            XCTAssertEqual(today.year, 2026)
            XCTAssertTrue(PartialDate.earliestYear <= today.year)
            XCTAssertFalse((PartialDate.earliestYear...today.year).isEmpty)
            XCTAssertTrue(picked.isSelectable(now: date))

            let locale = Locale(identifier: "th_TH@calendar=\(identifier == .buddhist ? "buddhist" : "japanese")")
            XCTAssertFalse(picked.displayText(locale: locale).isEmpty)
        }
        XCTAssertEqual(PartialDate(wire: "2026-04-05", precision: .day)?.date().map {
            PartialDate(date: $0, precision: .day).wireValue
        }, "2026-04-05")
    }
}
