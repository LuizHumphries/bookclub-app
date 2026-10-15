import SwiftUI

struct StreakDayCell: View {
    let day: CalendarDay
    let record: ReadingCalendarDay?
    let isToday: Bool
    let isFuture: Bool
    let copy: BookclubCopy
    let locale: Locale
    var onSelect: ((CalendarDay) -> Void)?

    private var pages: Int { isFuture ? 0 : (record?.pagesAdvanced ?? 0) }
    private var marker: BookclubReadingVolumeMarker? { BookclubReadingVolumeMarker(pagesAdvanced: pages) }
    private var cornerRadius: CGFloat { BookclubRadius.sm }

    var body: some View {
        Group {
            if let onSelect, !isFuture {
                Button { onSelect(day) } label: { cell }
                    .buttonStyle(.plain)
            } else {
                cell
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.streakDayAccessibility(date: dateLabel, pages: pages, isToday: isToday))
        .accessibilityHint(onSelect != nil && !isFuture ? copy.streakDayLogHint : "")
        .accessibilityAddTraits(onSelect != nil && !isFuture ? .isButton : [])
        .accessibilityIdentifier("home.streak.day.\(day.iso)")
        .background {
            // A marker element so flows (and Android parity) can tell read days from blank ones.
            if let marker {
                Color.clear
                    .accessibilityElement(children: .ignore)
                    .accessibilityIdentifier("home.streak.day-mark.\(day.iso)")
            }
        }
        .background {
            if let marker {
                Color.clear
                    .accessibilityElement(children: .ignore)
                    .accessibilityIdentifier("home.streak.marker.\(marker.rawValue).\(day.iso)")
            }
        }
    }

    private var cell: some View {
        VStack(spacing: 0) {
            Text(verbatim: String(day.day))
                .bookclubText(.labelSm)
                .foregroundStyle(
                    isFuture
                        ? BookclubColor.onSurfaceVariant.opacity(BookclubEmphasis.disabledOpacity)
                        : BookclubColor.onSurface
                )
                .lineLimit(1)
                .minimumScaleFactor(BookclubFlameTierStyle.calendarLabelMinScale)
                .monospacedDigit()
            if let marker {
                ReadingVolumeMarkerImage(marker: marker)
            }
        }
        .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
        .contentShape(Rectangle())
        .overlay {
            if isToday {
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(BookclubColor.primary, lineWidth: BookclubRadius.ghostBorder)
            }
        }
    }

    private var dateLabel: String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0) ?? calendar.timeZone
        guard let date = calendar.date(from: DateComponents(year: day.year, month: day.month, day: day.day)) else {
            return day.iso
        }
        let formatter = DateFormatter()
        formatter.locale = locale
        formatter.calendar = calendar
        formatter.timeZone = calendar.timeZone
        formatter.setLocalizedDateFormatFromTemplate("MMMMd")
        return formatter.string(from: date)
    }
}
