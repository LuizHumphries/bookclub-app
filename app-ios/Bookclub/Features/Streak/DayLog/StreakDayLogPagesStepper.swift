import SwiftUI

/// Pages-read mode: the same big value, slider and jump buttons as the book progress sheet,
/// with the pages read as the input.
struct StreakDayLogPagesStepper: View {
    let copy: BookclubCopy
    let book: LibraryBook
    @Binding var input: String
    let errorText: String?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        // An unknown total is unbounded: the jumps keep going and the slider grows with the value.
        let isBounded = book.pageCount > 0
        let maximum = isBounded ? max(book.pageCount - book.currentPage, 1) : Int(Int32.max)
        let pages = min(Int(input) ?? 0, maximum)
        let sliderMaximum = isBounded ? maximum : max(200, pages)
        let binding = Binding<Double>(
            get: { Double(pages) },
            set: { input = $0 >= 1 ? String(Int($0)) : "" }
        )
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(alignment: .lastTextBaseline, spacing: BookclubSpace.s1) {
                Text(pages.formatted())
                    .bookclubText(.displayLg)
                    .monospacedDigit()
                    .contentTransition(.numericText(value: Double(pages)))
                    .foregroundStyle(BookclubColor.onSurface)
                Text(copy.streakDayLogModePagesRead)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            .animation(reduceMotion ? nil : BookclubMotion.spring, value: pages)
            .accessibilityElement(children: .combine)
            .accessibilityIdentifier("home.streak.daylog.pages.value")
            Slider(value: binding, in: 0...Double(sliderMaximum), step: 1)
                .tint(BookclubColor.tertiary)
                .sensoryFeedback(.selection, trigger: pages)
                .accessibilityLabel(copy.streakDayLogModePagesRead)
                .accessibilityIdentifier("home.streak.daylog.pages.slider")
            HStack(spacing: BookclubSpace.pageJumpGap) {
                ForEach(bookPageJumpOffsets, id: \.self) { jump in
                    Button(jump > 0 ? "+\(jump)" : "\(jump)") {
                        let next = clampedBookPage(from: pages, by: jump, maximum: maximum)
                        input = next >= 1 ? String(next) : ""
                    }
                    .buttonStyle(
                        BookclubButtonStyle(
                            variant: .ghost,
                            size: .sm,
                            fullWidth: true,
                            accent: jump > 0 ? BookclubColor.tertiary : BookclubColor.error
                        )
                    )
                    .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
                }
            }
            if let message = errorText {
                BookclubNotice(text: message, tone: .error)
            }
        }
    }
}
