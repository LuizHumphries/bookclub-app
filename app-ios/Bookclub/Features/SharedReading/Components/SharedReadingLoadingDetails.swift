import SwiftUI

struct SharedReadingLoadingDetails: View {
    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            VStack(spacing: 0) {
                BookclubSkeletonLine(.headlineLg)
                BookclubSkeletonLine(.headlineLg)
            }
            BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
            BookclubSkeletonLine(.labelSm)
        }
    }
}
