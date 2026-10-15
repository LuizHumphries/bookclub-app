import SwiftUI

/// Home's month calendar. Read days carry a reading-volume marker, today is outlined, and days after
/// today are inert. Only the reader's own days appear here.
struct StreakCalendarCard: View {
    let store: StreakStore
    let copy: BookclubCopy
    let language: AppLanguage
    var onSelectDay: ((CalendarDay) -> Void)?

    private var locale: Locale { Locale(identifier: language == .englishUS ? "en_US" : "pt_BR") }

    private var columns: [GridItem] {
        Array(repeating: GridItem(.flexible(), spacing: BookclubSpace.micro), count: 7)
    }

    private var firstWeekday: Int { Calendar(identifier: .gregorian).firstWeekday }

    var body: some View {
        let failed = store.hasLoadFailure
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            // The month's reading days and pages sit above the month selector, with a bottom
            // border. The line is always shown: while the month loads each number is replaced by a
            // small spinner (a pending month never reads as zero), so nothing hides or reflows.
            // Only when history is unavailable does the line keep its height but go invisible.
            let loading = !failed && !store.isVisibleMonthLoaded
            let summary = (failed || loading) ? (readingDays: 0, pages: 0) : store.monthSummary
            StreakMonthSummaryBlock(
                copy: copy,
                streakDays: store.currentStreak,
                tier: store.flameTier,
                readingDays: summary.readingDays,
                pages: summary.pages,
                isLoading: loading,
                isHidden: failed
            )
            Divider()
                .opacity(failed ? 0 : 1)
                .accessibilityHidden(failed)
                .accessibilityIdentifier(failed ? "home.streak.summary.divider.placeholder" : "home.streak.summary.divider")
            monthHeader
            weekdayRow
            LazyVGrid(columns: columns, spacing: BookclubSpace.micro) {
                let blanks = store.visibleMonth.leadingBlanks(firstWeekday: firstWeekday)
                let monthEnd = blanks + store.visibleMonth.dayCount()
                // Always six week rows so months of different lengths share one height.
                ForEach(0..<CalendarMonth.gridCellCount, id: \.self) { index in
                    if index < blanks || index >= monthEnd {
                        Color.clear.frame(minHeight: BookclubSpace.tapTarget)
                            .accessibilityHidden(true)
                    } else {
                        let day = CalendarDay(
                            year: store.visibleMonth.year,
                            month: store.visibleMonth.month,
                            day: index - blanks + 1
                        )
                        StreakDayCell(
                            day: day,
                            record: failed ? nil : store.day(day),
                            isToday: day == store.today,
                            isFuture: day > store.today,
                            copy: copy,
                            locale: locale,
                            onSelect: onSelectDay
                        )
                    }
                }
            }
            if failed {
                Divider()
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(copy.streakHistoryUnavailableTitle)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.streakHistoryUnavailableBody)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                    Button(copy.streakCalendarRetry) { store.retry() }
                        .bookclubText(.labelBold)
                        .frame(minHeight: BookclubSpace.tapTarget)
                        .accessibilityIdentifier("home.streak.retry")
                }
                .accessibilityElement(children: .contain)
                .accessibilityIdentifier("home.streak.unavailable")
            }
        }
        .padding(BookclubSpace.s2)
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .modifier(StreakFrame(tier: store.displayedTier, cornerRadius: BookclubRadius.card))
        .accessibilityElement(children: .contain)
        .accessibilityLabel(copy.streakCalendarTitle)
        .accessibilityIdentifier("home.streak.calendar")
    }

    private var monthHeader: some View {
        HStack(spacing: BookclubSpace.s1) {
            Button {
                store.showPreviousMonth()
            } label: {
                Image(systemName: "chevron.left")
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel(copy.streakCalendarPreviousMonth)
            .accessibilityIdentifier("home.streak.previous-month")

            Text(store.visibleMonth.title(locale: locale))
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)
                .frame(maxWidth: .infinity)
                .multilineTextAlignment(.center)
                .accessibilityAddTraits(.isHeader)
                .accessibilityIdentifier("home.streak.month")

            Button {
                store.showNextMonth()
            } label: {
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .contentShape(Rectangle())
            }
            .disabled(!store.canShowNextMonth)
            .accessibilityLabel(copy.streakCalendarNextMonth)
            .accessibilityIdentifier("home.streak.next-month")
        }
        .foregroundStyle(BookclubColor.onSurface)
    }

    private var weekdayRow: some View {
        let symbols = weekdaySymbols
        return LazyVGrid(columns: columns, spacing: 0) {
            ForEach(Array(symbols.enumerated()), id: \.offset) { _, symbol in
                Text(symbol)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(1)
                    .minimumScaleFactor(BookclubFlameTierStyle.calendarLabelMinScale)
            }
        }
        .accessibilityHidden(true)
    }

    private var weekdaySymbols: [String] {
        var calendar = Calendar(identifier: .gregorian)
        calendar.locale = locale
        let symbols = calendar.veryShortStandaloneWeekdaySymbols
        let offset = firstWeekday - 1
        return Array(symbols[offset...] + symbols[..<offset])
    }
}
