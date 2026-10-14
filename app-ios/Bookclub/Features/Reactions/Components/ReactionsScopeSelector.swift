import SwiftUI

/// Yours / Club segmented capsule.
struct ReactionsScopeSelector: View {
    let scope: ReactionsScope
    let yoursLabel: String
    let clubLabel: String
    let onSelect: (ReactionsScope) -> Void

    var body: some View {
        HStack(spacing: BookclubSpace.zero) {
            scopeButton(.yours, label: yoursLabel)
            scopeButton(.club, label: clubLabel)
        }
        .padding(BookclubSpace.micro)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay { Capsule().stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline) }
        .clipShape(Capsule())
        .fixedSize(horizontal: true, vertical: false)
        .frame(maxWidth: .infinity, alignment: .center)
        .accessibilityElement(children: .contain)
    }

    private func scopeButton(_ value: ReactionsScope, label: String) -> some View {
        Button {
            onSelect(value)
        } label: {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(scope == value ? BookclubColor.onPrimary : BookclubColor.onSurface)
                .padding(.horizontal, BookclubSpace.s2)
                .frame(minHeight: BookclubSpace.tapTarget)
                .background(scope == value ? BookclubColor.primary : BookclubColor.surfaceContainerLowest)
                .clipShape(Capsule())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(label)
        .accessibilityAddTraits(scope == value ? .isSelected : [])
    }
}
