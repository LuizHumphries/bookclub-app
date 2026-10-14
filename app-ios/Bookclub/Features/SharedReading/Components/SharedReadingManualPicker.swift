import SwiftUI
import UIKit

struct SharedReadingManualPicker: View {
    let books: [APIClubBook]
    var selectedBookID: String?
    let copy: BookclubCopy
    let onChoose: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                Text(copy.sharedReadingManualTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)
                Text(copy.sharedReadingManualBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }

            if books.isEmpty {
                BookclubNotice(text: copy.sharedReadingNoEligibleBooks, tone: .info)
            }

            VStack(spacing: BookclubSpace.stackSm) {
                ForEach(books) { book in
                    Button { onChoose(book.id) } label: {
                        SharedReadingBookOption(book: book, isSelected: selectedBookID == book.id)
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityAddTraits(selectedBookID == book.id ? .isSelected : [])
                }
            }
        }
    }
}
