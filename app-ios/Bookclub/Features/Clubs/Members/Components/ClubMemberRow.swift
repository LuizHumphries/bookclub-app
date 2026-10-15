import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubMemberRow: View {
    let membership: APIClubMembership
    let copy: BookclubCopy
    let isManageable: Bool
    let canReport: Bool
    let onSelect: () -> Void

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var name: String {
        guard let user = membership.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }
    private var memberImage: String? {
        guard let user = membership.user, !user.isRestricted else { return nil }
        return user.image
    }
    private var stateLabel: String? {
        membership.state == "active" ? nil : copy.clubMemberBlocked
    }
    private var hasActions: Bool {
        guard isManageable else { return false }
        let actions = Set(membership.typedAvailableActions)
        return !actions.isDisjoint(with: [.promote, .demote, .block, .unblock, .remove])
    }

    private var isSelectable: Bool { hasActions || canReport }

    private var usesAccessibleIdentityLayout: Bool {
        dynamicTypeSize.isBookclubAccessibilitySize
    }

    var body: some View {
        Group {
            if isSelectable {
                Button(action: onSelect) {
                    rowContent
                }
                .buttonStyle(.plain)
            } else {
                rowContent
            }
        }
    }

    private var rowContent: some View {
        HStack(alignment: .center, spacing: BookclubSpace.gutter) {
            ClubAvatarSlot(
                rank: nil,
                image: nil,
                remoteImage: memberImage?.bookclubImage,
                remoteURL: memberImage?.bookclubImageURL,
                name: name,
                rankLabel: nil,
                highlightsLeader: false
            )
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(name)
                    .bookclubText(.bodyMd)
                    .fontWeight(.medium)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                if let stateLabel {
                    Text(stateLabel)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                if usesAccessibleIdentityLayout {
                    BookclubStatusBadge(label: copy.clubMemberRole(membership.role), tone: .primary)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            if !usesAccessibleIdentityLayout {
                BookclubStatusBadge(label: copy.clubMemberRole(membership.role), tone: .primary)
            }

            if isSelectable {
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.xs)
                    .foregroundStyle(BookclubColor.outline)
            }
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(minHeight: BookclubSpace.s6 + BookclubSpace.stackSm)
        .contentShape(Rectangle())
        .accessibilityHint(isSelectable ? copy.clubMemberActions : "")
    }
}
