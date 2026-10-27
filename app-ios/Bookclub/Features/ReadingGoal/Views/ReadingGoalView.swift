import SwiftUI

/// Meta de leitura: one year's goal and the books behind it. The current and future
/// years can be edited; past years are read-only. Everything shown is a fact about the
/// year — there is no streak pressure, ranking or "behind" language here.
struct ReadingGoalView: View {
    let store: ReadingGoalStore
    let library: LibraryStore
    let searchModel: SearchViewModel
    let onOpenBook: (String) -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var isChoosingBooks = false
    @State private var isSearchingBooks = false

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var body: some View {
        BookclubPage(flow: .page, backdrop: .achievements) {
            header

            ReadingGoalYearSwitcher(
                year: store.selectedYear,
                isCurrent: store.selectedYear == store.currentYear,
                canShowPrevious: store.canShowPreviousYear,
                canShowNext: store.canShowNextYear,
                copy: copy,
                onPrevious: { Task { await store.showPreviousYear() } },
                onNext: { Task { await store.showNextYear() } }
            )

            content
        }
        .toolbar(.hidden, for: .navigationBar)
        .task { await store.refresh() }
        .refreshable { await store.refresh() }
        .sheet(isPresented: $isChoosingBooks, onDismiss: { store.clearSaveFailure() }) {
            if let snapshot = store.selectedView {
                ReadingGoalBooksSheet(
                    books: library.books, selectedIDs: Set((snapshot.goalBooks ?? []).map(\.userBookId)),
                    isLoading: library.isInitialLoad || library.isLoading, loadFailed: library.loadFailed,
                    onRetry: { Task { await library.reload() } },
                    isSaving: store.isSaving, saveFailed: store.saveFailed, copy: copy,
                    onSave: { ids in Task { if await store.save(targetBooks: ids.count, selectedBookIds: ids) { isChoosingBooks = false } } },
                    onCancel: { isChoosingBooks = false }
                )
            }
        }
        .sheet(isPresented: $isSearchingBooks, onDismiss: { store.clearSaveFailure() }) {
            ReadingGoalSearchSheet(sourceModel: searchModel, library: library, goal: store, year: store.selectedYear, copy: copy)
        }
    }

    @ViewBuilder
    private var content: some View {
        if let snapshot = store.selectedView {
            ReadingGoalSummaryCard(
                snapshot: snapshot,
                isEditable: store.isEditable(snapshot.year),
                copy: copy,
                onEdit: { isChoosingBooks = true }
            )

            if store.isEditable(snapshot.year) {
                Button(copy.readingGoalAddBook) { isSearchingBooks = true }
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                    .accessibilityIdentifier("reading-goal.add-book")
            }

            if snapshot.hasGoal {
                ReadingGoalBookSection(
                    books: snapshot.goalBooks ?? [], copy: copy, onOpen: onOpenBook
                )
            }
        } else if store.selectedFailed {
            BookclubEmptyState(
                title: copy.readingGoalTitle,
                message: copy.readingGoalFailedBody,
                glyph: "arrow.clockwise",
                tone: .neutral
            ) {
                Button(copy.retryAction) { Task { await store.retry() } }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
            }
        } else {
            BookclubCard(padding: BookclubSpace.s2) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSkeletonLine(.headlineSm)
                    BookclubSkeletonLine(.labelSm, width: 150)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .bookclubSkeleton(label: copy.readingGoalLoading)
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Button { dismiss() } label: {
                Image(systemName: "arrow.left")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(BookclubColor.primaryFixed, in: Circle())
            }
            .accessibilityLabel(copy.backAction)

            Text(copy.readingGoalTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.primary)
                .accessibilityAddTraits(.isHeader)
        }
    }
}
