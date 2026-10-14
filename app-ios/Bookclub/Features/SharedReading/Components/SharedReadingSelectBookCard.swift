import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct SharedReadingSelectBookCard: View {
    let copy: BookclubCopy
    let canAddBook: Bool
    let isSubmitting: Bool
    let onAddBook: () -> Void

    var body: some View {
        BookclubSelectionSurface {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.sharedReadingSelectBook)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingNoEligibleBooks)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                if canAddBook {
                    Button(copy.clubAddBookAction, systemImage: "plus", action: onAddBook)
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                        .disabled(isSubmitting)
                }
            }
            .padding(BookclubSpace.cardPaddingLg)
        }
    }
}
