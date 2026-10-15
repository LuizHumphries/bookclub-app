import Foundation
import Observation
import SwiftUI

/// "October 5" / "5 de outubro", built from components so the day never shifts across zones.
func streakDayLabel(_ day: CalendarDay, language: AppLanguage) -> String {
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
    guard let date = calendar.date(from: DateComponents(year: day.year, month: day.month, day: day.day)) else {
        return day.iso
    }
    let formatter = DateFormatter()
    formatter.locale = Locale(identifier: language == .englishUS ? "en_US" : "pt_BR")
    formatter.calendar = calendar
    formatter.timeZone = calendar.timeZone
    formatter.setLocalizedDateFormatFromTemplate("MMMMd")
    return formatter.string(from: date)
}
