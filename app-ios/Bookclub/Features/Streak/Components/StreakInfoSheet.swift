import SwiftUI

/// What the Some / More / Lots day markers mean: the marker art, its label and its page range.
struct StreakInfoSheet: View {
    let copy: BookclubCopy
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.streakInfoTitle)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)
                Text(copy.streakInfoIntro)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .fixedSize(horizontal: false, vertical: true)
                VStack(alignment: .leading, spacing: BookclubSpace.s2) {
                    ForEach(BookclubReadingVolumeMarker.allCases, id: \.self) { marker in
                        HStack(spacing: BookclubSpace.s1) {
                            ReadingVolumeMarkerImage(marker: marker)
                            VStack(alignment: .leading, spacing: 0) {
                                Text(copy.readingVolumeLabel(marker))
                                    .bookclubText(.labelBold)
                                    .foregroundStyle(BookclubColor.onSurface)
                                Text(copy.readingVolumeDetail(marker))
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                            }
                            Spacer(minLength: 0)
                        }
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(copy.readingVolumeAccessibility(marker))
                        .accessibilityIdentifier("home.streak.info.\(marker.rawValue)")
                    }
                }
                Button(copy.doneAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true))
                    .accessibilityIdentifier("home.streak.info.done")
            }
            .padding(BookclubSpace.containerMargin)
        }
        .scrollBounceBehavior(.basedOnSize)
        .bookclubSheet([.medium, .large])
        .accessibilityIdentifier("home.streak.info.sheet")
    }
}
