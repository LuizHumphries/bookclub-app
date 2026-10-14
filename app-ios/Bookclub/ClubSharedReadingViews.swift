import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


struct SharedReadingClubBooks: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let rounds: [APISharedReadingRound]
    let currentRound: APISharedReadingRound?
    let openPoll: APISharedReadingPoll?
    let store: LibraryStore
    let copy: BookclubCopy
    let canManage: Bool
    let canVote: Bool
    let hasLoaded: Bool
    let isLoading: Bool
    let isSubmitting: Bool
    let errorMessage: String?
    let canAddBook: Bool
    let onAddBook: () -> Void
    let onOpenBook: (String) -> Void
    let onOpenPendingParticipantSelection: (APISharedReadingRound) -> Void
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void
    let onVote: (APISharedReadingPoll, String) -> Void
    let onCancelPoll: (APISharedReadingPoll) -> Void
    let onRetry: () -> Void

    @Binding var isShowingBookDrawer: Bool
    @State private var pendingOpenBookID: String?

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
        }
    }

    private var eligibleBooks: [APIClubBook] {
        let retainedBookIDs = Set(rounds.map(\.clubBookId))
        return books.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    private var viewerStatuses: [String: ReadingStatus] {
        var byBookID: [String: ReadingStatus] = [:]
        var byExternalID: [String: ReadingStatus] = [:]
        for entry in store.books {
            guard let status = entry.status else { continue }
            byBookID[entry.book.id] = status
            if let external = entry.book.externalId, !external.isEmpty {
                byExternalID[external] = status
            }
        }

        var result: [String: ReadingStatus] = [:]
        for book in books {
            if let status = byBookID[book.book.id] {
                result[book.id] = status
            } else if let external = book.book.externalId,
                      let status = byExternalID[external] {
                result[book.id] = status
            }
        }
        return result
    }

    private var activeReaderCounts: [String: Int] {
        var counts: [String: Int] = [:]
        for reading in latestOpenClubReadingsByMembership(readings).values {
            counts[reading.clubBookId, default: 0] += 1
        }
        return counts
    }

    private var viewerHasPendingSelection: Bool {
        guard canVote, let currentRound else { return false }
        return sharedReadingRoundNeedsParticipantSelection(
            currentRound,
            viewerMembershipID: club.viewerMembership?.id
        )
    }

    private var leadingBookID: String? {
        activeReaderCounts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
        }?.key
    }

    private var presentation: SharedReadingClubBooksPresentation {
        SharedReadingClubBooksPresentation.resolve(
            rounds: rounds,
            polls: openPoll.map { [$0] } ?? [],
            canManage: canManage,
            hasLoaded: hasLoaded,
            isLoading: isLoading,
            hasError: errorMessage != nil
        )
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            if let errorMessage, presentation != .unavailable {
                BookclubNotice(text: errorMessage, tone: .error)
            }

            switch presentation {
            case .loading:
                SharedReadingBooksLoadingCard(label: copy.sharedReadingLoading)

            case let .selected(roundID, clubBookID):
                if let round = currentRound, round.id == roundID {
                    SharedReadingSelectedBookCard(
                        round: round,
                        book: books.first { $0.id == clubBookID },
                        totalBookCount: orderedBooks.count,
                        copy: copy,
                        showsPendingParticipantAction: viewerHasPendingSelection,
                        onOpenBook: onOpenBook,
                        onOpenPendingParticipantSelection: {
                            onOpenPendingParticipantSelection(round)
                        },
                        onViewBooks: { isShowingBookDrawer = true }
                    )
                    if canManage,
                       (round.state == .active || round.state == .scheduled) {
                        NavigationLink(value: AppRoute.sharedReading(club.id)) {
                            Label(copy.sharedReadingManage, systemImage: "slider.horizontal.3")
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                        .accessibilityHint(copy.sharedReadingManageHint)
                    }
                    if let openPoll {
                        SharedReadingPollCard(
                            poll: openPoll,
                            books: books,
                            copy: copy,
                            canManage: canManage,
                            canVote: canVote,
                            isSubmitting: isSubmitting,
                            onChooseManual: onChooseManual,
                            onVote: onVote,
                            onCancel: onCancelPoll
                        )
                    }
                } else {
                    unavailableState
                }

            case let .voting(pollID):
                if let openPoll, openPoll.id == pollID {
                    SharedReadingPollCard(
                        poll: openPoll,
                        books: books,
                        copy: copy,
                        canManage: canManage,
                        canVote: canVote,
                        isSubmitting: isSubmitting,
                        onChooseManual: onChooseManual,
                        onVote: onVote,
                        onCancel: onCancelPoll
                    )
                } else {
                    unavailableState
                }

            case .managerSelection:
                if eligibleBooks.isEmpty {
                    SharedReadingSelectBookCard(
                        copy: copy,
                        canAddBook: canAddBook,
                        isSubmitting: isSubmitting,
                        onAddBook: onAddBook
                    )
                } else {
                    SharedReadingManagerSelectionCard(
                        eligibleBookCount: eligibleBooks.count,
                        copy: copy,
                        isSubmitting: isSubmitting,
                        onChooseManual: onChooseManual,
                        onChooseRandom: onChooseRandom,
                        onStartPoll: onStartPoll
                    )
                }

            case .memberWaiting:
                SharedReadingWaitingCard(copy: copy)

            case .unavailable:
                unavailableState
            }
        }
        .onChange(of: club.id) { _, _ in
            isShowingBookDrawer = false
            pendingOpenBookID = nil
        }
        .sheet(isPresented: $isShowingBookDrawer, onDismiss: completePendingDrawerAction) {
            ClubBooksDrawer(title: copy.clubBooksTitle, closeLabel: copy.closeAction) {
                ClubBookCollectionDrawerContent(
                    club: club,
                    books: books,
                    readings: readings,
                    store: store,
                    copy: copy,
                    canStartReading: false,
                    onOpenBook: { bookID in
                        pendingOpenBookID = bookID
                        isShowingBookDrawer = false
                    },
                    onStartReading: { _ in },
                    onResumeReading: { _ in }
                )
            }
        }
    }

    @ViewBuilder
    private var unavailableState: some View {
        BookclubNotice(
            text: errorMessage ?? copy.sharedReadingStateUnavailable,
            tone: .error
        )
        Button(copy.clubRetry, action: onRetry)
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
    }

    private func completePendingDrawerAction() {
        guard let bookID = pendingOpenBookID else { return }
        pendingOpenBookID = nil
        onOpenBook(bookID)
    }

    private func bookRank(_ book: APIClubBook) -> Int {
        switch book.typedState {
        case .available: return 0
        case .archived: return 2
        case .pastRead: return 3
        case .unknown: return 1
        }
    }
}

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
        bookDetails
            .padding(.leading, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.cardPadding)
            .padding(.trailing, BookclubSelectedBook.textTrailingInset)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background { blendedCover }
    }

    private var accessibleHero: some View {
        VStack(alignment: .leading, spacing: 0) {
            bookDetails
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.vertical, BookclubSpace.cardPadding)
            blendedCover
                .frame(height: BookclubSelectedBook.accessibleCoverHeight)
        }
    }

    private var blendedCover: some View {
        GeometryReader { proxy in
            Group {
                if let book {
                    BookclubCover(
                        title: book.book.title,
                        url: book.book.coverURL,
                        size: .lg,
                        fillsWidth: true,
                        showsChrome: false
                    )
                } else {
                    BookclubColor.surfaceContainerHigh
                }
            }
            .frame(width: proxy.size.width * BookclubSelectedBook.coverWidthFraction)
            .fixedSize(horizontal: false, vertical: true)
            .frame(height: proxy.size.height, alignment: .top)
            .clipped()
            .mask(BookclubSelectedBook.leadingFade)
            .mask(BookclubSelectedBook.bottomFade)
            .frame(maxWidth: .infinity, alignment: .trailing)
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    private var bookDetails: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            if round.state != .active {
                Text(stateLabel)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }

            Text(title)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .lineLimit(dynamicTypeSize.isAccessibilitySize ? nil : 3)
                .fixedSize(horizontal: false, vertical: true)

            if let author = book?.book.authorLine, !author.isEmpty {
                Text(author)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(2)
            }

            Text(timingLabel)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)

            if showsPendingParticipantAction {
                Text(copy.sharedReadingPendingHint)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.primary)
                    .fixedSize(horizontal: false, vertical: true)
            }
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

struct SharedReadingSelectBookCard: View {
    let copy: BookclubCopy
    let canAddBook: Bool
    let isSubmitting: Bool
    let onAddBook: () -> Void

    var body: some View {
        BookclubSelectionSurface {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.sharedReadingSelectBook)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingNoEligibleBooks)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                if canAddBook {
                    Button(copy.clubAddBookAction, systemImage: "plus", action: onAddBook)
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                        .disabled(isSubmitting)
                }
            }
            .padding(BookclubSpace.cardPaddingLg)
        }
    }
}

struct SharedReadingManagerSelectionCard: View {
    let eligibleBookCount: Int
    let copy: BookclubCopy
    let isSubmitting: Bool
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void

    var body: some View {
        BookclubSelectionSurface {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.sharedReadingManagerPrompt)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingManagerBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }

                if eligibleBookCount == 0 {
                    Text(copy.sharedReadingNoEligibleBooks)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                SharedReadingManagerActionButtons(
                    copy: copy,
                    canChoose: eligibleBookCount > 0,
                    canStartPoll: eligibleBookCount >= 2,
                    isSubmitting: isSubmitting,
                    onChooseManual: onChooseManual,
                    onChooseRandom: onChooseRandom,
                    onStartPoll: onStartPoll
                )
            }
            .padding(BookclubSpace.cardPaddingLg)
        }
    }
}

struct SharedReadingManagerActionButtons: View {
    let copy: BookclubCopy
    let canChoose: Bool
    let canStartPoll: Bool
    let isSubmitting: Bool
    let onChooseManual: () -> Void
    let onChooseRandom: () -> Void
    let onStartPoll: () -> Void

    var body: some View {
        VStack(spacing: BookclubSpace.s1) {
            action(copy.sharedReadingChooseManual, detail: copy.sharedReadingManualHint,
                   icon: "book.closed", accent: .cobalt, enabled: canChoose, onTap: onChooseManual)
            action(copy.sharedReadingChooseRandom, detail: copy.sharedReadingRandomHint,
                   icon: "shuffle", accent: .amber, enabled: canChoose, onTap: onChooseRandom)
            action(copy.sharedReadingStartPoll, detail: copy.sharedReadingPollHint,
                   icon: "person.2", accent: .moss, enabled: canStartPoll, onTap: onStartPoll)
        }
    }

    private func action(
        _ title: String,
        detail: String,
        icon: String,
        accent: BookclubAccent,
        enabled: Bool,
        onTap: @escaping () -> Void
    ) -> some View {
        Button(action: onTap) {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .font(.system(size: BookclubIcon.xl, weight: BookclubSelection.iconWeight))
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(accent.fill, in: Circle())
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title).bookclubText(.labelBold).foregroundStyle(BookclubColor.onSurface)
                    Text(detail).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .fixedSize(horizontal: false, vertical: true)
                Image(systemName: "arrow.up.right")
                    .font(.system(size: BookclubIcon.sm, weight: BookclubSelection.iconWeight))
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.s4, height: BookclubSpace.s4)
                    .background(accent.fill, in: Circle())
            }
            .multilineTextAlignment(.leading)
            .padding(.horizontal, BookclubSpace.stackSm)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSelection.rowHeight)
            .background(BookclubColor.surfaceContainerLow)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(!enabled || isSubmitting)
    }
}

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

struct SharedReadingWaitingCard: View {
    let copy: BookclubCopy
    var allowsMotion = true

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isTurning = false

    private var motionIsDisabled: Bool {
        reduceMotion || !allowsMotion
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            HStack(spacing: BookclubSpace.gutter) {
                Image(systemName: "hourglass")
                    .bookclubIcon(BookclubIcon.xl)
                    .foregroundStyle(BookclubColor.primary)
                    .frame(
                        width: BookclubSpace.controlHeight,
                        height: BookclubSpace.controlHeight
                    )
                    .background(BookclubColor.primaryTint10)
                    .clipShape(Circle())
                    .rotationEffect(.degrees(isTurning && !motionIsDisabled ? 180 : 0))
                    .animation(motionIsDisabled ? nil : BookclubMotion.waiting, value: isTurning)
                    .accessibilityHidden(true)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.sharedReadingWaitingTitle)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingWaitingBody)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .onAppear { isTurning = !motionIsDisabled }
        .onChange(of: reduceMotion) { _, reduced in
            isTurning = !reduced && allowsMotion
        }
        .accessibilityElement(children: .combine)
    }
}

struct SharedReadingBooksLoadingCard: View {
    let label: String
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        BookclubCard(padding: 0) {
            if dynamicTypeSize.isAccessibilitySize {
                details
                    .padding(.horizontal, BookclubSpace.cardPaddingLg)
                    .padding(.vertical, BookclubSpace.cardPadding)
                artwork.frame(height: BookclubSelectedBook.accessibleCoverHeight)
            } else {
                details
                    .padding(.leading, BookclubSpace.cardPaddingLg)
                    .padding(.trailing, BookclubSelectedBook.textTrailingInset)
                    .padding(.vertical, BookclubSpace.cardPadding)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background { artwork }
            }
            BookclubRowDivider()
            ViewThatFits(in: .horizontal) {
                HStack(spacing: BookclubSpace.stackSm) {
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                    Spacer(minLength: BookclubSpace.stackSm)
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                }
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6)
                    BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                }
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.s1)
            .frame(minHeight: BookclubSpace.tapTarget)
        }
        .bookclubSkeleton(label: label)
    }

    private var details: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            VStack(spacing: 0) {
                BookclubSkeletonLine(.headlineLg)
                BookclubSkeletonLine(.headlineLg)
            }
            BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
            BookclubSkeletonLine(.labelSm)
        }
    }

    private var artwork: some View {
        GeometryReader { proxy in
            BookclubColor.surfaceContainerHigh
                .frame(width: proxy.size.width * BookclubSelectedBook.coverWidthFraction)
                .mask(BookclubSelectedBook.leadingFade)
                .mask(BookclubSelectedBook.bottomFade)
                .frame(maxWidth: .infinity, alignment: .trailing)
        }
    }
}

struct SharedReadingPollSetupSheet: View {
    let books: [APIClubBook]
    let isSubmitting: Bool
    let onConfirm: ([String]) async -> Bool

    @State private var didFail = false
    @State private var isSaving = false
    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }
    private var candidates: [APIClubBook] { SharedReadingPollSelection.candidates(from: books) }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(copy.sharedReadingPollSetupTitle)
                            .bookclubText(.headlineLg)
                            .foregroundStyle(BookclubColor.onSurface)
                            .accessibilityAddTraits(.isHeader)
                        Text(copy.sharedReadingPollSetupBody)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    }
                    if didFail {
                        BookclubNotice(text: copy.sharedReadingPollCreateFailed, tone: .error)
                    }
                    if candidates.count < 2 {
                        BookclubNotice(text: copy.sharedReadingPollNeedsBooks, tone: .info)
                    }
                    VStack(spacing: BookclubSpace.stackSm) {
                        ForEach(candidates) { book in
                            SharedReadingBookOption(book: book)
                        }
                    }
                }
                .padding(BookclubSpace.containerMargin)
            }
            .background(BookclubColor.surface)
            .safeAreaInset(edge: .bottom) {
                Button(copy.sharedReadingPollOpenAction) { confirm() }
                    .buttonStyle(BookclubButtonStyle(isLoading: isSaving || isSubmitting))
                    .disabled(candidates.count < 2 || isSaving || isSubmitting)
                    .padding(BookclubSpace.containerMargin)
                    .background(BookclubColor.surface)
            }
            .navigationTitle("")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(copy.closeAction, systemImage: "xmark") { dismiss() }
                        .labelStyle(.iconOnly)
                        .disabled(isSaving || isSubmitting)
                }
            }
        }
        .bookclubSheet([.large])
        .interactiveDismissDisabled(isSaving || isSubmitting)
    }

    private func confirm() {
        let selection = candidates.map(\.id)
        guard (2...4).contains(selection.count), !isSubmitting, !isSaving else { return }
        isSaving = true
        didFail = false
        Task {
            let succeeded = await onConfirm(selection)
            isSaving = false
            if succeeded { dismiss() } else { didFail = true }
        }
    }
}
