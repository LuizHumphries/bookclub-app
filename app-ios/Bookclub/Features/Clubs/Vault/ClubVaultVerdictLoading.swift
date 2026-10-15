import SwiftUI

struct ClubVaultVerdictLoading: View {
    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .bottom, spacing: BookclubSpace.stackSm) {
                    BookclubSkeletonLine(.displayLg, width: BookclubSpace.s6)
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                        BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 2)
                    }
                    Spacer(minLength: 0)
                }
                BookclubSkeletonLine(.headlineSm)
            }
        }
    }
}
