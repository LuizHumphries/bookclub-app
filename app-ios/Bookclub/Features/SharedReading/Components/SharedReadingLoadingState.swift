import Foundation
import SwiftUI

struct SharedReadingLoadingState: View {
    let label: String
    var canManage = false

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                VStack(spacing: 0) {
                    BookclubSkeletonLine(.headlineLg)
                    BookclubSkeletonLine(.headlineLg)
                }
                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 4)
                if canManage {
                    HStack(spacing: BookclubSpace.stackSm) {
                        ForEach(0..<2, id: \.self) { _ in
                            Capsule().fill(BookclubColor.surfaceContainerHigh)
                                .frame(maxWidth: .infinity)
                                .frame(height: BookclubSpace.controlHeightSm)
                        }
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}
