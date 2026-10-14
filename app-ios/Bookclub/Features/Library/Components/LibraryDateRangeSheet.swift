import SwiftUI

/// The custom date range. It is two dates and one action, so it is sized to two dates
/// and one action: a measured detent instead of the half-screen `Form` this used to be,
/// the opaque sheet ground every other Bookclub sheet stands on, and the page rhythm
/// rather than the inset grey grouping iOS gives a `Form`.
struct LibraryDateRangeSheet: View {
    let copy: BookclubCopy
    @Binding var start: Date
    @Binding var end: Date
    let onApply: (Date, Date) -> Void
    let onCancel: () -> Void

    @State private var contentHeight: CGFloat = BookclubSheetMetric.formMinimumHeight

    private var isValid: Bool { start <= end }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            Text(copy.libraryDateCustom)
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)

            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                dateRow(copy.libraryDateStart, selection: $start)
                dateRow(copy.libraryDateEnd, selection: $end)

                if !isValid {
                    Text(copy.libraryDateInvalid)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.error)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }

            BookclubActionGroup {
                Button(copy.libraryDateApply) {
                    guard isValid else { return }
                    onApply(start, end)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .disabled(!isValid)

                Button(copy.libraryCancel, action: onCancel)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
        }
        .padding(.horizontal, BookclubSpace.pageHorizontalInset)
        .padding(.top, BookclubSpace.stackLg)
        .padding(.bottom, BookclubSpace.stackMd)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background {
            GeometryReader { proxy in
                Color.clear.preference(
                    key: LibraryDateSheetHeightKey.self,
                    value: proxy.size.height
                )
            }
        }
        .onPreferenceChange(LibraryDateSheetHeightKey.self) { height in
            guard height > 0 else { return }
            contentHeight = height
        }
        .bookclubContentSizedSheet(
            contentHeight: contentHeight,
            minimumHeight: BookclubSheetMetric.formMinimumHeight
        )
    }

    private func dateRow(_ label: String, selection: Binding<Date>) -> some View {
        HStack(alignment: .center, spacing: BookclubSpace.s1) {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Spacer(minLength: 0)

            DatePicker(label, selection: selection, displayedComponents: .date)
                .datePickerStyle(.compact)
                .labelsHidden()
                .tint(BookclubColor.primary)
        }
        .padding(.horizontal, BookclubSpace.stackSm)
        .frame(minHeight: BookclubSpace.tapTarget)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay {
            RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }
}

struct LibraryDateSheetHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}
