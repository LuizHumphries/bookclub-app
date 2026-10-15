import Foundation
import Observation

struct CalendarMonth: Hashable, Comparable, Sendable {
    let year: Int
    let month: Int

    init(year: Int, month: Int) {
        self.year = year
        self.month = month
    }

    init(containing day: CalendarDay) {
        self.init(year: day.year, month: day.month)
    }

    static func < (lhs: CalendarMonth, rhs: CalendarMonth) -> Bool {
        (lhs.year, lhs.month) < (rhs.year, rhs.month)
    }

    func adding(months delta: Int) -> CalendarMonth {
        let index = year * 12 + (month - 1) + delta
        return CalendarMonth(year: Int((Double(index) / 12).rounded(.down)), month: ((index % 12) + 12) % 12 + 1)
    }

    var firstDay: CalendarDay { CalendarDay(year: year, month: month, day: 1) }

    func dayCount(calendar: Calendar = Calendar(identifier: .gregorian)) -> Int {
        var calendar = calendar
        calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
        let date = calendar.date(from: DateComponents(year: year, month: month, day: 1)) ?? Date(timeIntervalSince1970: 0)
        return calendar.range(of: .day, in: .month, for: date)?.count ?? 30
    }

    var lastDay: CalendarDay { CalendarDay(year: year, month: month, day: dayCount()) }

    /// Empty cells before day 1 so the grid starts on the reader's first weekday.
    func leadingBlanks(firstWeekday: Int) -> Int {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
        guard let date = calendar.date(from: DateComponents(year: year, month: month, day: 1)) else { return 0 }
        let weekday = calendar.component(.weekday, from: date)
        return (weekday - firstWeekday + 7) % 7
    }

    /// Grid rows every month occupies (6 x 7), so paging never changes the calendar's height.
    static let gridWeekRows = 6
    static var gridCellCount: Int { gridWeekRows * 7 }

    /// Trailing empty cells that pad the month out to the fixed grid.
    func trailingBlanks(firstWeekday: Int) -> Int {
        max(0, Self.gridCellCount - leadingBlanks(firstWeekday: firstWeekday) - dayCount())
    }

    /// A localized month and year title built from components, not from the device time zone.
    func title(locale: Locale) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
        guard let date = calendar.date(from: DateComponents(year: year, month: month, day: 1)) else { return "" }
        let formatter = DateFormatter()
        formatter.locale = locale
        formatter.calendar = calendar
        formatter.timeZone = calendar.timeZone
        formatter.setLocalizedDateFormatFromTemplate("MMMM yyyy")
        return formatter.string(from: date)
    }
}
