import SwiftUI

/// Yours / Club segmented capsule.
struct ReactionsScopeSelector: View {
    let scope: ReactionsScope
    let yoursLabel: String
    let clubLabel: String
    let onSelect: (ReactionsScope) -> Void

    var body: some View {
        HStack(spacing: BookclubSpace.zero) {
            ReactionScopeTab(label: yoursLabel, isSelected: scope == .yours) { onSelect(.yours) }
            ReactionScopeTab(label: clubLabel, isSelected: scope == .club) { onSelect(.club) }
        }
        .padding(BookclubSpace.micro)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay { Capsule().stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline) }
        .clipShape(Capsule())
        .fixedSize(horizontal: true, vertical: false)
        .frame(maxWidth: .infinity, alignment: .center)
        .accessibilityElement(children: .contain)
    }
}
