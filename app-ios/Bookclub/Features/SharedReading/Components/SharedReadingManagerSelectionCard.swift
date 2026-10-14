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

                VStack(spacing: BookclubSpace.s1) {
                    SharedReadingManagerAction(
                        title: copy.sharedReadingChooseManual, detail: copy.sharedReadingManualHint,
                        icon: "book.closed", accent: .cobalt,
                        enabled: eligibleBookCount > 0 && !isSubmitting, onTap: onChooseManual
                    )
                    SharedReadingManagerAction(
                        title: copy.sharedReadingChooseRandom, detail: copy.sharedReadingRandomHint,
                        icon: "shuffle", accent: .amber,
                        enabled: eligibleBookCount > 0 && !isSubmitting, onTap: onChooseRandom
                    )
                    SharedReadingManagerAction(
                        title: copy.sharedReadingStartPoll, detail: copy.sharedReadingPollHint,
                        icon: "person.2", accent: .moss,
                        enabled: eligibleBookCount >= 2 && !isSubmitting, onTap: onStartPoll
                    )
                }
            }
            .padding(BookclubSpace.cardPaddingLg)
        }
    }
}
