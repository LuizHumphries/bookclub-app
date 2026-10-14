import SwiftUI

/// The "Rules" header (title, info button, subtitle), then the rule fields.
struct ClubCreateRulesSection: View {
    let copy: BookclubCopy
    @Binding var readingMode: ClubReadingMode
    @Binding var sharedReadingDurationDays: Int
    @Binding var lateJoinPolicy: ClubLateJoinPolicy
    @Binding var allowsReadingImport: Bool
    let onShowInfo: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.sectionContent) {
            VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                    Text(copy.clubRulesTitle)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(maxWidth: .infinity, alignment: .leading)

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

                Text(copy.clubRulesSubtitle)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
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
