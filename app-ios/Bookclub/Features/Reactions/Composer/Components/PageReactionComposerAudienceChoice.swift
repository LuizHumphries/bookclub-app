import SwiftUI

/// One selectable audience row (only you / everyone / personalized).
struct PageReactionComposerAudienceChoice: View {
    let title: String
    let detail: String
    let icon: String
    let accent: BookclubAccent
    let identifier: String
    let isSelected: Bool
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title).bookclubText(.bodyMd).fontWeight(.medium)
                    Text(detail).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Spacer()
                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
                    .foregroundStyle(isSelected ? accent.ink : BookclubColor.outline)
            }
            .foregroundStyle(BookclubColor.onSurface)
            .padding(BookclubSpace.s2)
            .background(isSelected ? accent.fill : BookclubColor.surfaceContainerLowest)
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(isSelected ? accent.ink : BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier(identifier)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}
