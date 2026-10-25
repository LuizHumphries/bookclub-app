import SwiftUI

/// The "Read in…" submenu for a Want-to-read book: this year and the next ten, plus a
/// way to take the year back off. Books the reader has started offer nothing.
struct LibraryPlannedYearMenu: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    var currentYear = Calendar.current.component(.year, from: .now)
    // Callers pass the account-local year; the default is only the device year.
    let onSelect: (Int?) -> Void

    var body: some View {
        if entry.isWantToRead {
            Menu {
                ForEach(currentYear...(currentYear + 10), id: \.self) { year in
                    Button {
                        onSelect(year)
                    } label: {
                        if entry.userBook.plannedYear == year {
                            Label(copy.plannedYearOption(year), systemImage: "checkmark")
                        } else {
                            Text(copy.plannedYearOption(year))
                        }
                    }
                    .accessibilityAddTraits(entry.userBook.plannedYear == year ? .isSelected : [])
                }

                if entry.userBook.plannedYear != nil {
                    Section {
                        Button(role: .destructive) {
                            onSelect(nil)
                        } label: {
                            Label(copy.plannedYearClearAction, systemImage: "xmark")
                        }
                    }
                }
            } label: {
                Label(copy.plannedYearAction, systemImage: "calendar")
            }
        }
    }
}
