import SwiftUI

struct WhatIsNewPage: View {
    let step: WhatIsNewStep
    let copy: BookclubCopy
    let language: AppLanguage
    let width: CGFloat
    let hasEntered: Bool
    let reduceMotion: Bool

    private func stage(_ steps: Double) -> Animation? {
        guard !reduceMotion else { return nil }
        return BookclubMotion.changelogEntrance.delay(BookclubMotion.durationChangelogStagger * steps)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.zero) {
            // Transparent page art painted straight onto the card: it bleeds through the top
            // corners and falls off in alpha at its lower edge, so the two fuse.
            Image(step.artworkName(language: language), bundle: .main)
                .resizable()
                .scaledToFit()
                .frame(width: width, height: width / BookclubChangelogMetric.artworkAspect)
                .accessibilityHidden(true)
                // The devices drift down into focus rather than snapping in at full size: the
                // art is the page's subject, so it is the one thing given room to move.
                .scaleEffect(hasEntered ? 1 : BookclubChangelogMetric.entranceArtScale, anchor: .top)
                .offset(y: hasEntered ? 0 : -BookclubChangelogMetric.entranceArtRise)
                .opacity(hasEntered ? 1 : 0)
                .animation(stage(BookclubChangelogMetric.entranceArtStep), value: hasEntered)

            // The art's height follows the card's width, so on a short screen the copy is what
            // must yield. It scrolls rather than being cut off mid-sentence.
            ScrollView(.vertical, showsIndicators: false) {
                VStack(alignment: .leading, spacing: BookclubSpace.sectionContent) {
                    Text("\(copy.changelogTitle) · \(copy.changelogStepCounter(step.rawValue + 1, total: WhatIsNewStep.allCases.count))")
                        .bookclubText(.labelBold)
                        .tracking(1.4)
                        .foregroundStyle(BookclubColor.primary)
                        .modifier(EntranceRise(shown: hasEntered, animation: stage(3)))
                    Text(step.title(copy: copy))
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .modifier(EntranceRise(shown: hasEntered, animation: stage(4)))
                    Text(step.body(copy: copy))
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                        .modifier(EntranceRise(shown: hasEntered, animation: stage(5)))
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.top, BookclubSpace.relatedSiblings)
                .padding(.bottom, BookclubSpace.relatedSiblings)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
