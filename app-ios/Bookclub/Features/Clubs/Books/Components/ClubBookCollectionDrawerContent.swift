import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBookCollectionDrawerContent: View {
    let club: APIClub
    let books: [APIClubBook]
    let readings: [APIClubReading]
    let store: LibraryStore
    let copy: BookclubCopy
    let canStartReading: Bool
    let onOpenBook: (String) -> Void
    let onStartReading: (APIClubBook) -> Void
    let onResumeReading: (APIClubReading) -> Void

    @State private var selectedTab: ClubBookCollectionTab = .toRead
    @State private var viewMode: BookclubViewMode = .list

    private var orderedBooks: [APIClubBook] {
        books.sorted { left, right in
            bookRank(left) < bookRank(right)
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

    private var leadingBookID: String? {
        activeReaderCounts.max {
            $0.value == $1.value ? $0.key > $1.key : $0.value < $1.value
        }?.key
    }

    var body: some View {
        let ordered = orderedBooks
        let current = ordered.filter { $0.typedState != .pastRead }
        let past = ordered.filter { $0.typedState == .pastRead }
        let hasBothCategories = !current.isEmpty && !past.isEmpty
        let visibleTab = hasBothCategories
            ? selectedTab
            : (current.isEmpty ? .pastRead : .toRead)
        let visibleBooks = visibleTab == .pastRead ? past : current
        let counts = activeReaderCounts
        let leader = leadingBookID
        let statuses = viewerStatuses

        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            if books.isEmpty {
                // intentionally no CTA: this drawer only exposes the existing collection; Club detail owns Add book.
                BookclubEmptyState(
                    title: copy.clubNoBooksTitle,
                    message: copy.clubNoBooks,
                    glyph: "books.vertical",
                    accent: .cobalt
                ) { EmptyView() }
            } else {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    if hasBothCategories {
                        ClubBookCollectionTabs(selected: selectedTab, copy: copy) {
                            selectedTab = $0
                        }
                    }

                    HStack {
                        Spacer(minLength: 0)
                        BookclubViewModeToggle(
                            mode: $viewMode,
                            gridLabel: copy.libraryGridView,
                            listLabel: copy.libraryListView
                        )
                    }
                }

                if viewMode == .grid {
                    LazyVGrid(
                        columns: clubBookGridColumns,
                        alignment: .leading,
                        spacing: BookclubLibraryCardMetric.gridGap
                    ) {
                        ForEach(visibleBooks) { book in
                            bookRow(
                                book,
                                counts: counts,
                                leader: leader,
                                statuses: statuses
                            )
                        }
                    }
                } else {
                    VStack(spacing: BookclubSpace.gutter) {
                        ForEach(visibleBooks) { book in
                            bookRow(
                                book,
                                counts: counts,
                                leader: leader,
                                statuses: statuses
                            )
                        }
                    }
                }
            }
        }
    }

    private func bookRow(
        _ book: APIClubBook,
        counts: [String: Int],
        leader: String?,
        statuses: [String: ReadingStatus]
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
            layout: viewMode,
            onOpen: { onOpenBook(book.id) },
            onStartReading: onStartReading,
            onResumeReading: onResumeReading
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
}
