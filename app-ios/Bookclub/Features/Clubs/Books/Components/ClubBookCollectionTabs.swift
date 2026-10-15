import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

enum ClubBookCollectionTab: Hashable {
    case toRead
    case pastRead
}

let clubBookGridColumns = Array(
    repeating: GridItem(.flexible(), spacing: BookclubLibraryCardMetric.gridGap, alignment: .top),
    count: BookclubLibraryCardMetric.gridColumnCount
)

/// The all-books drawer has the same two collection modes as the add-book flow.
/// The category and the book's state are intentionally different pieces of UI:
/// the former filters the collection, while a past-read card says "Finished".
struct ClubBookCollectionTabs: View {
    let selected: ClubBookCollectionTab
    let copy: BookclubCopy
    let onSelect: (ClubBookCollectionTab) -> Void

    var body: some View {
        HStack(spacing: BookclubRadius.hairline) {
            tab(
                .toRead,
                label: copy.clubAddBookMode,
                selectedFill: BookclubColor.primaryFixed,
                selectedInk: BookclubColor.onPrimaryFixedVariant
            )
            tab(
                .pastRead,
                label: copy.clubPastReadsTitle,
                selectedFill: BookclubColor.tertiary,
                selectedInk: BookclubColor.onTertiary
            )
        }
        .padding(BookclubRadius.hairline)
        .background(BookclubColor.surfaceContainerLow)
        .clipShape(Capsule())
        .accessibilityElement(children: .contain)
    }

    private func tab(
        _ tab: ClubBookCollectionTab,
        label: String,
        selectedFill: Color,
        selectedInk: Color
    ) -> some View {
        Button {
            onSelect(tab)
        } label: {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(selected == tab ? selectedInk : BookclubColor.onSurfaceVariant)
                .lineLimit(2)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
                .frame(maxWidth: .infinity)
                .frame(minHeight: BookclubSpace.tapTarget)
                .background(selected == tab ? selectedFill : Color.clear)
                .clipShape(Capsule())
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
        .accessibilityAddTraits(selected == tab ? [.isSelected] : [])
    }
}
