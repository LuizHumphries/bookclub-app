import Foundation
import Observation
import SwiftUI

struct BookclubLaunchView: View {
    @Environment(AppSettings.self) private var settings
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isVisible = false

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ZStack(alignment: .bottomLeading) {
            BookclubColor.surface
                .ignoresSafeArea()

            BookclubHeroArtwork(heightFraction: 0.68)
                .opacity(isVisible ? 1 : 0)

            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.launchTitle)
                        .bookclubText(.displayLg)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(copy.launchSubtitle)
                        .bookclubText(.bodyLg)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                ProgressView()
                    .tint(BookclubColor.primary)
                    .accessibilityLabel(copy.launchSubtitle)
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.bottom, BookclubSpace.s6)
            .opacity(isVisible ? 1 : 0)
            .offset(y: isVisible ? 0 : BookclubSpace.s1)
        }
        .onAppear {
            withAnimation(reduceMotion ? nil : BookclubMotion.expressive) {
                isVisible = true
            }
        }
    }
}
