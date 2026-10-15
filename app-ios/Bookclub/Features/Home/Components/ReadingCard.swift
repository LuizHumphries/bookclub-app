import SwiftUI

/// The book being read, kept short enough that the rest of Home fits under it.
///
/// It is two things stacked: the book, which opens it, and a mint strip along the
/// bottom carrying the dial. Splitting them is what keeps "open this book" and "I read
/// twelve more pages" from being the same tap.
///
/// The dial is the only place the page count is drawn. A bar above it saying the same
/// thing in a second shape was two answers to one question.
struct ReadingCard: View {
    let reading: LibraryBook
    let store: LibraryStore
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpen: () -> Void
    let onFinish: (BookclubCompletionStats) -> Void

    @Environment(BookclubToastCenter.self) private var toasts

    @State private var isEditingPage = false
    @State private var errorMessage: String?

    var body: some View {
        VStack(spacing: 0) {
            Button(action: onOpen) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    cover

                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(reading.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(reading.author)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(BookclubSpace.cardPaddingLg)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(BookclubColor.surfaceContainerLowest)
            }
            .buttonStyle(BookclubPressStyle())

            updateStrip

            if let errorMessage {
                BookclubNotice(text: errorMessage, tone: .error)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level2)
        .sheet(isPresented: $isEditingPage) {
            BookPageSheet(entry: reading, copy: copy) { page, finish, readAt in
                await save(page: page, readAt: readAt, finishing: finish)
            }
            .bookclubSheet([.large])
        }
    }

    private func save(page: Int, readAt: PartialDate?, finishing: Bool) async -> Bool {
        errorMessage = nil
        do {
            var updated = try await store.setPage(page, readAt: readAt, for: reading.id)
            if finishing, updated?.isFinished != true {
                updated = try await store.transition(id: reading.id, to: .complete)
            }
            if let updated, updated.isFinished {
                onFinish(BookclubCompletionStats(entry: updated))
            } else {
                toasts.show(copy.savedToast)
            }
            return true
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.bookUpdateFailed)
            return false
        }
    }

    @ViewBuilder
    private var cover: some View {
        let art = BookclubCover(title: reading.title, url: reading.coverURL, size: .hero)

        if let namespace {
            art.bookclubZoomSource(id: reading.id, in: namespace)
        } else {
            art
        }
    }

    /// Mint, because everything about a page count is reading progress. The dial is the
    /// tap; the sentence beside it is what the tap is for.
    private var updateStrip: some View {
        let accent = BookclubAccent.forKey(reading.title)

        return Button {
            isEditingPage = true
        } label: {
            HStack(spacing: BookclubSpace.gutter) {
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(reading.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(accent.ink)
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(
                        reading.hasStarted
                            ? copy.homePageOf(reading.currentPage, reading.pageCount)
                            : copy.searchPageCount(reading.pageCount)
                    )
                    .bookclubText(.labelSm)
                    .monospacedDigit()
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                BookclubReadingDial(
                    page: reading.hasStarted ? reading.currentPage : nil,
                    pageCount: reading.pageCount,
                    diameter: BookclubSpace.readingDial,
                    label: copy.bookUpdatePrompt,
                    showsPercent: true
                )
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(accent.fill.opacity(BookclubColor.primaryTint16Opacity))
        }
        .buttonStyle(BookclubPressStyle())
    }
}

// MARK: - Stats

/// Four numbers the reader earned, above the book they are earning them in.
///
/// Every one of them is counted from the library already on this device. The API has no
/// aggregate stats, streaks or badges, so nothing here is invented to fill the row.
    /// Counted in one pass, through the same predicate the Library list filters with.
