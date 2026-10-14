import SwiftUI

struct SharedReadingBlendedCover: View {
    let book: APIClubBook?

    var body: some View {
        GeometryReader { proxy in
            Group {
                if let book {
                    BookclubCover(
                        title: book.book.title,
                        url: book.book.coverURL,
                        size: .lg,
                        fillsWidth: true,
                        showsChrome: false
                    )
                } else {
                    BookclubColor.surfaceContainerHigh
                }
            }
            .frame(width: proxy.size.width * BookclubSelectedBook.coverWidthFraction)
            .fixedSize(horizontal: false, vertical: true)
            .frame(height: proxy.size.height, alignment: .top)
            .clipped()
            .mask(BookclubSelectedBook.leadingFade)
            .mask(BookclubSelectedBook.bottomFade)
            .frame(maxWidth: .infinity, alignment: .trailing)
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }
}
