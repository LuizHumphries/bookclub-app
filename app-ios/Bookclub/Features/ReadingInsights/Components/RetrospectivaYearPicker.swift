import SwiftUI
struct RetrospectivaYearPicker: View {
    let years: [Int]
    let selectedYear: Int?
    let copy: BookclubCopy
    let onSelect: (Int) -> Void
    var body: some View {
        Menu {
            ForEach(years, id: \.self) { year in Button(copy.retrospectivaYear(year)) { onSelect(year) } }
        } label: {
            Label(selectedYear.map(copy.retrospectivaYear) ?? copy.retrospectivaTitle, systemImage: "calendar")
        }.buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md)).accessibilityIdentifier("retrospectiva.year")
    }
}
