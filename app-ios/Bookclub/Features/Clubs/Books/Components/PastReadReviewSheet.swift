import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct PastReadReviewSheet: View {
    let reviews: [APIPastReadReview]
    let copy: BookclubCopy
    let isLoading: Bool
    let errorMessage: String?
    let resolvingReviewID: String?
    let onRetry: () -> Void
    let onResolve: (APIPastReadReview, String) async -> Void

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.clubPastReadReviewTitle)
                        .bookclubText(.headlineLg)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.clubPastReadReviewSubtitle)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                if isLoading && reviews.isEmpty {
                    ProgressView(copy.clubPastReadReviewLoading)
                        .frame(maxWidth: .infinity, alignment: .leading)
                } else if let errorMessage, reviews.isEmpty {
                    BookclubNotice(text: errorMessage, isError: true)
                    Button(copy.clubPastReadReviewRetry, action: onRetry)
                        .buttonStyle(
                            BookclubButtonStyle(
                                variant: .solid,
                                size: .md,
                                isLoading: isLoading
                            )
                        )
                        .disabled(isLoading)
                } else if reviews.isEmpty {
                    // intentionally no CTA: an empty review queue has nothing to resolve; new imports appear after refresh.
                    BookclubEmptyState(
                        title: copy.clubPastReadReviewEmpty,
                        message: copy.clubPastReadReviewSubtitle,
                        glyph: "checkmark.circle",
                        accent: .lagoon
                    ) { EmptyView() }
                } else {
                    if let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                        Button(copy.clubPastReadReviewRetry, action: onRetry)
                            .buttonStyle(
                                BookclubButtonStyle(
                                    variant: .text,
                                    size: .md,
                                    isLoading: isLoading
                                )
                            )
                            .disabled(isLoading)
                    }

                    VStack(spacing: BookclubSpace.stackSm) {
                        ForEach(reviews) { review in
                            pastReadReviewRow(review)
                        }
                    }
                }
            }
            .navigationTitle(copy.clubPastReadReviewTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }

    @ViewBuilder
    private func pastReadReviewRow(_ review: APIPastReadReview) -> some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: review.book.title, url: review.book.coverURL, size: .md)
                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(review.book.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                        Text(review.book.authorLine)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                HStack(spacing: BookclubSpace.stackSm) {
                    Button(copy.clubPastReadReviewRead) {
                        Task { await onResolve(review, "read") }
                    }
                    .buttonStyle(BookclubButtonStyle(
                        variant: review.isRead ? .solid : .tonal,
                        size: .md,
                        isLoading: resolvingReviewID == review.id
                    ))

                    Button(copy.clubPastReadReviewNotRead) {
                        Task { await onResolve(review, "not_read") }
                    }
                    .buttonStyle(BookclubButtonStyle(
                        variant: review.isRead ? .tonal : .solid,
                        size: .md,
                        isLoading: resolvingReviewID == review.id
                    ))
                }
                .disabled(resolvingReviewID != nil)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
