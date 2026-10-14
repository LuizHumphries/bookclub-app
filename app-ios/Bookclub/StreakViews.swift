import SwiftUI

extension FlameTier {
    /// Border and flame colour for the tier, from `components.streakCalendar.tier`.
    var color: Color {
        switch self {
        case .none: BookclubColor.outlineVariant
        case .ember: BookclubFlameTierStyle.emberColor
        case .flame: BookclubFlameTierStyle.flameColor
        case .blaze: BookclubFlameTierStyle.blazeColor
        case .inferno: BookclubFlameTierStyle.infernoColor
        case .legend: BookclubFlameTierStyle.legendColor
        }
    }
}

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
                StreakHeaderLine(
                    days: store.currentStreak,
                    tier: store.flameTier,
                    failed: store.hasLoadFailure,
                    copy: copy
                )
            }
            StreakCalendarCard(store: store, copy: copy, language: language, onSelectDay: onSelectDay)
        }
        .sheet(isPresented: $isShowingInfo) {
            StreakInfoSheet(copy: copy)
        }
    }
}

/// What the Some / More / Lots day markers mean: the marker art, its label and its page range.
struct StreakInfoSheet: View {
    let copy: BookclubCopy
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.streakInfoTitle)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)
                Text(copy.streakInfoIntro)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .fixedSize(horizontal: false, vertical: true)
                VStack(alignment: .leading, spacing: BookclubSpace.s2) {
                    ForEach(BookclubReadingVolumeMarker.allCases, id: \.self) { marker in
                        HStack(spacing: BookclubSpace.s1) {
                            ReadingVolumeMarkerImage(marker: marker)
                            VStack(alignment: .leading, spacing: 0) {
                                Text(copy.readingVolumeLabel(marker))
                                    .bookclubText(.labelBold)
                                    .foregroundStyle(BookclubColor.onSurface)
                                Text(copy.readingVolumeDetail(marker))
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                            }
                            Spacer(minLength: 0)
                        }
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(copy.readingVolumeAccessibility(marker))
                        .accessibilityIdentifier("home.streak.info.\(marker.rawValue)")
                    }
                }
                Button(copy.doneAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true))
                    .accessibilityIdentifier("home.streak.info.done")
            }
            .padding(BookclubSpace.containerMargin)
        }
        .scrollBounceBehavior(.basedOnSize)
        .bookclubSheet([.medium, .large])
        .accessibilityIdentifier("home.streak.info.sheet")
    }
}

/// "7 day streak", "Streak unavailable" on failure, and nothing at 0.
struct StreakHeaderLine: View {
    let days: Int
    let tier: FlameTier
    let failed: Bool
    let copy: BookclubCopy

    var body: some View {
        if failed {
            Text(copy.streakUnavailable)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .accessibilityIdentifier("home.streak.flame")
        } else if days > 0 {
            HStack(spacing: BookclubSpace.micro) {
                Image(systemName: "flame.fill")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(tier == .none ? FlameTier.ember.color : tier.color)
                    .accessibilityHidden(true)
                Text(copy.streakHeader(days: days, tier: tier))
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(copy.streakHeaderAccessibility(days: days, tier: tier))
            .accessibilityIdentifier("home.streak.flame")
        }
    }
}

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

private struct StreakDayCell: View {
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

/// Vector medallion for streak badges, which ship without raster art. A flame grows with
/// the milestone so locked and earned badges stay recognisable; the badge view applies
/// the same saturation and opacity as for the raster coins.
struct StreakBadgeArt: View {
    let id: String

    static let milestones = [3, 5, 7, 14, 21, 30, 50, 100, 200, 365]

    static func days(for id: String) -> Int? {
        guard id.hasPrefix("streak_days_") else { return nil }
        return Int(id.dropFirst("streak_days_".count))
    }

    static func handles(_ id: String) -> Bool { days(for: id) != nil }

    /// The tier colour a milestone belongs to, matching the API's tier thresholds.
    private var tier: FlameTier {
        switch Self.days(for: id) ?? 0 {
        case ..<3: .ember
        case 3...6: .flame
        case 7...29: .blaze
        case 30...99: .inferno
        default: .legend
        }
    }

    var body: some View {
        GeometryReader { proxy in
            let side = min(proxy.size.width, proxy.size.height)
            ZStack {
                Circle().fill(BookclubColor.primaryFixed)
                Circle().strokeBorder(tier.color, lineWidth: max(side * BookclubFlameTierStyle.medallionBorderWidthRatio, BookclubFlameTierStyle.medallionMinBorderWidth))
                VStack(spacing: side * BookclubFlameTierStyle.medallionSpacingRatio) {
                    Image(systemName: "flame.fill")
                        .font(.system(size: side * BookclubFlameTierStyle.medallionFlameSizeRatio, weight: .semibold))
                        .foregroundStyle(tier.color)
                    Text(verbatim: String(Self.days(for: id) ?? 0))
                        .font(.system(size: side * BookclubFlameTierStyle.medallionNumberSizeRatio, weight: .bold, design: .rounded))
                        .foregroundStyle(BookclubColor.onSurface)
                        .minimumScaleFactor(BookclubFlameTierStyle.medallionNumberMinScale)
                        .lineLimit(1)
                }
            }
            .frame(width: side, height: side)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .accessibilityHidden(true)
    }
}

/// The vector day marker; the dark variant is chosen from the resolved colour scheme.
struct ReadingVolumeMarkerImage: View {
    let marker: BookclubReadingVolumeMarker
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        Image(colorScheme == .dark ? marker.darkAssetName : marker.lightAssetName)
            .resizable()
            .scaledToFit()
            .frame(width: BookclubReadingVolumeMarker.sizePoints, height: BookclubReadingVolumeMarker.sizePoints)
            .accessibilityHidden(true)
    }
}

/// The calendar's frame: a constant-width gradient stroke for the tier.
/// Width and layout never change between tiers.
struct StreakFrame: ViewModifier {
    let tier: FlameTier
    let cornerRadius: CGFloat

    func body(content: Content) -> some View {
        let style = BookclubStreakFrameStyle.style(for: tier)
        content
            .overlay {
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(
                        LinearGradient(
                            colors: [style.gradientStart, style.gradientEnd],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: BookclubStreakFrameStyle.borderWidth
                    )
                    .allowsHitTesting(false)
                    .accessibilityHidden(true)
            }
            .accessibilityIdentifier("home.streak.frame.\(tier.rawValue)")
    }
}


/// The month's reading days and pages as two big numerals on a soft reading-progress wash.
/// While the month loads each numeral is replaced in place by a spinner of the same size, and a
/// month with no reading shows one friendly line in the same slot, so the block never changes height.
private struct StreakMonthSummaryBlock: View {
    let copy: BookclubCopy
    let readingDays: Int
    let pages: Int
    let isLoading: Bool
    let isHidden: Bool

    private var isEmpty: Bool { !isLoading && !isHidden && readingDays == 0 }

    var body: some View {
        let labels = copy.streakMonthStatLabels(readingDays: isLoading ? 2 : readingDays, pages: isLoading ? 2 : pages)
        ZStack {
            if isEmpty {
                Text(copy.streakMonthEmpty())
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, BookclubSpace.stackSm)
                    .accessibilityIdentifier("home.streak.summary")
            } else {
                HStack(spacing: 0) {
                    stat(value: readingDays, label: labels.readingDays, id: "days")
                    Rectangle()
                        .fill(BookclubColor.tertiary.opacity(0.24))
                        .frame(width: 1, height: 28)
                        .accessibilityHidden(true)
                    stat(value: pages, label: labels.pages, id: "pages")
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(isLoading ? "\(labels.readingDays), \(labels.pages)" : copy.streakMonthSummary(readingDays: readingDays, pages: pages))
                .accessibilityIdentifier(isLoading ? "home.streak.summary.loading" : "home.streak.summary")
            }
        }
        .frame(maxWidth: .infinity, minHeight: 64)
        .background(BookclubColor.tertiaryTint10, in: RoundedRectangle(cornerRadius: BookclubRadius.reactionMessage, style: .continuous))
        .opacity(isHidden ? 0 : 1)
        .accessibilityHidden(isHidden)
        .animation(.easeOut(duration: 0.18), value: isLoading)
    }

    private func stat(value: Int, label: String, id: String) -> some View {
        VStack(spacing: BookclubSpace.tightGap) {
            ZStack {
                Text(value.formatted())
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.tertiary)
                    .monospacedDigit()
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
                    .contentTransition(.numericText(value: Double(value)))
                    .opacity(isLoading ? 0 : 1)
                if isLoading {
                    ProgressView().tint(BookclubColor.tertiary)
                }
            }
            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, BookclubSpace.micro)
    }
}
