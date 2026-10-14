import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubRuleChoiceOption: Identifiable, Hashable {
    let id: String
    let label: String
}

/// Shared rule controls for Create and Settings. Choices stack one per row at full width, so a
/// label reads on a single line at any type size instead of wrapping inside a half-width cell,
/// and the two options of a rule are compared down a column the way a list is read. The mark
/// sits at the trailing edge on the row's centre line — where a list confirms the chosen row —
/// rather than beside the first line of a label that may wrap. The selected choice reads in
/// cobalt: `primary-fixed` behind `on-primary-fixed-variant`, the same pair the view-mode
/// toggle uses, because cobalt carries every active state.
struct ClubRuleChoiceGrid: View {
    let options: [ClubRuleChoiceOption]
    let selectedID: String?
    let copy: BookclubCopy
    let onSelect: (String) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        VStack(spacing: BookclubSpace.s1) {
            ForEach(options) { option in
                optionCell(option)
            }
        }
    }

    private func optionCell(_ option: ClubRuleChoiceOption) -> some View {
        let isSelected = selectedID == option.id

        return Button {
            guard !isSelected else { return }
            withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                onSelect(option.id)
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
