import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubReadingSetupSheet: View {
    let clubID: String
    let book: APIClubBook
    let service: ClubService
    let bookSearchService: BookSearchService
    let store: LibraryStore
    let copy: BookclubCopy
    let canStartReading: Bool
    let allowsReadingImport: Bool
    let onStarted: (APIClubReading) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isSaving = false
    @State private var errorMessage: String?

    private var currentBook: LibraryBook? {
        store.books.first {
            $0.book.id == book.book.id ||
                ($0.book.externalId != nil && $0.book.externalId == book.book.externalId)
        }
    }

    /// Existing passes are eligible only when the Club permits imports. Keep the
    /// current pass and terminal history together, deduplicate by record identity,
    /// and sort by server activity so a reader can choose the exact pass to join.
    private var importRecords: [APIReadingRecord] {
        guard allowsReadingImport, let currentBook else { return [] }
        var seen = Set<String>()
        return ([currentBook.record].compactMap { $0 } + currentBook.history)
            .filter { [.reading, .paused, .completed].contains($0.status) }
            .filter { seen.insert($0.id).inserted }
            .sorted {
                (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                    > (APITimestamp.parse($1.updatedAt) ?? .distantPast)
            }
    }

    private func importStatusLabel(_ status: ReadingStatus) -> String {
        switch status {
        case .reading: copy.bookStatusReading
        case .paused: copy.bookStatusPaused
        case .completed: copy.clubReadingFinished
        case .abandoned, .unknown: copy.clubReadingUnavailable
        }
    }

    private func formattedImportDate(_ value: String) -> String {
        guard let date = APITimestamp.parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = copy.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                if !canStartReading {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }

                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: book.book.title, url: book.book.coverURL, size: .lg)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(book.book.title)
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)

                        Text(book.book.authorLine)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                Text(importRecords.isEmpty
                    ? copy.clubReadingSetupFreshSubtitle
                    : copy.clubReadingSetupImportSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                if canStartReading {
                    Button {
                        Task { await start(selection: .startNew, readingRecordID: nil) }
                    } label: {
                        Text(copy.clubStartFresh)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                    .disabled(isSaving)

                    if !importRecords.isEmpty {
                        Text(copy.sharedReadingImportTitle)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)

                        ForEach(importRecords) { record in
                            Button {
                                Task {
                                    await start(
                                        selection: .importExisting,
                                        readingRecordID: record.id
                                    )
                                }
                            } label: {
                                Label(
                                    copy.sharedReadingImportRecord(
                                        importStatusLabel(record.status),
                                        formattedImportDate(record.updatedAt)
                                    ),
                                    systemImage: "arrow.trianglehead.merge"
                                )
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                            .disabled(isSaving)
                        }
                    }
                }
            }
            .navigationTitle(copy.clubReadingSetupTitle)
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

    private func start(selection: ClubReadingSelection, readingRecordID: String?) async {
        guard canStartReading, !isSaving else { return }
        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            // Best-effort, deliberately. The reading POST is the request that matters;
            // this one only makes sure the book is in the reader's library first. It
            // fails when the library is stale and the reader already owns the book — and
            // reporting *that* meant the sheet blamed a book the reader already had,
            // while the reading was never even attempted. If the club reading genuinely
            // needs the user-book, the POST below fails on its own and says why.
            if currentBook == nil,
               selection == .startNew,
               let externalID = book.book.externalId,
               !externalID.isEmpty {
                do {
                    let userBook = try await bookSearchService.addToLibrary(
                        source: book.book.source,
                        externalId: externalID,
                        mutationID: UUID().uuidString
                    )
                    store.insert(userBook)
                } catch is CancellationError {
                    return
                } catch {}
            }

            let reading = try await service.createClubReading(
                clubID: clubID,
                clubBookID: book.id,
                selection: selection,
                readingRecordID: readingRecordID
            )
            onStarted(reading)
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubReadingSetupFailed
            )
        }
    }
}
