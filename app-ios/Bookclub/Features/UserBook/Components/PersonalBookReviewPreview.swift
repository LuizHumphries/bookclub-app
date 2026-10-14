import SwiftUI

/// The reader's one review on the Reviews tab, in an emphasized card. Tapping the text
/// edits it; the kind itself never changes. The text is clamped to a fixed height and the
/// overflow fades into the card; the full height is reported back to the model so the
/// footer can offer "view more".
struct PersonalBookReviewPreview: View {
    let review: APIUserBookAnnotation
    let entry: LibraryBook
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    private let accent = BookclubAccent.lagoon
    private var text: String { review.text ?? "" }
    private var fullHeight: CGFloat { model.reviewFullHeight }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubCard(padding: BookclubSpace.stackSm, fill: accent.fill) {
                VStack(alignment: .leading, spacing: 0) {
                    HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                        Button { model.composerTarget = NoteComposerTarget(annotation: review) } label: {
                            clampedText
                        }
                        .buttonStyle(BookclubPressStyle())
                        .accessibilityHint(copy.bookReviewEdit)
                        .accessibilityIdentifier("review.edit")

                        Button {
                            model.askToDelete(noteAt: 0, notes: entry.notes, annotationID: review.annotationId)
                        } label: {
                            Image(systemName: "trash")
                                .bookclubIcon(BookclubIcon.sm)
                                .foregroundStyle(accent.ink)
                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(BookclubPressStyle(scale: 0.9))
                        .disabled(model.isWorking)
                        .accessibilityLabel(copy.bookDeleteReview)
                    }

                    PersonalBookAudienceChip(
                        annotation: review,
                        audience: review.audience,
                        accent: accent,
                        entry: entry,
                        copy: copy,
                        model: model
                    )

                    PersonalBookAnnotationFooter(
                        writeLabel: copy.bookEditReviewShort,
                        writeID: "review.write",
                        viewMoreLabel: copy.bookViewMore,
                        viewMoreID: "review.see-all",
                        isEnabled: !model.isWorking,
                        onWrite: { model.composerTarget = NoteComposerTarget(annotation: review) },
                        onViewMore: fullHeight > BookclubReviewMetric.previewMaxHeight
                            ? { model.isShowingReview = true } : nil
                    )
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
            .onPreferenceChange(ReviewHeightKey.self) { model.reviewFullHeight = $0 }
            .contentShape(Rectangle())
    }
}

private struct ReviewHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}
