import Foundation
import Observation
import SwiftUI

/// The reader's "today" at submission: the current instant read in the profile time zone
/// (`reading-stats.timeZone`), never earlier than the profile today seen at open. Falls back to
/// the device zone when the profile zone is missing or unknown.
enum StreakDayLogClock {
    static func todayAtSubmit(openToday: CalendarDay, profileTimeZone: String?, now: Date) -> CalendarDay {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = profileTimeZone.flatMap(TimeZone.init(identifier:)) ?? .current
        return max(openToday, CalendarDay(now, calendar: calendar))
    }
}
