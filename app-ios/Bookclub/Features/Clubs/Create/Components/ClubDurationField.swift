import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubDurationField: View {
    @Binding var days: Int
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.sharedReadingDurationLabel)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Stepper(value: $days, in: 1...365) {
                Text(copy.sharedReadingDays(days))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .monospacedDigit()
            }
        }
    }
}
