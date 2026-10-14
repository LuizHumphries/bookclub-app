import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubRow: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let joinFeedbackToken: UUID?
    let onJoinFeedbackConsumed: (UUID) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var joinScale: CGFloat = 1

    private var displayName: String {
        club.isRestricted ? copy.clubRestrictedFallback : club.name
    }

    private var stateLabel: String {
        switch club.state {
        case .open: return copy.clubOpen
        case .closed, .unknown: return copy.clubClosed
        }
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                if let reading = club.reading {
                    BookclubCover(title: reading.book.title, url: reading.book.coverURL, size: .sm)
                } else {
                    BookclubCoverPlaceholder(size: .sm)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(displayName)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(
                        club.memberCount > 0
                            ? (club.isOwner
                                ? "\(copy.clubMemberCount(club.memberCount)) · \(copy.clubOwnerBadge)"
                                : copy.clubMemberCount(club.memberCount))
                            : stateLabel
                    )
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                    if let reading = club.reading {
                        Text(reading.book.title)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(1)
                            .padding(.top, BookclubSpace.s1)
                    } else {
                        Text(club.bookCount == 0 ? copy.clubNoBooksYet : copy.clubNoBookYet)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .padding(.top, BookclubSpace.s1)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)

            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scaleEffect(joinScale)
        .task(id: joinFeedbackToken) {
            guard let joinFeedbackToken else { return }
            if reduceMotion {
                joinScale = 1
                onJoinFeedbackConsumed(joinFeedbackToken)
                return
            }

            joinScale = BookclubMotion.clubJoinInitialScale
            withAnimation(BookclubMotion.burst) {
                joinScale = 1
            }
            try? await Task.sleep(for: .seconds(BookclubMotion.durationBurst))
            guard !Task.isCancelled else { return }
            onJoinFeedbackConsumed(joinFeedbackToken)
        }
    }
}

// MARK: - Create
