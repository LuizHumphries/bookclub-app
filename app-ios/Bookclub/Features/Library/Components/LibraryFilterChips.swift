import SwiftUI

/// The horizontally scrolling status chips above the shelf.
struct LibraryFilterChips: View {
    let selected: LibraryFilter
    let label: (LibraryFilter) -> String
    let accent: (LibraryFilter) -> BookclubAccent
    let onSelect: (LibraryFilter) -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: BookclubSpace.s1) {
                ForEach(LibraryFilter.allCases) { option in
                    BookclubChip(
                        label: label(option),
                        isSelected: selected == option,
                        action: { onSelect(option) },
                        unselectedAccent: accent(option)
                    )
                }
            }
            .padding(.trailing, BookclubSpace.s2)
        }
        .scrollClipDisabled()
    }
}
