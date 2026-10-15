import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBookDeckCard: View {
    let books: [APIClubBook]
    let totalBookCount: Int
    let copy: BookclubCopy

    var body: some View {
        BookclubCard(padding: 0) {
            ZStack(alignment: .bottom) {
                ClubBookDeckArtwork(books: books)

                Rectangle()
                    .fill(.ultraThinMaterial)
                    .mask {
                        LinearGradient(
                            stops: [
                                .init(color: .clear, location: 0),
                                .init(
                                    color: .black.opacity(BookclubBookDeck.blendMaskMidAlpha),
                                    location: BookclubBookDeck.blendMaskMidStop
                                ),
                                .init(color: .black, location: 1)
                            ],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    }
                    .frame(height: BookclubBookDeck.blendHeight)

                LinearGradient(
                    stops: [
                        .init(color: BookclubColor.surfaceContainerLowest.opacity(0), location: 0),
                        .init(
                            color: BookclubColor.surfaceContainerLowest.opacity(BookclubBookDeck.blendSurfaceSoftAlpha),
                            location: BookclubBookDeck.blendSurfaceSoftStop
                        ),
                        .init(color: BookclubColor.surfaceContainerLowest, location: BookclubBookDeck.blendSurfaceSolidStop),
                        .init(color: BookclubColor.surfaceContainerLowest, location: 1)
                    ],
                    startPoint: .top,
                    endPoint: .bottom
                )
                .frame(height: BookclubBookDeck.blendHeight)

                labels
            }
            .frame(maxWidth: .infinity)
            .frame(height: BookclubBookDeck.cardHeight)
        }
    }

    private var labels: some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Text(copy.clubBookCount(totalBookCount))
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)

            Spacer(minLength: 0)

            Text(copy.clubBookDrawerOpenAction)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.primary)
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.bottom, BookclubSpace.stackMd)
    }
}
