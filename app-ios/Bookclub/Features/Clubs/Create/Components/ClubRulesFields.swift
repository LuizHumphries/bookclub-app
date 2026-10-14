import SwiftUI

/// The three rules a club sets: reading mode, (for shared reading) duration and late-join
/// policy, and whether members may import a reading. Shared by Create and Settings.
/// Android counterpart: `ClubRulesFields`.
struct ClubRulesFields: View {
    let copy: BookclubCopy
    @Binding var readingMode: ClubReadingMode
    @Binding var sharedReadingDurationDays: Int
    @Binding var lateJoinPolicy: ClubLateJoinPolicy
    @Binding var allowsReadingImport: Bool

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
            ClubRulePicker(
                title: copy.sharedReadingModeLabel,
                options: ClubReadingMode.allCases.map {
                    ClubRuleChoiceOption(id: $0.rawValue, label: $0 == .sharedReading ? copy.sharedReadingModeShared : copy.sharedReadingModeFree)
                },
                selectedID: readingMode.rawValue,
                copy: copy,
                onSelect: { id in if let value = ClubReadingMode(rawValue: id) { readingMode = value } }
            )
            if readingMode == .sharedReading {
                VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                    ClubDurationField(days: $sharedReadingDurationDays, copy: copy)
                    ClubRulePicker(
                        title: copy.sharedReadingLateJoinLabel,
                        options: ClubLateJoinPolicy.allCases.map {
                            ClubRuleChoiceOption(id: $0.rawValue, label: $0 == .joinCurrent ? copy.sharedReadingLateJoinCurrent : copy.sharedReadingLateJoinNext)
                        },
                        selectedID: lateJoinPolicy.rawValue,
                        copy: copy,
                        onSelect: { id in if let value = ClubLateJoinPolicy(rawValue: id) { lateJoinPolicy = value } }
                    )
                }
                .transition(.opacity.combined(with: .move(edge: .top)))
            }

            ClubRulePicker(
                title: copy.clubRuleImportLabel,
                options: [
                    ClubRuleChoiceOption(id: "yes", label: copy.clubRuleImportAllowed),
                    ClubRuleChoiceOption(id: "no", label: copy.clubRuleImportNotAllowed)
                ],
                selectedID: allowsReadingImport ? "yes" : "no",
                copy: copy,
                onSelect: { allowsReadingImport = $0 == "yes" }
            )
        }
        .animation(reduceMotion ? nil : BookclubMotion.standard, value: readingMode)
    }
}
