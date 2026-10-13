import SwiftUI

/// One control for every date a reader may know only roughly: a precision selector and the
/// native control that fits it, always visible and starting on the bound value (callers pass
/// today for a new date). A separate, labelled "unknown" choice emits no date, and an (i)
/// button explains what is saved for unknown, day, month and year. It emits calendar
/// components, never an instant.
struct BookclubPartialDatePicker: View {
    let title: String
    let unknownLabel: String
    let copy: BookclubCopy
    let identifier: String
    let unknownIdentifier: String
    @Binding var value: PartialDate?

    @State private var isUnknown: Bool
    @State private var isShowingInfo = false
    @State private var precision: DatePrecision
    @State private var year: Int
    @State private var month: Int
    @State private var day: Int

    init(
        title: String,
        unknownLabel: String,
        copy: BookclubCopy,
        identifier: String,
        unknownIdentifier: String? = nil,
        value: Binding<PartialDate?>,
        now: Date = Date()
    ) {
        self.title = title
        self.unknownLabel = unknownLabel
        self.copy = copy
        self.identifier = identifier
        self.unknownIdentifier = unknownIdentifier ?? "\(identifier).unknown"
        _value = value
        let seed = value.wrappedValue ?? PartialDate.today(now: now)
        _isUnknown = State(initialValue: value.wrappedValue == nil)
        _precision = State(initialValue: value.wrappedValue?.precision ?? .day)
        _year = State(initialValue: seed.year)
        _month = State(initialValue: seed.month)
        _day = State(initialValue: seed.day)
    }

    private var today: PartialDate { PartialDate.today() }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubPartialDatePickerMetric.gap) {
            // The section header separates the date from the quick-adjust row above it, and
            // the info button belongs to this header.
            HStack(spacing: BookclubPartialDatePickerMetric.gap) {
                Text(copy.partialDateSectionTitle)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)
                Spacer(minLength: 0)
                Button {
                    isShowingInfo = true
                } label: {
                    Image(systemName: "info.circle")
                        .frame(
                            minWidth: BookclubPartialDatePickerMetric.minimumTarget,
                            minHeight: BookclubPartialDatePickerMetric.minimumTarget
                        )
                        .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .accessibilityLabel(copy.partialDateInfoLabel)
                .accessibilityIdentifier("\(identifier).info")
            }

            // While the date is unknown the date controls are inert and dimmed; picking a
            // date or precision again re-enables them.
            VStack(alignment: .leading, spacing: BookclubPartialDatePickerMetric.gap) {
                Picker(copy.partialDatePrecisionLabel, selection: Binding(
                    get: { precision },
                    set: { precision = $0; clamp(); markKnown() }
                )) {
                    ForEach(DatePrecision.allCases, id: \.self) { option in
                        Text(copy.partialDatePrecision(option)).tag(option)
                            .accessibilityIdentifier("\(identifier).precision.\(option.rawValue)")
                    }
                }
                .pickerStyle(.segmented)
                .accessibilityIdentifier("\(identifier).precision")

                control
            }
            .disabled(isUnknown)
            .opacity(isUnknown ? BookclubEmphasis.disabledOpacity : 1)

            Button {
                isUnknown.toggle()
                emit()
            } label: {
                HStack(spacing: BookclubSpace.s1) {
                    Image(systemName: isUnknown ? "checkmark.circle.fill" : "circle")
                        .foregroundStyle(isUnknown ? BookclubColor.primary : BookclubColor.onSurfaceVariant)
                    Text(unknownLabel)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .multilineTextAlignment(.leading)
                    Spacer(minLength: 0)
                }
                .frame(minHeight: BookclubPartialDatePickerMetric.minimumTarget)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityAddTraits(isUnknown ? .isSelected : [])
            .accessibilityIdentifier(unknownIdentifier)
        }
        .sheet(isPresented: $isShowingInfo) {
            BookclubPartialDateInfoSheet(copy: copy, identifier: identifier)
        }
        .accessibilityElement(children: .contain)
        .accessibilityLabel(title)
    }

    @ViewBuilder
    private var control: some View {
        switch precision {
        case .day:
            DatePicker(
                title,
                selection: Binding(get: { dayDate }, set: { setDay($0) }),
                in: earliestDate...Date(),
                displayedComponents: .date
            )
            .environment(\.calendar, PartialDate.calendar)
            .accessibilityIdentifier(identifier)
        case .month:
            Text(title).bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurface)
            HStack(spacing: BookclubPartialDatePickerMetric.gap) {
                Picker(copy.partialDateMonthLabel, selection: Binding(get: { month }, set: { month = $0; clamp(); markKnown() })) {
                    ForEach(months, id: \.self) { value in
                        Text(monthName(value)).tag(value)
                    }
                }
                .accessibilityIdentifier("\(identifier).month")
                yearWheel
            }
            .pickerStyle(.wheel)
        case .year:
            Text(title).bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurface)
            yearWheel.pickerStyle(.wheel)
        }
    }

    private var yearWheel: some View {
        Picker(copy.partialDateYearLabel, selection: Binding(get: { year }, set: { year = $0; clamp(); markKnown() })) {
            ForEach(Array((BookclubPartialDatePickerMetric.earliestYear...today.year).reversed()), id: \.self) { value in
                Text(String(value)).tag(value)
            }
        }
        .accessibilityIdentifier("\(identifier).year")
    }

    private var months: [Int] {
        Array(1...(year == today.year ? today.month : 12))
    }

    private func monthName(_ value: Int) -> String {
        let formatter = DateFormatter()
        formatter.locale = copy.language.locale
        return formatter.standaloneMonthSymbols[value - 1].localizedCapitalized
    }

    private var earliestDate: Date {
        PartialDate(year: BookclubPartialDatePickerMetric.earliestYear, precision: .day).date() ?? .distantPast
    }

    private var dayDate: Date {
        PartialDate(year: year, month: month, day: day, precision: .day).date() ?? Date()
    }

    private func setDay(_ date: Date) {
        let parts = PartialDate(date: date, precision: .day)
        year = parts.year
        month = parts.month
        day = parts.day
        markKnown()
    }

    /// Keeps the wheels inside the range when a coarser precision or an earlier year leaves
    /// the held month or day after today.
    private func clamp() {
        if let anchor = PartialDate(year: year, month: month, precision: .month).date(),
           let days = PartialDate.calendar.range(of: .day, in: .month, for: anchor) {
            day = min(day, days.count)
        }
        guard year == today.year else { return }
        if month > today.month {
            month = today.month
            day = 1
        } else if month == today.month, day > today.day {
            day = today.day
        }
    }

    /// Touching the picker is choosing a date, which leaves the unknown path.
    private func markKnown() {
        isUnknown = false
        emit()
    }

    private func emit() {
        value = isUnknown ? nil : PartialDate(year: year, month: month, day: day, precision: precision)
    }
}

/// Explains what is stored for each choice. Copy comes from `BookclubCopy` so both
/// languages and the Android sheet stay in step.
struct BookclubPartialDateInfoSheet: View {
    let copy: BookclubCopy
    let identifier: String
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    /// One `Text`, so VoiceOver reads the sentence naturally; the unknown, day, month and year phrases
    /// use the strong body weight from the type tokens.
    private func emphasised(_ line: String) -> Text {
        let phrases = copy.partialDateInfoBoldWords.split(separator: ",").map(String.init)
        let strong = Font(BookclubTextStyle.bodyMdStrong.resolved(for: dynamicTypeSize))
        var result = Text("")
        var plain = line.startIndex
        var cursor = line.startIndex
        while cursor < line.endIndex {
            let rest = line[cursor...]
            if let phrase = phrases.filter({ rest.hasPrefix($0) }).max(by: { $0.count < $1.count }) {
                result = result + Text(String(line[plain..<cursor])) + Text(phrase).font(strong)
                cursor = line.index(cursor, offsetBy: phrase.count)
                plain = cursor
            } else {
                cursor = line.index(after: cursor)
            }
        }
        return result + Text(String(line[plain...]))
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.partialDateInfoTitle)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)
                ForEach(
                    [copy.partialDateInfoUnknown, copy.partialDateInfoDay, copy.partialDateInfoMonth, copy.partialDateInfoYear],
                    id: \.self
                ) { line in
                    emphasised(line)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .fixedSize(horizontal: false, vertical: true)
                }
                Button(copy.doneAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true))
                    .accessibilityIdentifier("\(identifier).info.done")
            }
            .padding(BookclubSpace.containerMargin)
        }
        .scrollBounceBehavior(.basedOnSize)
        .bookclubSheet([.medium, .large])
        .accessibilityIdentifier("\(identifier).info.sheet")
    }
}
