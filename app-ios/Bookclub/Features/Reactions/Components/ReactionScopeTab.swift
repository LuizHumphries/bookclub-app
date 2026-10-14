import SwiftUI

/// One Yours / Club tab of the scope selector.
struct ReactionScopeTab: View {
    let label: String
    let isSelected: Bool
    let onSelect: () -> Void

    var body: some View {
        Button {
            onSelect()
        } label: {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(isSelected ? BookclubColor.onPrimary : BookclubColor.onSurface)
                .padding(.horizontal, BookclubSpace.s2)
                .frame(minHeight: BookclubSpace.tapTarget)
                .background(isSelected ? BookclubColor.primary : BookclubColor.surfaceContainerLowest)
                .clipShape(Capsule())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(label)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}
