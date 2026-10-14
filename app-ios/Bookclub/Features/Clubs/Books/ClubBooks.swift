import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBooks: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let store: LibraryStore
    let copy: BookclubCopy
    let canStartReading: Bool
    let canAddBook: Bool
    let onOpenBook: (String) -> Void
    let onAddBook: () -> Void
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void

    @Binding var isShowingBookDrawer: Bool
    @State private var pendingOpenBookID: String?
    @State private var pendingStartBook: APIClubBook?
    @State private var pendingResumeReading: APIClubReading?

    /// The reader's own status for each club book, keyed by club book id.
    ///
    /// The club readings endpoint cannot answer this and is not meant to: it reports
    /// `outcome`, which stays null for as long as a reading is open, and the server
    /// presents club progress "without private ReadingRecord data". But starting a club
    /// reading pauses the *reading records* behind the reader's other open club readings
    /// — their `outcome` is untouched — so every other club book arrived here
    /// indistinguishable from the one actually being read, and a club with four books
    /// claimed the reader was reading all four.
    ///
    /// The fact lives in the reader's own records, which the library already holds. Two
    /// dictionaries and one pass: matching by catalogue id, or by external id for a book
    /// the shelf picked up from search rather than from the club. Resolved here rather
    /// than per row, because the per-row version scanned the whole library once per book.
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
            } else if let external = book.book.externalId, let status = byExternalID[external] {
                result[book.id] = status
            }
        }
        return result
    }

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
        }
    }

    var body: some View {
        // Counted once per render. `activeReaderCounts` used to be a computed
        // property read once per row *and* once by `leadingBookID`, and each read
        // built a fresh grouping dictionary over every reading in the club — so a
        // ten-book club built twenty dictionaries per pass.
        let counts = activeReaderCounts
        let leader = leadingBookID(in: counts)
        let statuses = viewerStatuses
        let ordered = orderedBooks
        let current = ordered.filter { $0.typedState != .pastRead }
        let past = ordered.filter { $0.typedState == .pastRead }

        Group {
            if current.isEmpty {
                if past.isEmpty {
                    if canAddBook {
                        BookclubEmptyState(
                            title: copy.clubNoBooksTitle,
                            message: copy.clubNoBooks,
                            glyph: "books.vertical",
                            accent: .cobalt
                        ) {
                            Button(copy.clubAddBookAction, action: onAddBook)
                                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                        }
                    } else {
                        // intentionally no CTA: read-only Club members cannot add a book.
                        BookclubEmptyState(
                            title: copy.clubNoBooksTitle,
                            message: copy.clubNoBooks,
                            glyph: "books.vertical",
                            accent: .cobalt
                        ) { EmptyView() }
                    }
                }
            } else {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubAddBookMode)

                    switch ClubBookCollectionPresentation.resolve(bookCount: current.count) {
                    case .empty:
                        EmptyView()

                    case .single:
                        if let book = current.first {
                            bookRow(
                                book,
                                counts: counts,
                                leader: leader,
                                statuses: statuses,
                                onOpen: nil,
                                onStart: onStartReading,
                                onResume: onResumeReading
                            )
                        }

                    case .deck:
                        Button {
                            isShowingBookDrawer = true
                        } label: {
                            ClubBookDeckCard(
                                books: current,
                                totalBookCount: current.count,
                                copy: copy
                            )
                        }
                        .buttonStyle(BookclubPressStyle())
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(copy.clubAddBookMode)
                        .accessibilityValue(copy.clubBookCount(current.count))
                        .accessibilityHint(copy.clubBookDrawerOpenHint)
                    }
                }
            }

            if !past.isEmpty {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubPastReadsTitle, count: past.count)
                    ForEach(past) { book in
                        bookRow(
                            book,
                            counts: counts,
                            leader: leader,
                            statuses: statuses,
                            onOpen: { onOpenBook(book.id) },
                            onStart: onStartReading,
                            onResume: onResumeReading
                        )
                    }
                }
            }
        }
        .onChange(of: club.id) { _, _ in
            isShowingBookDrawer = false
            pendingOpenBookID = nil
            pendingStartBook = nil
            pendingResumeReading = nil
        }
        .sheet(isPresented: $isShowingBookDrawer, onDismiss: completePendingDrawerAction) {
            ClubBooksDrawer(title: copy.clubBooksTitle, closeLabel: copy.closeAction) {
                ClubBookCollectionDrawerContent(
                    club: club,
                    books: books,
                    readings: readings,
                    store: store,
                    copy: copy,
                    canStartReading: canStartReading,
                    onOpenBook: { bookID in
                        pendingOpenBookID = bookID
                        isShowingBookDrawer = false
                    },
                    onStartReading: { book in
                        pendingStartBook = book
                        isShowingBookDrawer = false
                    },
                    onResumeReading: { reading in
                        pendingResumeReading = reading
                        isShowingBookDrawer = false
                    }
                )
            }
        }
    }

    private func completePendingDrawerAction() {
        if let reading = pendingResumeReading {
            pendingResumeReading = nil
            onResumeReading(reading)
            return
        }

        if let book = pendingStartBook {
            pendingStartBook = nil
            onStartReading(book)
            return
        }

        guard let bookID = pendingOpenBookID else { return }
        pendingOpenBookID = nil
        onOpenBook(bookID)
    }

    private func bookRow(
        _ book: APIClubBook,
        counts: [String: Int],
        leader: String?,
        statuses: [String: ReadingStatus],
        onOpen: (() -> Void)?,
        onStart: @escaping (APIClubBook) -> Void,
        onResume: @escaping (APIClubReading) -> Void
    ) -> some View {
        ClubBookRow(
            club: club,
            book: book,
            readings: readings,
            viewerStatus: statuses[book.id],
            copy: copy,
            canStartReading: canStartReading,
            activeReaderCount: counts[book.id] ?? 0,
            isMostRead: leader == book.id,
            onOpen: onOpen,
            onStartReading: onStart,
            onResumeReading: onResume
        )
    }

    private func bookRank(_ book: APIClubBook) -> Int {
        switch book.typedState {
        case .available: return 0
        case .archived: return 2
        case .pastRead: return 3
        case .unknown: return 1
        }
    }

    /// A member counts once, on the book they are actually on.
    ///
    /// This used to add up every open reading, so a member who had ever started three
    /// books was three readers and every book in the club claimed readers — while the
    /// stats strip directly above counted *people* and reported a smaller number. Two
    /// answers to the same question, 200pt apart. A club member reads one book at a
    /// time, so each member is attributed to their most recently started open reading
    /// and to nothing else; the per-book counts now sum to the strip.
    private var activeReaderCounts: [String: Int] {
        var counts: [String: Int] = [:]
        for reading in latestOpenClubReadingsByMembership(readings).values {
            counts[reading.clubBookId, default: 0] += 1
        }
        return counts
    }

    /// Ties break on the book id so the fire mark does not hop between two books
    /// between launches.
    private func leadingBookID(in counts: [String: Int]) -> String? {
        counts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
        }?.key
    }
}
