import SwiftUI

/// One selectable rule choice: label and check mark on a row that fills the cobalt pair when
/// selected.
struct ClubRuleChoice: View {
    let option: ClubRuleChoiceOption
    let isSelected: Bool
    let copy: BookclubCopy
    let onSelect: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Button {
            guard !isSelected else { return }
            withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                onSelect()
            }
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                Text(option.label)
                    .bookclubText(.labelBold)
                    .foregroundStyle(
                        isSelected
                            ? BookclubColor.onPrimaryFixedVariant
                            : BookclubColor.onSurface
                    )
                    .multilineTextAlignment(.leading)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(
                        isSelected
                            ? BookclubColor.onPrimaryFixedVariant
                            : BookclubColor.outline
                    )
            }
            .padding(.horizontal, BookclubSpace.stackSm)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.controlHeight)
            .background(
                isSelected
                    ? BookclubColor.primaryFixed
                    : BookclubColor.surfaceContainerLowest
            )
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(
                        isSelected ? BookclubColor.primary : BookclubColor.outlineVariant,
                        lineWidth: isSelected ? BookclubRadius.avatarRing : BookclubRadius.hairline
                    )
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(option.label)
        .accessibilityValue(isSelected ? copy.selectedOption : copy.unselectedOption)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}
