import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubsLoadingState: View {
    let label: String

    var body: some View {
        VStack(spacing: BookclubSpace.gutter) {
            ForEach(0..<3, id: \.self) { _ in
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        BookclubSkeletonCover()
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            BookclubSkeletonLine(.headlineSm)
                            BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                            BookclubSkeletonLine(.bodyMd)
                                .padding(.top, BookclubSpace.s1)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}
