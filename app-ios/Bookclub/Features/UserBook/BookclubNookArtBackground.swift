import SwiftUI

/// The writing-nook artwork, blurred and faint along the top edge of a sheet.
struct BookclubNookArtBackground: View {
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        ZStack(alignment: .top) {
            BookclubColor.surface
            Color.clear
                .frame(height: BookclubNookArtMetric.height)
                .overlay(alignment: .top) {
                    Image(colorScheme == .dark ? "ReviewNookDark" : "ReviewNookLight")
                        .resizable()
                        .scaledToFill()
                }
                .clipped()
                .blur(radius: BookclubNookArtMetric.blurRadius)
                .opacity(BookclubNookArtMetric.opacity)
                .mask(
                    LinearGradient(
                        colors: [BookclubColor.surface, BookclubColor.surface.opacity(0)],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                )
                .accessibilityHidden(true)
        }
        .ignoresSafeArea()
    }
}
