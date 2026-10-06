import Foundation

enum DatePrecision: String, CaseIterable, Sendable {
    case day
    case month
    case year
}

/// A date the reader knows only to some precision. It is calendar components, never an
/// instant: the wire value is built from the components, so no timezone can move it.
struct PartialDate: Equatable, Hashable, Sendable {
    /// The earliest year the Year and Month wheels offer.
    static let earliestYear = 1900

    let precision: DatePrecision
    let year: Int
    /// 1 when the precision is `.year`.
    let month: Int
    /// 1 when the precision is `.month` or `.year`.
    let day: Int

    /// Normalises to the first day of the period the precision names.
    init(year: Int, month: Int = 1, day: Int = 1, precision: DatePrecision) {
        self.precision = precision
        self.year = year
        self.month = precision == .year ? 1 : month
        self.day = precision == .day ? day : 1
    }

    init(date: Date, precision: DatePrecision, calendar: Calendar = .current) {
        let parts = calendar.dateComponents([.year, .month, .day], from: date)
        self.init(
            year: parts.year ?? Self.earliestYear,
            month: parts.month ?? 1,
            day: parts.day ?? 1,
            precision: precision
        )
    }

    /// Reads an API `yyyy-MM-dd` date with its precision.
    init?(wire: String, precision: DatePrecision) {
        let parts = wire.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3, wire.count == 10 else { return nil }
        self.init(year: parts[0], month: parts[1], day: parts[2], precision: precision)
    }

    var wireValue: String {
        String(format: "%04d-%02d-%02d", year, month, day)
    }

    /// A local date at noon, which stays on the same calendar day across DST gaps.
    func date(calendar: Calendar = .current) -> Date? {
        calendar.date(from: DateComponents(year: year, month: month, day: day, hour: 12))
    }

    func displayText(locale: Locale, calendar: Calendar = .current) -> String {
        guard let date = date(calendar: calendar) else { return wireValue }
        let formatter = DateFormatter()
        formatter.locale = locale
        formatter.calendar = calendar
        formatter.timeZone = calendar.timeZone
        switch precision {
        case .day: formatter.setLocalizedDateFormatFromTemplate("ddMMyyyy")
        case .month: formatter.setLocalizedDateFormatFromTemplate("MMMMyyyy")
        case .year: formatter.setLocalizedDateFormatFromTemplate("yyyy")
        }
        return formatter.string(from: date)
    }

    /// The latest date the reader can pick: the end of their local today.
    static func today(now: Date = Date(), calendar: Calendar = .current) -> PartialDate {
        PartialDate(date: now, precision: .day, calendar: calendar)
    }

    func isSelectable(now: Date = Date(), calendar: Calendar = .current) -> Bool {
        let today = Self.today(now: now, calendar: calendar)
        return (year, month, day) <= (today.year, today.month, today.day)
            && year >= Self.earliestYear
    }
}
