import SwiftUI

/// The reader's one review on the Reviews tab, in an emphasized card. Tapping the text
/// edits it; the kind itself never changes. The text is clamped to a fixed height and the
/// overflow fades into the card; the full height is reported back so the host can offer
/// "view more". The audience control and the footer are slots.
struct PersonalBookReviewPreview<AudienceChip: View, Footer: View>: View {
    let text: String
    let accent: BookclubAccent
    @Binding var fullHeight: CGFloat
    let isWorking: Bool
    let editHint: String
    let deleteLabel: String
    let onEdit: () -> Void
    let onDelete: () -> Void
    @ViewBuilder let audienceChip: () -> AudienceChip
    @ViewBuilder let footer: () -> Footer

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubCard(padding: BookclubSpace.stackSm, fill: accent.fill) {
                VStack(alignment: .leading, spacing: 0) {
                    HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                        Button(action: onEdit) {
                            clampedText
                        }
                        .buttonStyle(BookclubPressStyle())
                        .accessibilityHint(editHint)
                        .accessibilityIdentifier("review.edit")

                        Button(action: onDelete) {
                            Image(systemName: "trash")
                                .bookclubIcon(BookclubIcon.sm)
                                .foregroundStyle(accent.ink)
                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(BookclubPressStyle(scale: 0.9))
                        .disabled(isWorking)
                        .accessibilityLabel(deleteLabel)
                    }

                    audienceChip()

                    footer()
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    /// The review clamped to a fixed height; overflow fades into the card instead of cutting off.
    private var clampedText: some View {
        Text(text)
            .bookclubText(.bodyMdStrong)
            .foregroundStyle(accent.ink)
            .multilineTextAlignment(.leading)
            .fixedSize(horizontal: false, vertical: true)
            .background(
                GeometryReader { proxy in
                    Color.clear.preference(key: ReviewHeightKey.self, value: proxy.size.height)
                }
            )
            .frame(maxWidth: .infinity, maxHeight: BookclubReviewMetric.previewMaxHeight, alignment: .topLeading)
            .clipped()
            .overlay(alignment: .bottom) {
                if fullHeight > BookclubReviewMetric.previewMaxHeight {
                    LinearGradient(
                        colors: [accent.fill.opacity(0), accent.fill],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                    .frame(height: BookclubReviewMetric.previewFadeHeight)
                    .allowsHitTesting(false)
                }
            }
            .onPreferenceChange(ReviewHeightKey.self) { fullHeight = $0 }
            .contentShape(Rectangle())
    }
}
