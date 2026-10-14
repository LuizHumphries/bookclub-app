import Foundation
import Observation
import SwiftUI

struct ClubOwnershipTransferConfirmationSheet: View {
    let clubName: String
    let candidate: OwnershipTransferCandidate
    let policy: OwnershipTransferPolicy
    let copy: BookclubCopy
    let isWorking: Bool
    let confirm: () -> Void
    let cancel: () -> Void

    private var candidateName: String {
        guard let user = candidate.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            Text(
                copy.clubTransferConfirmationTitle(
                    clubName: clubName,
                    candidateName: candidateName
                )
            )
            .bookclubText(.headlineLg)
            .foregroundStyle(BookclubColor.onSurface)
            .accessibilityAddTraits(.isHeader)

            BookclubCard(padding: BookclubSpace.cardPaddingLg) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    ForEach(
                        copy.clubTransferConfirmationConsequences(
                            clubName: clubName,
                            candidateName: candidateName
                        ),
                        id: \.self
                    ) { consequence in
                        Label {
                            Text(consequence)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurface)
                                .fixedSize(horizontal: false, vertical: true)
                        } icon: {
                            Image(systemName: "checkmark.circle")
                                .bookclubIcon(BookclubIcon.md)
                                .foregroundStyle(BookclubColor.onSurface)
                        }
                    }

                    Text(
                        copy.clubTransferPolicy(
                            current: policy.openOwnedClubs,
                            after: policy.openOwnedClubsAfterTransfer,
                            max: policy.maxOpenOwnedClubs
                        )
                    )
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
            }

            Button(action: confirm) {
                Text(copy.clubTransferConfirm)
            }
            .buttonStyle(
                BookclubButtonStyle(
                    variant: .danger,
                    size: .lg,
                    isLoading: isWorking
                )
            )
            .disabled(isWorking)
            .accessibilityLabel(
                isWorking ? copy.clubTransferCommitProgress : copy.clubTransferConfirm
            )

            Button(copy.clubTransferCancel, action: cancel)
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                .disabled(isWorking)
        }
        .interactiveDismissDisabled(isWorking)
        .bookclubSheet([.medium])
    }
}
