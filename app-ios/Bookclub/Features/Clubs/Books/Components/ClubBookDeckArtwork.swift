import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBookDeckArtwork: View {
    let books: [APIClubBook]

    var body: some View {
        ZStack(alignment: .bottom) {
            ForEach(Array(books.enumerated()), id: \.element.id) { index, book in
                BookclubCover(title: book.book.title, url: book.book.coverURL, size: .lg)
                    .scaleEffect(
                        BookclubBookDeck.scale(index: index, count: books.count),
                        anchor: .bottom
                    )
                    .rotationEffect(
                        BookclubBookDeck.rotation(index: index, count: books.count),
                        anchor: .bottom
                    )
                    .offset(
                        x: BookclubBookDeck.horizontalOffset(index: index, count: books.count)
                    )
                    .zIndex(BookclubBookDeck.zIndex(index: index, count: books.count))
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: BookclubBookDeck.cardHeight, alignment: .bottom)
        .clipped()
        .accessibilityHidden(true)
    }
}
