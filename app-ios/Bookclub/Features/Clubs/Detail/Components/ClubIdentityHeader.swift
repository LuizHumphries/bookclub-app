import Foundation
import Observation
import SwiftUI
import UIKit

/// A club's identity, typeset. The mark is the club's preset avatar, or its initials.
///
/// It is also **not a card**. The old version was a card that cancelled the page margin
/// with negative padding while keeping `radius-card` and `level-1`, so its corners were
/// rounded off the edge of the screen and its shadow fell sideways into nothing. A
/// screen's title block is page content, left-aligned, with no chrome at all.
struct ClubIdentityHeader: View {
    let club: APIClub
    let copy: BookclubCopy
    let memberCount: Int

    private var displayName: String {
        club.visibleName(restrictedFallback: copy.clubRestrictedFallback)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubAvatar(
                name: displayName,
                id: club.avatarID,
                preset: club.isRestricted ? nil : club.avatarPreset,
                size: BookclubAvatar.clubSize
            )

            Text(displayName)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

            // State and member count are one fact about the club, so they are one line
            // of secondary text. Closed is also a textual badge so assistive technology
            // receives the state without relying on colour, lock artwork, or saturation.
            HStack(spacing: BookclubSpace.s1) {
                Image(systemName: club.state == .open ? "lock.open" : "lock")
                    .bookclubIcon(BookclubIcon.xs)

                if club.state == .closed {
                    BookclubStatusBadge(label: copy.clubClosed, tone: .neutral)
                        .accessibilityLabel(copy.clubClosed)
                } else {
                    Text(club.state == .open ? copy.clubOpen : copy.clubStateUnavailable)
                        .bookclubText(.labelSm)
                }

                Text(verbatim: "·")

                Text(copy.clubMemberCount(memberCount))
                    .bookclubText(.labelSm)
            }
            .foregroundStyle(BookclubColor.onSurfaceVariant)

            if club.isRestricted {
                BookclubNotice(text: copy.clubRestrictedNotice, tone: .info)
            } else if let description = club.description, !description.isEmpty {
                Text(description)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.top, BookclubSpace.s1)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
