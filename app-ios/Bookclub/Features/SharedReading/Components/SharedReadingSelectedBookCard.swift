import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct SharedReadingSelectedBookCard: View {
    let round: APISharedReadingRound
    let book: APIClubBook?
    let totalBookCount: Int
    let copy: BookclubCopy
    var showsPendingParticipantAction = false
    let onOpenBook: (String) -> Void
    let onOpenPendingParticipantSelection: () -> Void
    let onViewBooks: () -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var title: String {
        book?.book.title ?? copy.sharedReadingBookFallback
    }

    private var stateLabel: String {
        switch round.state {
        case .active: return copy.sharedReadingActiveBook
        case .scheduled: return copy.sharedReadingScheduledBook
        case .finalized, .unknown: return copy.sharedReadingStateUnavailable
        }
    }

    private var timingLabel: String {
        switch round.state {
        case .active:
            return copy.sharedReadingDeadline(formattedDate(round.deadlineAt))
        case .scheduled:
            return copy.sharedReadingScheduledFor(formattedDate(round.startsAt))
        case .finalized, .unknown:
            return copy.sharedReadingStateUnavailable
        }
    }

    var body: some View {
        BookclubCard(padding: 0) {
            Button(action: {
                if showsPendingParticipantAction {
                    onOpenPendingParticipantSelection()
                } else {
                    onOpenBook(round.clubBookId)
                }
            }) {
                heroContent
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(
                showsPendingParticipantAction
                    ? copy.sharedReadingPendingBodyLabel(title)
                    : copy.sharedReadingClubBookBodyLabel(title)
            )
            .accessibilityValue(timingLabel)
            .accessibilityHint(
                showsPendingParticipantAction
                    ? copy.sharedReadingPendingBodyHint()
                    : copy.sharedReadingClubBookBodyHint
            )

            BookclubRowDivider()

            Button(action: onViewBooks) {
                ViewThatFits(in: .horizontal) {
                    HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
                        collectionCount
                        Spacer(minLength: 0)
                        collectionAction.fixedSize()
                    }
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        collectionCount
                        collectionAction
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.vertical, BookclubSpace.s1)
                .frame(minHeight: BookclubSpace.tapTarget)
                .contentShape(Rectangle())
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(copy.sharedReadingViewAllBooks)
            .accessibilityValue(copy.clubBookCount(totalBookCount))
            .accessibilityHint(copy.sharedReadingViewAllBooksHint)
        }
    }

    @ViewBuilder
    private var heroContent: some View {
        Group {
            if dynamicTypeSize.isAccessibilitySize {
                accessibleHero
            } else {
                standardHero
            }
        }
        .contentShape(Rectangle())
    }

    private var details: some View {
        SharedReadingSelectedBookDetails(
            title: title,
            author: book?.book.authorLine,
            stateLabel: round.state == .active ? nil : stateLabel,
            timingLabel: timingLabel,
            pendingHint: showsPendingParticipantAction ? copy.sharedReadingPendingHint : nil,
            titleLineLimit: dynamicTypeSize.isAccessibilitySize ? nil : 3
        )
    }

    private var collectionCount: some View {
        Text(copy.clubBookCount(totalBookCount))
            .bookclubText(.labelSm)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
    }

    private var collectionAction: some View {
        Text(copy.sharedReadingViewAllBooks)
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.primary)
            .fixedSize(horizontal: false, vertical: true)
    }

    private var standardHero: some View {
        details
            .padding(.leading, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.cardPadding)
            .padding(.trailing, BookclubSelectedBook.textTrailingInset)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background { SharedReadingBlendedCover(book: book) }
    }

    private var accessibleHero: some View {
        VStack(alignment: .leading, spacing: 0) {
            details
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.vertical, BookclubSpace.cardPadding)
            SharedReadingBlendedCover(book: book)
                .frame(height: BookclubSelectedBook.accessibleCoverHeight)
        }
    }

    private func formattedDate(_ value: String) -> String {
        guard let date = APITimestamp.parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = settings.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }
}
