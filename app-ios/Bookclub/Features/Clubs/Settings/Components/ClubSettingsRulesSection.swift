import SwiftUI

/// The "Rules" header with its info button, then the rule fields.
struct ClubSettingsRulesSection: View {
    let copy: BookclubCopy
    @Binding var readingMode: ClubReadingMode
    @Binding var sharedReadingDurationDays: Int
    @Binding var lateJoinPolicy: ClubLateJoinPolicy
    @Binding var allowsReadingImport: Bool
    let onShowInfo: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.sectionContent) {
            HStack(spacing: BookclubSpace.stackSm) {
                Text(copy.clubRulesTitle)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)

                Spacer(minLength: 0)

                Button {
                    onShowInfo()
                } label: {
                    Image(systemName: "info.circle")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(copy.clubRulesInfoTitle)
            }

            ClubRulesFields(
                copy: copy,
                readingMode: $readingMode,
                sharedReadingDurationDays: $sharedReadingDurationDays,
                lateJoinPolicy: $lateJoinPolicy,
                allowsReadingImport: $allowsReadingImport
            )
        }
    }
}
