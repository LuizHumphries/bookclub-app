import Foundation
import Observation
import SwiftUI

struct ClubInvitationsLoadingState: View {
    let label: String

    var body: some View {
        BookclubCard(padding: 0) {
            ForEach(0..<3, id: \.self) { index in
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Capsule().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.badgeHeight)
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        BookclubSkeletonLine(.bodyMd)
                        BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                    }
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 2)
                        .frame(minHeight: BookclubSpace.tapTarget)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(BookclubSpace.cardPadding)
                if index < 2 { BookclubRowDivider() }
            }
        }
        .bookclubSkeleton(label: label)
    }
}

// MARK: - Confirmation sheet
