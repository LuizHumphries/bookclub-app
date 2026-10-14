import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// The rank belongs to the avatar's visual field, never a separate column that
/// shifts the leaderboard circle away from the Members roster. Every rank stays visible
/// close to the avatar, then recedes behind it as an atmospheric mark.
struct ClubAvatarSlot: View {
    let rank: Int?
    let image: UIImage?
    let remoteImage: UIImage?
    let remoteURL: URL?
    let name: String
    let rankLabel: String?
    let highlightsLeader: Bool

    var body: some View {
        ZStack(alignment: .leading) {
            if let rank {
                // The numeral is an atmospheric corner mark. Draw it first so the avatar
                // masks it, like the leaderboard artwork masks into the card behind it.
                Text(rank.formatted())
                    .bookclubText(.headlineMd)
                    .foregroundStyle(
                        highlightsLeader && rank == 1
                            ? BookclubColor.leaderboardFirstRank
                            : BookclubColor.leaderboardRank
                    )
                    .lineLimit(1)
                    .fixedSize(horizontal: true, vertical: false)
                    .frame(width: BookclubSpace.stackMd, alignment: .leading)
                    .scaleEffect(BookclubTypeScale.leaderboardRank, anchor: .leading)
                    .offset(x: -BookclubSpace.stackSm)
                    .accessibilityLabel(rankLabel ?? "")
            }

            BookclubAvatar(
                image: image,
                remoteImage: remoteImage,
                remoteURL: remoteURL,
                name: name,
                size: BookclubSpace.tapTarget
            )
        }
        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
    }
}
