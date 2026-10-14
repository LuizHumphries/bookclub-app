import SwiftUI

/// The Home streak section: a serif title with the streak line beneath, then the framed calendar.
/// It sits directly under the Home status card and is independent of Reading now.
struct StreakCalendarSection: View {
    let store: StreakStore
    let copy: BookclubCopy
    let language: AppLanguage
    /// Tapping a day that is not in the future; nil makes the calendar read-only.
    var onSelectDay: ((CalendarDay) -> Void)?
    @State private var isShowingInfo = false

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                HStack(spacing: BookclubSpace.s1) {
                    Text(copy.streakCalendarTitle)
                        .bookclubText(.headlineLg)
                        .foregroundStyle(BookclubColor.onSurface)
                        .accessibilityAddTraits(.isHeader)
                    Spacer(minLength: 0)
                    // The reading-volume key lives behind this button instead of under the grid.
                    Button {
                        isShowingInfo = true
                    } label: {
                        Image(systemName: "info.circle")
                            .bookclubIcon(BookclubIcon.md)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .accessibilityLabel(copy.streakInfoLabel)
                    .accessibilityIdentifier("home.streak.info")
                }
            }
            StreakCalendarCard(store: store, copy: copy, language: language, onSelectDay: onSelectDay)
        }
        .sheet(isPresented: $isShowingInfo) {
            StreakInfoSheet(copy: copy)
        }
    }
}
