import Foundation
import Observation
import SwiftUI

/// What tapping a calendar day means. The window mirrors the API: a claimed day counts only
/// within 7 days before the reader's today (and only if it touches an existing run).
enum StreakDayKind: Equatable, Sendable {
    case future
    case today
    /// Within the 7-day window: may count toward the streak when adjacent to a run.
    case catchUp
    /// Older than the window: pages are saved, but the day cannot count toward the streak.
    case tooOld

    static let windowDays = 7

    static func classify(_ day: CalendarDay, today: CalendarDay) -> StreakDayKind {
        if day > today { return .future }
        if day == today { return .today }
        return daysBetween(day, today) <= windowDays ? .catchUp : .tooOld
    }

    static func daysBetween(_ earlier: CalendarDay, _ later: CalendarDay) -> Int {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
        func date(_ day: CalendarDay) -> Date {
            calendar.date(from: DateComponents(year: day.year, month: day.month, day: day.day)) ?? Date(timeIntervalSince1970: 0)
        }
        return calendar.dateComponents([.day], from: date(earlier), to: date(later)).day ?? 0
    }

    var isLoggable: Bool { self != .future }
}
