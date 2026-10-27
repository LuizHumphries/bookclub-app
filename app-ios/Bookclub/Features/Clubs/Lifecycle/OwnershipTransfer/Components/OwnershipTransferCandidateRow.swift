import Foundation
import Observation
import SwiftUI

struct OwnershipTransferCandidateRow: View {
    let candidate: OwnershipTransferCandidate
    let copy: BookclubCopy
    let isSelected: Bool
    let eligibility: Bool?
    let isPreviewing: Bool
    let isEnabled: Bool
    let select: () -> Void

    private var name: String {
        guard let user = candidate.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    private var preset: String? {
        guard let user = candidate.user, !user.isRestricted else { return nil }
        return user.avatarPreset
    }

    var body: some View {
        Button(action: select) {
            HStack(alignment: .center, spacing: BookclubSpace.gutter) {
                BookclubAvatar(
                    name: name,
                    id: candidate.user?.avatarID ?? "",
                    preset: preset,
                    size: BookclubSpace.tapTarget
                )

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(name)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(2)

                    HStack(spacing: BookclubSpace.s1) {
                        Text(copy.clubTransferRole(candidate.role))
                        Text(copy.clubTransferState(candidate.state))
                    }
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                Spacer(minLength: 0)

                if isPreviewing {
                    ProgressView()
                        .tint(BookclubColor.primary)
                        .accessibilityLabel(copy.clubTransferPreviewing)
                } else {
                    Image(systemName: isSelected ? "checkmark.circle.fill" : "circle")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(
                            isSelected ? BookclubColor.primary : BookclubColor.onSurfaceVariant
                        )
                        .accessibilityHidden(true)
                }
            }
            .padding(.horizontal, BookclubSpace.cardPadding)
            .padding(.vertical, BookclubSpace.stackSm)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(!isEnabled)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(
            copy.clubTransferAccessibility(
                name: name,
                role: candidate.role,
                state: candidate.state,
                eligible: eligibility
            )
        )
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : .isButton)
    }
}
