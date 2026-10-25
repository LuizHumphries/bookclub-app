import SwiftUI

/// Meta de leitura: one year's goal and the books behind it. The current and future
/// years can be edited; past years are read-only. Everything shown is a fact about the
/// year — there is no streak pressure, ranking or "behind" language here.
struct ReadingGoalView: View {
    let store: ReadingGoalStore
    let onOpenBook: (String) -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var isEditing = false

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
        .sheet(isPresented: $isEditing, onDismiss: { store.clearSaveFailure() }) {
            ReadingGoalEditorSheet(
                year: store.selectedYear,
                initialTarget: store.selectedView?.targetBooks,
                isSaving: store.isSaving,
                saveFailed: store.saveFailed,
                copy: copy,
                onSave: { save($0) },
                onRemove: { save(0) },
                onCancel: { isEditing = false }
            )
        }
    }

    @ViewBuilder
    private var content: some View {
        if let snapshot = store.selectedView {
            ReadingGoalSummaryCard(
                snapshot: snapshot,
                isEditable: store.isEditable(snapshot.year),
                copy: copy,
                onEdit: { isEditing = true }
            )

            ReadingGoalBookSection(
                title: copy.readingGoalReadIn(snapshot.year),
                emptyText: copy.readingGoalNoFinished(snapshot.year),
                items: snapshot.finishedBooks.items.map {
                    .init(id: $0.id, bookID: $0.userBookId, title: $0.title, coverURL: $0.coverURL)
                },
                hasNextPage: snapshot.finishedBooks.hasNextPage,
                isLoadingMore: store.loadingMoreYears.contains(snapshot.year),
                copy: copy,
                identifier: "reading-goal.finished",
                onOpen: onOpenBook,
                onShowMore: { Task { await store.loadMore(year: snapshot.year, list: .finished) } }
            )

            ReadingGoalBookSection(
                title: copy.readingGoalPlannedFor(snapshot.year),
                emptyText: copy.readingGoalNoPlanned(snapshot.year),
                items: snapshot.plannedBooks.items.map {
                    .init(id: $0.id, bookID: $0.userBookId, title: $0.title, coverURL: $0.coverURL)
                },
                hasNextPage: snapshot.plannedBooks.hasNextPage,
                isLoadingMore: store.loadingMoreYears.contains(snapshot.year),
                copy: copy,
                identifier: "reading-goal.planned",
                onOpen: onOpenBook,
                onShowMore: { Task { await store.loadMore(year: snapshot.year, list: .planned) } }
            )

            if snapshot.plannedAndFinished > 0 {
                Text(copy.readingGoalPlannedAndFinished(snapshot.plannedAndFinished, year: snapshot.year))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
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

    private func save(_ target: Int) {
        Task {
            if await store.save(targetBooks: target) {
                isEditing = false
            }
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
