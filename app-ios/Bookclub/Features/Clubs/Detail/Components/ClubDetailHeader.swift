import SwiftUI

/// The top of the club detail: identity, the read-only notice, the lifecycle status
/// slot, the past-read review prompt and the stats strip.
///
/// `status` is a slot so the lifecycle notices stay owned by the screen that drives
/// the lifecycle. Android counterpart: `ClubIdentity` plus `ClubStats`.
struct ClubDetailHeader<Status: View>: View {
    let club: APIClub
    let copy: BookclubCopy
    let memberCount: Int
    let bookCount: Int
    let pageCount: Int
    let dayCount: Int
    let hasPendingPastReadReviews: Bool
    let pastReadReviewError: String?
    let isLoadingPastReadReviews: Bool
    let onReviewPastReads: () -> Void
    let onRetryPastReadReviews: () -> Void
    let onOpenMembers: () -> Void
    let onOpenBooks: () -> Void
    @ViewBuilder let status: () -> Status

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            ClubIdentityHeader(club: club, copy: copy, memberCount: memberCount)

            if club.isReadOnly {
                ClubReadOnlyNotice(state: club.state, copy: copy)
            }

            status()

            if hasPendingPastReadReviews {
                ClubPastReadReviewBanner(copy: copy, onReview: onReviewPastReads)
            }

            if let pastReadReviewError {
                ClubPastReadReviewError(
                    copy: copy,
                    message: pastReadReviewError,
                    isLoading: isLoadingPastReadReviews,
                    onRetry: onRetryPastReadReviews
                )
            }

            ClubStatsStrip(
                memberCount: memberCount,
                bookCount: bookCount,
                pageCount: pageCount,
                dayCount: dayCount,
                copy: copy,
                onOpenMembers: onOpenMembers,
                onOpenBooks: onOpenBooks
            )
        }
    }
}
