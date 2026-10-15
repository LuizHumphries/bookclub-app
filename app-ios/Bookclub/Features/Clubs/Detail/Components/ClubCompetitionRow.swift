import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubCompetitionRow: View {
    let rank: Int
    let pages: Int
    let membership: APIClubMembership?
    let highlightsLeader: Bool
    let copy: BookclubCopy

    private var memberName: String {
        guard let user = membership?.user else { return copy.clubMemberFallback }
        return user.isRestricted ? copy.clubMemberRestrictedFallback : (user.name ?? copy.clubMemberFallback)
    }

    private var memberImage: String? {
        guard let user = membership?.user, !user.isRestricted else { return nil }
        return user.image
    }

    var body: some View {
        HStack(spacing: BookclubSpace.gutter) {
            ClubAvatarSlot(
                rank: rank,
                image: nil,
                remoteImage: memberImage?.bookclubImage,
                remoteURL: memberImage?.bookclubImageURL,
                name: memberName,
                rankLabel: copy.clubLeaderboardRank(rank),
                highlightsLeader: highlightsLeader
            )

            Text(memberName)
                .bookclubText(.bodyMd)
                .foregroundStyle(highlightsLeader && rank == 1 ? BookclubGrade.goldDeep : BookclubColor.onSurface)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text(copy.clubPages(pages))
                .bookclubText(.labelBold)
                .foregroundStyle(highlightsLeader && rank == 1 ? BookclubGrade.goldDeep : BookclubColor.onSurface)
                .monospacedDigit()
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(alignment: .trailing) {
            if highlightsLeader && rank == 1 {
                // The illustration belongs to the leaderboard's first-place row, not to
                // the most-active book card. It is attached after the row padding so the
                // art can run to the card edge without sitting inside the content inset.
                // GeometryReader gives the image exactly this row's height, so it cannot
                // bleed through the divider into the next standing.
                GeometryReader { proxy in
                    BookclubClubBookArtwork()
                        .frame(width: BookclubSpace.clubArtworkWidth, height: proxy.size.height)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                }
            }
        }
        .clipped()
    }
}
