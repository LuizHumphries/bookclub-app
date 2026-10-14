import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct SharedReadingPollCard: View {
    let poll: APISharedReadingPoll
    let books: [APIClubBook]
    let copy: BookclubCopy
    let canManage: Bool
    let canVote: Bool
    let isSubmitting: Bool
    let onChooseManual: () -> Void
    let onVote: (APISharedReadingPoll, String) -> Void
    let onCancel: (APISharedReadingPoll) -> Void

    private var booksByID: [String: APIClubBook] {
        Dictionary(books.map { ($0.id, $0) }, uniquingKeysWith: { first, _ in first })
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
                        Text(copy.sharedReadingPollTitle)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                        Spacer(minLength: 0)
                        Text(copy.sharedReadingPollVoteCount(poll.totalVotes))
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .monospacedDigit()
                        if canManage {
                            Menu {
                                Button(copy.sharedReadingChooseManual, systemImage: "book.closed", action: onChooseManual)
                                Button(copy.sharedReadingCancelPoll, systemImage: "xmark", role: .destructive) { onCancel(poll) }
                            } label: {
                                Image(systemName: "ellipsis")
                                    .bookclubIcon(BookclubIcon.md)
                                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            }
                            .accessibilityLabel(copy.clubMoreActions)
                            .disabled(isSubmitting)
                        }
                    }

                    Text(copy.sharedReadingPollBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                VStack(spacing: BookclubSpace.stackSm) {
                    ForEach(poll.options, id: \.clubBookId) { option in
                        pollOption(option)
                    }
                }


            }
        }
    }

    private func pollOption(_ option: APISharedReadingPollOption) -> some View {
        let book = booksByID[option.clubBookId]
        let isSelected = poll.viewerVoteClubBookId == option.clubBookId

        return Button {
            onVote(poll, option.clubBookId)
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                if let book {
                    BookclubCover(
                        title: book.book.title,
                        url: book.book.coverURL,
                        size: .sm
                    )
                } else {
                    BookclubCoverPlaceholder(size: .sm)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(book?.book.title ?? copy.sharedReadingBookFallback)
                        .bookclubText(.labelBold)
                        .foregroundStyle(
                            isSelected
                                ? BookclubColor.onPrimaryFixedVariant
                                : BookclubColor.onSurface
                        )
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(copy.sharedReadingPollVoteCount(option.voteCount))
                        .bookclubText(.labelSm)
                        .foregroundStyle(
                            isSelected
                                ? BookclubColor.onPrimaryFixedVariant
                                : BookclubColor.onSurfaceVariant
                        )
                        .monospacedDigit()
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                if isSelected {
                    VStack(spacing: BookclubSpace.micro) {
                        Image(systemName: "checkmark.circle.fill")
                            .bookclubIcon(BookclubIcon.md)
                            .accessibilityHidden(true)
                        Text(copy.sharedReadingPollYourVote)
                            .bookclubText(.labelSm)
                            .lineLimit(1)
                    }
                    .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                } else {
                    Image(systemName: "circle")
                        .bookclubIcon(BookclubIcon.xl)
                        .foregroundStyle(BookclubColor.outlineVariant)
                        .accessibilityHidden(true)
                }
            }
            .padding(BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.controlHeight)
            .background(
                isSelected
                    ? BookclubColor.primaryFixed
                    : BookclubColor.surfaceContainerLow
            )
            .clipShape(
                RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous)
            )
            .contentShape(
                RoundedRectangle(cornerRadius: BookclubRadius.input, style: .continuous)
            )
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(!canVote || isSubmitting || isSelected)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}
