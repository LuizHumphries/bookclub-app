import SwiftUI
struct AdvancedStatsRangeSheet: View {
    let range: ReadingInsightsRange
    let copy: BookclubCopy
    let onApply: (ReadingInsightsRange) -> Void
    let onCancel: () -> Void
    @State private var from: Date
    @State private var to: Date
    init(range: ReadingInsightsRange, copy: BookclubCopy, onApply: @escaping (ReadingInsightsRange) -> Void, onCancel: @escaping () -> Void) {
        self.range = range; self.copy = copy; self.onApply = onApply; self.onCancel = onCancel
        let formatter = DateFormatter(); formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "yyyy-MM-dd"
        _from = State(initialValue: formatter.date(from: range.from) ?? .now)
        _to = State(initialValue: formatter.date(from: range.to) ?? .now)
    }
    var body: some View {
        NavigationStack {
            Form {
                DatePicker(copy.advancedStatsRangeStart, selection: $from, displayedComponents: .date).accessibilityIdentifier("advanced-stats.range.start")
                DatePicker(copy.advancedStatsRangeEnd, selection: $to, displayedComponents: .date).accessibilityIdentifier("advanced-stats.range.end")
                Button(copy.advancedStatsRangeApply) {
                    let formatter = DateFormatter(); formatter.locale = Locale(identifier: "en_US_POSIX"); formatter.dateFormat = "yyyy-MM-dd"
                    onApply(.init(from: formatter.string(from: from), to: formatter.string(from: to)))
                }.disabled(from > to).accessibilityIdentifier("advanced-stats.range.apply")
                Button(copy.cancelAction, action: onCancel).accessibilityIdentifier("advanced-stats.range.cancel")
            }
            .navigationTitle(copy.advancedStatsRangeTitle).navigationBarTitleDisplayMode(.inline)
        }
    }
}
