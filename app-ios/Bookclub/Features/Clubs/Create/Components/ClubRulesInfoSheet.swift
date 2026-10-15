import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubRuleInfoDetail: Identifiable {
    let id: String
    let label: String
    let explanation: String
}

struct ClubRulesInfoSheet: View {
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                BookclubCard(
                    padding: BookclubSpace.cardPaddingLg
                ) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        Text(copy.clubRulesInfoTitle)
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)

                        Text(copy.clubRulesInfoIntro)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                ClubRulesInfoBlock(
                    icon: "book.closed",
                    title: copy.sharedReadingModeLabel,
                    description: copy.clubRuleModeInfoBody,
                    details: [
                        ClubRuleInfoDetail(
                            id: "free-choice",
                            label: copy.clubRuleModeFreeInfoLabel,
                            explanation: copy.clubRuleModeFreeInfoExplanation
                        ),
                        ClubRuleInfoDetail(
                            id: "shared-reading",
                            label: copy.clubRuleModeSharedInfoLabel,
                            explanation: copy.clubRuleModeSharedInfoExplanation
                        )
                    ]
                )

                ClubRulesInfoBlock(
                    icon: "calendar",
                    title: copy.sharedReadingDurationLabel,
                    description: copy.clubRuleDurationInfoBody,
                    details: [ClubRuleInfoDetail(id: "duration", label: copy.sharedReadingDurationLabel, explanation: copy.clubRuleDurationInfoDetail)]
                )

                ClubRulesInfoBlock(
                    icon: "person.2",
                    title: copy.sharedReadingLateJoinLabel,
                    description: copy.clubRuleLateJoinInfoBody,
                    details: [
                        ClubRuleInfoDetail(id: "join-current", label: copy.clubRuleLateJoinCurrentInfoLabel, explanation: copy.clubRuleLateJoinCurrentInfoExplanation),
                        ClubRuleInfoDetail(id: "wait-next", label: copy.clubRuleLateJoinNextInfoLabel, explanation: copy.clubRuleLateJoinNextInfoExplanation)
                    ]
                )

                ClubRulesInfoBlock(
                    icon: "arrow.down.to.line",
                    title: copy.clubRuleImportInfoTitle,
                    description: copy.clubRuleImportInfoBody,
                    details: [
                        ClubRuleInfoDetail(id: "imports-allowed", label: copy.clubRuleImportAllowedInfoLabel, explanation: copy.clubRuleImportAllowedInfoExplanation),
                        ClubRuleInfoDetail(id: "imports-not-allowed", label: copy.clubRuleImportNotAllowedInfoLabel, explanation: copy.clubRuleImportNotAllowedInfoExplanation)
                    ]
                )
            }
            .navigationTitle(copy.clubRulesInfoTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { dismiss() } label: {
                        Image(systemName: "xmark")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            .contentShape(Rectangle())
                    }
                    .accessibilityLabel(copy.closeAction)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }
}
