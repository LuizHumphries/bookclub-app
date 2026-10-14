import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBookRow: View {
    let club: APIClub
    let book: APIClubBook
    let readings: [APIClubReading]
    /// Where the reader's own reading record for this book stands, when they have one.
    let viewerStatus: ReadingStatus?
    let copy: BookclubCopy
    let canStartReading: Bool
    let activeReaderCount: Int
    let isMostRead: Bool
    var layout: BookclubViewMode = .list
    let onOpen: (() -> Void)?
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void

    /// What this reader has done with this book. Resolved once and passed down.
    ///
    /// It used to be two computed properties over a third — `activeReading` and
    /// `latestReading` both read `ownReadings`, which filtered *and sorted* every
    /// reading in the club. `body`, `statusLabel`, `cardContent` and `actionView`
    /// between them read those seven times per render, so one row re-sorted the club's
    /// readings seven times and a ten-book club seventy.
    private struct ViewerReadings {
        var active: APIClubReading?
        var latest: APIClubReading?
    }

    /// One pass, no sort, no allocation: "latest" only needs the maximum `startedAt`,
    /// and a reader has at most one open reading of a given book.
    private var viewerReadings: ViewerReadings {
        guard let membershipID = club.viewerMembership?.id else { return ViewerReadings() }

        var result = ViewerReadings()
        for reading in readings
        where reading.clubMembershipId == membershipID && reading.clubBookId == book.id {
            if reading.outcome == nil && reading.isLifecycleActive { result.active = reading }
            if result.latest == nil || (reading.startedAt ?? "") > (result.latest?.startedAt ?? "") {
                result.latest = reading
            }
        }
        return result
    }

    /// Five states, and the tone is what tells them apart. They were all drawn as bare
    /// `label-bold` in `primary`, so "Reading now" and "Not started" were the same
    /// colour at the same weight and the row said nothing at a glance. Mint is reading
    /// progress, the cobalt container is a finished book, and neither paused, started
    /// nor archived earns emphasis.
    ///
    /// An open club reading is not the same as a book the reader is turning pages in.
    /// Starting one club book pauses the reading records behind all the others while
    /// their club readings stay open, so "is it open" comes from the club and "is it
    /// moving" comes from the reader's own record. Paused takes the neutral tone, not
    /// mint: mint is progress, and a paused book is the absence of it.
    private func statusBadge(_ status: ClubBookParticipationPresentation.Status) -> BookclubStatusBadge {
        switch status {
        case .archived:
            return BookclubStatusBadge(label: copy.clubArchivedBook, tone: .neutral)
        case .pastRead:
            return BookclubStatusBadge(label: copy.clubReadingFinished, tone: .progress)
        case .unavailable:
            return BookclubStatusBadge(label: copy.clubBookStateUnavailable, tone: .neutral)
        case .pending:
            return BookclubStatusBadge(label: copy.sharedReadingPending, tone: .neutral)
        case .notStarted:
            return BookclubStatusBadge(label: copy.clubBookNotStarted, tone: .neutral)
        case .reading:
            return BookclubStatusBadge(label: copy.clubReadingNow, tone: .progress)
        case .paused:
            return BookclubStatusBadge(label: copy.clubReadingPaused, tone: .neutral)
        case .read:
            return BookclubStatusBadge(label: copy.clubReadingRead, tone: .primary)
        case .abandoned:
            return BookclubStatusBadge(label: copy.clubReadingAbandoned, tone: .neutral)
        case .withdrawn:
            return BookclubStatusBadge(label: copy.clubReadingWithdrawn, tone: .neutral)
        case .unknownOutcome:
            return BookclubStatusBadge(label: copy.clubReadingUnavailable, tone: .neutral)
        }
    }

    var body: some View {
        let viewer = viewerReadings
        let participation = ClubBookParticipationPresentation.resolve(
            bookState: book.typedState,
            activeReading: viewer.active,
            latestReading: viewer.latest,
            personalStatus: viewerStatus
        )
        let resumableReading = viewer.latest.flatMap { reading in
            reading.lifecycle == "suspended" && reading.outcome == nil ? reading : nil
        }

        // Every row opens, and every row opens the same screen: the club's side of this
        // book. It used to push the reader's *own* book screen, and only when they owned
        // the book — so a title nobody had added yet was a dead card, and a club book you
        // had finished sent you somewhere with nothing about the club on it.
        //
        // The vault carries a link back to the reader's own book screen, so nothing that
        // used to be reachable from here stopped being reachable; it is one tap further
        // on, behind the screen that is actually about the club.
        Group {
            if let onOpen {
                Button(action: onOpen) {
                    cardContent(participation, resumableReading: resumableReading)
                }
            } else {
                NavigationLink(value: AppRoute.clubBook(club: club.id, book: book.id)) {
                    cardContent(participation, resumableReading: resumableReading)
                }
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityHint(copy.clubVaultOpenHint)
    }

    @ViewBuilder
    private func inlineSignals(_ participation: ClubBookParticipationPresentation) -> some View {
        statusBadge(participation.status)

        if activeReaderCount > 0 {
            ClubBookSignal(
                text: copy.clubReadingNowCount(activeReaderCount),
                systemImage: "person.2",
                tint: BookclubColor.onSurfaceVariant
            )
        }
    }

    @ViewBuilder
    private func cardContent(
        _ participation: ClubBookParticipationPresentation,
        resumableReading: APIClubReading?
    ) -> some View {
        if layout == .grid {
            gridCardContent(participation, resumableReading: resumableReading)
        } else {
            listCardContent(participation, resumableReading: resumableReading)
        }
    }

    private func gridCardContent(
        _ participation: ClubBookParticipationPresentation,
        resumableReading: APIClubReading?
    ) -> some View {
        BookclubCard(
            padding: BookclubLibraryCardMetric.cardInset
        ) {
            VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.contentGap) {
                BookclubCover(
                    title: book.book.title,
                    url: book.book.coverURL,
                    size: .md,
                    fillsWidth: true
                )
                .padding(.horizontal, BookclubLibraryCardMetric.coverInlineInset)

                VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.metadataGap) {
                    Text(book.book.title)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(BookclubLibraryCardMetric.titleLineCount)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(book.book.authorLine)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(BookclubLibraryCardMetric.authorLineCount)
                }

                ViewThatFits(in: .horizontal) {
                    HStack(spacing: BookclubSpace.stackSm) { inlineSignals(participation) }

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        inlineSignals(participation)
                    }
                }

                if canStartReading, participation.action == .start {
                    Button {
                        onStartReading(book)
                    } label: {
                        Text(copy.clubStartReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }

                if canStartReading,
                   participation.action == .resume,
                   let resumableReading {
                    Button {
                        onResumeReading(resumableReading)
                    } label: {
                        Text(copy.clubResumeReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .overlay(alignment: .topTrailing) {
            if isMostRead {
                BookclubFlameMark(accessibilityLabel: copy.clubMostReaders)
                    .padding(BookclubLibraryCardMetric.cardInset)
            }
        }
    }

    private func listCardContent(
        _ participation: ClubBookParticipationPresentation,
        resumableReading: APIClubReading?
    ) -> some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: book.book.title, url: book.book.coverURL, size: .md)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(book.book.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(book.book.authorLine)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)

                        Spacer(minLength: 0)

                        // The activity row belongs to the cover's baseline, not to the
                        // title's last line. The spacer keeps a one-line title from
                        // leaving the badge stranded in the middle of the card.
                        ViewThatFits(in: .horizontal) {
                            HStack(spacing: BookclubSpace.stackSm) { inlineSignals(participation) }

                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                inlineSignals(participation)
                            }
                        }
                        .padding(.top, BookclubSpace.s1)
                    }
                    .frame(minHeight: BookclubCover.Size.md.height, alignment: .top)
                    .frame(maxWidth: .infinity, alignment: .leading)

                    // The fire is the single status signal for this book, so keep it in the
                    // card's corner.
                    if isMostRead {
                        BookclubFlameMark(accessibilityLabel: copy.clubMostReaders)
                    }
                }

                if canStartReading, participation.action == .start {
                    // Ghost, not filled. A solid cobalt block on every unread book turned
                    // the list into a column of buttons with the books behind them, and the
                    // `book.closed` glyph next to the words "Start reading" was decoration
                    // repeating the label — `foundations.md`: an icon earns its place by
                    // saying something the words do not.
                    Button {
                        onStartReading(book)
                    } label: {
                        Text(copy.clubStartReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }

                if canStartReading,
                   participation.action == .resume,
                   let resumableReading {
                    Button {
                        onResumeReading(resumableReading)
                    } label: {
                        Text(copy.clubResumeReading)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
