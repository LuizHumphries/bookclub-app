import Foundation
import SwiftUI

struct ReactionGlyph: View {
    let kind: ReactionKind

    private var markColor: Color {
        if case .unknown = kind { return BookclubColor.onSurfaceVariant }
        return kind.accent.ink
    }

    var body: some View {
        Image(systemName: kind.symbolName)
            .bookclubIcon(BookclubIcon.lg)
            .foregroundStyle(markColor)
            .frame(width: BookclubReactionsPageMetric.reactionGlyphMark, height: BookclubReactionsPageMetric.reactionGlyphMark)
            .frame(width: BookclubReactionsPageMetric.reactionGlyphBox, height: BookclubReactionsPageMetric.reactionGlyphBox)
            .accessibilityHidden(true)
    }
}

struct ReactionsLoadingState: View {
    let copy: BookclubCopy
    let isClub: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.zero) {
            ForEach(0..<2, id: \.self) { _ in
                Rectangle().fill(BookclubColor.outlineVariant).frame(height: BookclubRadius.hairline)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineLg)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
                .frame(minHeight: BookclubReactionsPageMetric.groupHeaderMinHeight)
                ReactionsLoadingRow(isClub: isClub)
                ReactionsLoadingRow(isClub: isClub)
            }
        }
        .bookclubSkeleton(label: copy.reactionsLoading)
    }
}

private struct ReactionsLoadingRow: View {
    let isClub: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if isClub {
                HStack(spacing: BookclubSpace.stackSm) {
                    Circle()
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.avatarDefault, height: BookclubSpace.avatarDefault)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
            }
            HStack(spacing: BookclubSpace.stackSm) {
                Circle().fill(BookclubColor.surfaceContainerHigh).frame(width: BookclubReactionsPageMetric.reactionGlyphBox, height: BookclubReactionsPageMetric.reactionGlyphBox)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineSm)
                    BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .frame(minHeight: isClub ? BookclubReactionsPageMetric.clubRowMinHeight : BookclubReactionsPageMetric.yoursRowMinHeight)
    }
}

struct ReactionsExactPageEmpty: View {
    let copy: BookclubCopy
    let page: Int
    let clear: () -> Void

    var body: some View {
        BookclubEmptyState(
            title: copy.reactionsEmptyTitle,
            message: copy.reactionsNoPage(page),
            glyph: "face.smiling",
            accent: .amber
        ) {
            ReactionsShowAllAction(copy: copy, action: clear)
        }
        .padding(.top, BookclubSpace.pageSection)
    }
}

struct ReactionsShowAllAction: View {
    let copy: BookclubCopy
    let action: () -> Void

    var body: some View {
        Button(copy.reactionsShowAll, action: action)
            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
    }
}
