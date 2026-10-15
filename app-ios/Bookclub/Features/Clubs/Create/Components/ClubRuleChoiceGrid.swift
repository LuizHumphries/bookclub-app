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

    var body: some View {
        VStack(spacing: BookclubSpace.s1) {
            ForEach(options) { option in
                ClubRuleChoice(
                    option: option,
                    isSelected: selectedID == option.id,
                    copy: copy,
                    onSelect: { onSelect(option.id) }
                )
            }
        }
    }
}
