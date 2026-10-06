import SwiftUI

/// One control for every date a reader may know only roughly: a not-set state, a precision
/// selector, and the native control that fits the precision. It emits calendar components,
/// never an instant.
struct BookclubPartialDatePicker: View {
    let title: String
    let notSetLabel: String
    let copy: BookclubCopy
    let identifier: String
    let notSetIdentifier: String
    @Binding var value: PartialDate?

    @State private var isSet: Bool
    @State private var precision: DatePrecision
    @State private var year: Int
    @State private var month: Int
    @State private var day: Int

    init(
        title: String,
        notSetLabel: String,
        copy: BookclubCopy,
        identifier: String,
        notSetIdentifier: String? = nil,
        value: Binding<PartialDate?>,
        now: Date = Date()
    ) {
        self.title = title
        self.notSetLabel = notSetLabel
        self.copy = copy
        self.identifier = identifier
        self.notSetIdentifier = notSetIdentifier ?? "\(identifier).not-set"
        _value = value
        let seed = value.wrappedValue ?? PartialDate.today(now: now)
        _isSet = State(initialValue: value.wrappedValue != nil)
        _precision = State(initialValue: value.wrappedValue?.precision ?? .day)
        _year = State(initialValue: seed.year)
        _month = State(initialValue: seed.month)
        _day = State(initialValue: seed.day)
    }

    private var today: PartialDate { PartialDate.today() }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubPartialDatePickerMetric.gap) {
            Toggle(notSetLabel, isOn: Binding(get: { !isSet }, set: { isSet = !$0; emit() }))
                .accessibilityIdentifier(notSetIdentifier)
                .frame(minHeight: BookclubPartialDatePickerMetric.minimumTarget)

            if isSet {
                Picker(copy.partialDatePrecisionLabel, selection: Binding(
                    get: { precision },
                    set: { precision = $0; clamp(); emit() }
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
            HStack(spacing: BookclubPartialDatePickerMetric.gap) {
                Picker(copy.partialDateMonthLabel, selection: Binding(get: { month }, set: { month = $0; clamp(); emit() })) {
                    ForEach(months, id: \.self) { value in
                        Text(monthName(value)).tag(value)
                    }
                }
                .accessibilityIdentifier("\(identifier).month")
                yearWheel
            }
            .pickerStyle(.wheel)
        case .year:
            yearWheel.pickerStyle(.wheel)
        }
    }

    private var yearWheel: some View {
        Picker(copy.partialDateYearLabel, selection: Binding(get: { year }, set: { year = $0; clamp(); emit() })) {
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
        emit()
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

    private func emit() {
        value = isSet ? PartialDate(year: year, month: month, day: day, precision: precision) : nil
    }
}
