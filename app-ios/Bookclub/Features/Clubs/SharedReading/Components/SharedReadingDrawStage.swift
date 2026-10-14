import SwiftUI
import UIKit

struct SharedReadingDrawStage: View {
    let books: [APIClubBook]
    let plan: SharedReadingDrawPlan?
    let position: CGFloat
    let revealed: Bool
    var allowsMotion = true

    var body: some View {
        BookclubSelectionSurface {
            GeometryReader { proxy in
                let stride = BookclubCover.Size.lg.width + BookclubSelection.carouselSpacing
                let slots = books.count == 1 ? 1 : (plan?.landingIndex ?? 0) + 3

                ZStack {
                    HStack(spacing: BookclubSelection.carouselSpacing) {
                        ForEach(0..<slots, id: \.self) { index in
                            if let book = book(at: index) {
                                BookclubCover(title: book.book.title, url: book.book.coverURL, size: .lg)
                                    .scaleEffect(revealed && index == plan?.landingIndex ? 1 : BookclubSelection.carouselScale)
                                    .opacity(!revealed || index == plan?.landingIndex ? 1 : BookclubSelection.quietOpacity)
                            }
                        }
                    }
                    .fixedSize()
                    .frame(width: proxy.size.width, alignment: .leading)
                    .offset(x: (proxy.size.width - BookclubCover.Size.lg.width) / 2 - position * stride)

                    if allowsMotion {
                        ForEach(0..<BookclubSelection.sparkCount, id: \.self) { index in
                            let angle = Double(index) * .pi * 2 / Double(BookclubSelection.sparkCount)
                            Capsule()
                                .fill(index.isMultiple(of: 2) ? BookclubColor.primary : BookclubAccent.amber.ink)
                                .frame(width: BookclubSelection.sparkSize / 2, height: BookclubSelection.sparkSize)
                                .rotationEffect(.degrees(revealed ? Double(index) * BookclubSelection.sparkRotation : 0))
                                .offset(
                                    x: revealed ? cos(angle) * BookclubSelection.sparkRadius : 0,
                                    y: revealed ? sin(angle) * BookclubSelection.sparkRadius : 0
                                )
                                .opacity(revealed ? 1 : 0)
                        }
                    }
                }
                .frame(width: proxy.size.width, height: proxy.size.height)
                .clipped()
            }
            .frame(height: BookclubSelection.carouselHeight)
        }
    }

    private func book(at index: Int) -> APIClubBook? {
        guard let plan else { return books.first }
        return books.first { $0.id == plan.bookID(at: index) }
    }
}
