import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// A club's identity, typeset. Original Club artwork is hydrated through the
/// authenticated Club image endpoint before this header renders it.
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
        club.isRestricted ? copy.clubRestrictedFallback : club.name
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            ClubMark(name: displayName, image: markImage, url: markImageURL, size: .lg)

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

    private var markImage: UIImage? {
        guard !club.isRestricted else { return nil }
        return ClubImageCache.shared.image(for: club.id, version: club.updatedAt)
            ?? club.image?.bookclubImage
    }

    private var markImageURL: URL? { club.isRestricted ? nil : club.image?.bookclubImageURL }
}
