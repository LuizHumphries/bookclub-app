import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct SharedReadingManagerSelectionCard: View {
    let eligibleBookCount: Int
    let copy: BookclubCopy
    let isSubmitting: Bool
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void

    var body: some View {
        BookclubSelectionSurface {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.sharedReadingManagerPrompt)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingManagerBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                if eligibleBookCount == 0 {
                    Text(copy.sharedReadingNoEligibleBooks)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                SharedReadingManagerActionButtons(
                    copy: copy,
                    canChoose: eligibleBookCount > 0,
                    canStartPoll: eligibleBookCount >= 2,
                    isSubmitting: isSubmitting,
                    onChooseManual: onChooseManual,
                    onChooseRandom: onChooseRandom,
                    onStartPoll: onStartPoll
                )
            }
            .padding(BookclubSpace.cardPaddingLg)
        }
    }
}
