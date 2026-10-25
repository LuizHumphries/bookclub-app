import SwiftUI

/// The year a Want-to-read book is planned for. `onChange` is nil while the screen is
/// busy, which leaves the control disabled.
struct PersonalBookPlannedYearSection: View {
    let title: String
    let plannedYear: Int?
    let copy: BookclubCopy
    var currentYear = Calendar.current.component(.year, from: .now)
    let onChange: ((Int?) -> Void)?

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: title)

            Menu {
                ForEach(currentYear...(currentYear + 10), id: \.self) { year in
                    Button {
                        onChange?(year)
                    } label: {
                        if plannedYear == year {
                            Label(copy.plannedYearOption(year), systemImage: "checkmark")
                        } else {
                            Text(copy.plannedYearOption(year))
                        }
                    }
                    .accessibilityAddTraits(plannedYear == year ? .isSelected : [])
                }

                if plannedYear != nil {
                    Section {
                        Button(role: .destructive) {
                            onChange?(nil)
                        } label: {
                            Label(copy.plannedYearClearAction, systemImage: "xmark")
                        }
                    }
                }
            } label: {
                HStack(spacing: BookclubSpace.s1) {
                    Image(systemName: "calendar")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    Text(plannedYear.map { copy.plannedYearOption($0) } ?? copy.plannedYearAction)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(maxWidth: .infinity, alignment: .leading)

                    Image(systemName: "chevron.down")
                        .bookclubIcon(BookclubIcon.xs)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .padding(.horizontal, BookclubSpace.s2)
                .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget, alignment: .leading)
                .background(BookclubColor.surfaceContainerLow)
                .overlay {
                    RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                        .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
                }
                .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            }
            .disabled(onChange == nil)
            .accessibilityLabel(title)
            .accessibilityValue(plannedYear.map { copy.plannedYearOption($0) } ?? copy.plannedYearAction)
            .accessibilityIdentifier("book.planned-year")
        }
    }
}
