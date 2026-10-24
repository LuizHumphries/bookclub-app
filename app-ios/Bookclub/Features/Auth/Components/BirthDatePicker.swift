import SwiftUI

/// Month and year wheels with no preselected value: the reader must choose both, so a
/// default can never stand in for an age. Shared by the sign-up step and the
/// confirmation sheet; `idPrefix` keeps their test tags apart.
struct BirthDatePicker: View {
    let copy: BookclubCopy
    let language: AppLanguage
    @Binding var month: Int?
    @Binding var year: Int?
    let idPrefix: String

    private var monthNames: [String] {
        let formatter = DateFormatter()
        formatter.locale = language.locale
        let symbols = formatter.standaloneMonthSymbols ?? []
        return symbols.map { $0.prefix(1).uppercased() + $0.dropFirst() }
    }

    private var years: [Int] {
        let current = Calendar(identifier: .gregorian).component(.year, from: Date())
        return Array((current - 100...current).reversed())
    }

    var body: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            wheel(label: copy.ageMonthLabel, selection: $month, id: "\(idPrefix).birth-month") {
                ForEach(Array(monthNames.enumerated()), id: \.offset) { index, name in
                    Text(name).tag(Int?.some(index + 1))
                }
            }
            wheel(label: copy.ageYearLabel, selection: $year, id: "\(idPrefix).birth-year") {
                ForEach(years, id: \.self) { value in
                    Text(String(value)).tag(Int?.some(value))
                }
            }
        }
    }

    private func wheel<Rows: View>(
        label: String,
        selection: Binding<Int?>,
        id: String,
        @ViewBuilder rows: () -> Rows
    ) -> some View {
        Picker(label, selection: selection) {
            Text(copy.ageSelectPlaceholder).tag(Int?.none)
            rows()
        }
        .pickerStyle(.wheel)
        .frame(maxWidth: .infinity)
        .frame(height: 150)
        .clipped()
        .accessibilityLabel(label)
        .accessibilityIdentifier(id)
    }
}
