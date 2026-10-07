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

    var borderWidth: CGFloat {
        switch self {
        case .none: BookclubFlameTierStyle.noneWidth
        case .ember: BookclubFlameTierStyle.emberWidth
        case .flame: BookclubFlameTierStyle.flameWidth
        case .blaze: BookclubFlameTierStyle.blazeWidth
        case .inferno: BookclubFlameTierStyle.infernoWidth
        case .legend: BookclubFlameTierStyle.legendWidth
        }
    }

    var glowOpacity: Double {
        switch self {
        case .none, .ember, .flame: 0
        case .blaze: BookclubFlameTierStyle.blazeGlowOpacity
        case .inferno: BookclubFlameTierStyle.infernoGlowOpacity
        case .legend: BookclubFlameTierStyle.legendGlowOpacity
        }
    }

    /// Texture escalates beside weight: dashed, solid, solid with glow, then a second ring.
    var isDashed: Bool { self == .ember }
    var hasInnerRing: Bool { self == .inferno || self == .legend }
}

/// The calendar's border. It is static: tiers differ by colour, weight, texture and glow, so
/// Reduce Motion needs no alternative and dark mode follows the token's dark value.
private struct FlameTierBorder: ViewModifier {
    let tier: FlameTier
    let cornerRadius: CGFloat

    func body(content: Content) -> some View {
        content
            .overlay {
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(
                        tier.color,
                        style: StrokeStyle(
                            lineWidth: tier.borderWidth,
                            dash: tier.isDashed ? BookclubFlameTierStyle.dashedPattern : []
                        )
                    )
                    .allowsHitTesting(false)
            }
            .overlay {
                if tier.hasInnerRing {
                    RoundedRectangle(
                        cornerRadius: max(cornerRadius - BookclubFlameTierStyle.innerRingInset, 0),
                        style: .continuous
                    )
                    .inset(by: BookclubFlameTierStyle.innerRingInset + tier.borderWidth)
                    .strokeBorder(
                        tier.color.opacity(BookclubFlameTierStyle.innerRingOpacity),
                        lineWidth: BookclubFlameTierStyle.innerRingWidth
                    )
                    .allowsHitTesting(false)
                }
            }
            .shadow(
                color: tier.color.opacity(tier.glowOpacity),
                radius: tier.glowOpacity > 0 ? BookclubFlameTierStyle.glowRadius : 0
            )
    }
}

/// The flame and the day count that sit beside the Home reading header. Callers hide it at 0.
struct StreakFlameBadge: View {
    let days: Int
    let tier: FlameTier
    let copy: BookclubCopy

    var body: some View {
        HStack(spacing: BookclubSpace.micro) {
            Image(systemName: "flame.fill")
                .bookclubIcon(BookclubIcon.md)
                .foregroundStyle(tier == .none ? FlameTier.ember.color : tier.color)
            Text(verbatim: String(days))
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)
                .monospacedDigit()
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.streakAccessibility(days))
        .accessibilityIdentifier("home.streak.flame")
    }
}

/// Home's month calendar. Read days carry a book mark, today is outlined, and days after
/// today are inert. Only the reader's own days appear here.
struct StreakCalendarCard: View {
    let store: StreakStore
    let copy: BookclubCopy
    let language: AppLanguage

    private var locale: Locale { Locale(identifier: language == .englishUS ? "en_US" : "pt_BR") }

    private var columns: [GridItem] {
        Array(repeating: GridItem(.flexible(), spacing: BookclubSpace.micro), count: 7)
    }

    private var firstWeekday: Int { Calendar(identifier: .gregorian).firstWeekday }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            monthHeader
            weekdayRow
            LazyVGrid(columns: columns, spacing: BookclubSpace.micro) {
                let blanks = store.visibleMonth.leadingBlanks(firstWeekday: firstWeekday)
                ForEach(0..<(blanks + store.visibleMonth.dayCount()), id: \.self) { index in
                    if index < blanks {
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
                            record: store.day(day),
                            isToday: day == store.today,
                            isFuture: day > store.today,
                            copy: copy,
                            locale: locale
                        )
                    }
                }
            }
            if store.monthFailed {
                HStack(spacing: BookclubSpace.s1) {
                    Text(copy.streakCalendarUnavailable)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                    Button(copy.streakCalendarRetry) { store.retry() }
                        .bookclubText(.labelBold)
                        .frame(minHeight: BookclubSpace.tapTarget)
                }
            }
        }
        .padding(BookclubSpace.s2)
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .modifier(FlameTierBorder(tier: store.flameTier, cornerRadius: BookclubRadius.card))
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

    private var books: Int { isFuture ? 0 : (record?.bookCount ?? 0) }
    private var cornerRadius: CGFloat { BookclubRadius.sm }

    var body: some View {
        ZStack {
            if books > 0 {
                mark
            } else {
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
            }
        }
        .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
        .overlay {
            if isToday {
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(BookclubColor.primary, lineWidth: BookclubRadius.ghostBorder)
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.streakDayAccessibility(date: dateLabel, books: books, isToday: isToday))
        .accessibilityIdentifier("home.streak.day.\(day.iso)")
        .background {
            // A marker element so flows (and Android parity) can tell read days from blank ones.
            if books > 0 {
                Color.clear
                    .accessibilityElement(children: .ignore)
                    .accessibilityIdentifier("home.streak.day-mark.\(day.iso)")
            }
        }
    }

    /// One cover when one book was read; a stacked second cover and a count when several.
    @ViewBuilder
    private var mark: some View {
        let shown = record?.books ?? []
        ZStack(alignment: .bottomTrailing) {
            ZStack {
                if shown.count > 1 {
                    thumbnail(shown[1])
                        .offset(x: BookclubSpace.micro, y: -BookclubSpace.micro)
                        .opacity(BookclubFlameTierStyle.stackedCoverOpacity)
                }
                thumbnail(shown.first)
            }
            .padding(BookclubSpace.micro)

            if books > 1 {
                Text(verbatim: String(books))
                    .bookclubText(.labelSm)
                    .monospacedDigit()
                    .foregroundStyle(BookclubColor.onPrimary)
                    .padding(.horizontal, BookclubSpace.micro)
                    .background(BookclubColor.primary, in: Capsule())
            }
        }
    }

    private func thumbnail(_ book: ReadingCalendarBook?) -> some View {
        ZStack {
            BookclubColor.primaryFixed
            if let book, let url = book.coverUrl.flatMap(URL.init(string:)) {
                BookclubCover(title: book.title, url: url, size: .sm, fillsWidth: true, showsChrome: false)
            } else {
                Image(systemName: "book.closed.fill")
                    .font(.system(size: BookclubIcon.xs))
                    .foregroundStyle(BookclubColor.primary)
            }
        }
        .aspectRatio(BookclubCoverMetric.widthToHeightRatio, contentMode: .fit)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.cover, style: .continuous))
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
