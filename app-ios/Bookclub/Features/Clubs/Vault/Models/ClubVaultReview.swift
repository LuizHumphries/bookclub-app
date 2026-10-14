import SwiftUI

/// A member's review: the same colour block as a note, but set apart by a quote glyph.
/// On the club page it clamps with a "View more" that opens the rest in place; in the
/// View more list it is only a short preview that opens the full review in its own sheet.
struct ClubVaultReview: View {
    let text: String
    let accent: BookclubAccent
    let viewMoreLabel: String
    let display: ClubReviewDisplay
    let reportLabel: String?
    let onReport: (() -> Void)?
    let onOpen: (() -> Void)?

    @State private var isExpanded = false
    private var isLong: Bool { text.unicodeScalars.count > BookclubReviewMetric.clubClampCharacters }
    private var isPreview: Bool { onOpen != nil }
    private var shownText: String {
        guard isPreview, text.unicodeScalars.count > BookclubReviewMetric.clubPreviewCharacters else { return text }
        let head = String(String.UnicodeScalarView(text.unicodeScalars.prefix(BookclubReviewMetric.clubPreviewCharacters)))
        return head.trimmingCharacters(in: .whitespacesAndNewlines)
    }
    private var isCut: Bool { isPreview && text.unicodeScalars.count > BookclubReviewMetric.clubPreviewCharacters }
    private var lineLimit: Int? {
        if isPreview { return BookclubReviewMetric.clubPreviewLines }
        if display.isFull || isExpanded || !isLong { return nil }
        return BookclubReviewMetric.clubClampLines
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                Image(systemName: "quote.opening")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(accent.ink.opacity(0.6))
                    .accessibilityHidden(true)
                Text(shownText)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(accent.ink)
                    .lineLimit(lineLimit)
                    .fixedSize(horizontal: false, vertical: true)
                    .mask {
                        if isCut {
                            VStack(spacing: 0) {
                                Color.black
                                LinearGradient(colors: [.black, .clear], startPoint: .top, endPoint: .bottom)
                                    .frame(height: BookclubReviewMetric.previewFadeHeight)
                            }
                        } else {
                            Color.black
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .contentShape(Rectangle())
                    .onTapGesture {
                        if isPreview { onOpen?() } else if isLong { isExpanded = true }
                    }
                if let onReport, let reportLabel {
                    Menu {
                        Button(reportLabel, systemImage: "flag", action: onReport)
                    } label: {
                        Image(systemName: "ellipsis")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    }
                    .accessibilityLabel(reportLabel)
                }
            }
            if isPreview {
                if isCut {
                    Button(viewMoreLabel) { onOpen?() }
                        .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                        .accessibilityIdentifier("club.review.view-more")
                }
            } else if isLong && !isExpanded && !display.isFull {
                Button(viewMoreLabel) { isExpanded = true }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                    .accessibilityIdentifier("club.review.view-more")
            }
        }
        .padding(BookclubSpace.stackSm)
        .background(accent.messageFill)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.reactionMessage, style: .continuous))
    }
}
