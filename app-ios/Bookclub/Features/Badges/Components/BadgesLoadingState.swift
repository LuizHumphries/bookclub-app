import SwiftUI

struct BadgesLoadingState: View {
    let label: String
    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            BookclubSkeletonLine(.headlineSm)
            BookclubSkeletonLine(.bodyMd, width: 180)
            HStack(spacing: BookclubSpace.s1) {
                ForEach(0..<5, id: \.self) { _ in
                    Circle().fill(BookclubColor.surfaceContainerHigh).frame(maxWidth: .infinity).aspectRatio(1, contentMode: .fit)
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}
