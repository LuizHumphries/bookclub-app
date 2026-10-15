import SwiftUI

/// One rule: its label above the choice grid.
struct ClubRulePicker: View {
    let title: String
    let options: [ClubRuleChoiceOption]
    let selectedID: String?
    let copy: BookclubCopy
    let onSelect: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            ClubRuleChoiceGrid(
                options: options,
                selectedID: selectedID,
                copy: copy,
                onSelect: onSelect
            )
        }
    }
}
