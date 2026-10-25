import SwiftUI

struct LibraryListRow: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpenBook: () -> Void
    var plannedYearBase = Calendar.current.component(.year, from: .now)
    var onSetPlannedYear: ((Int?) -> Void)?

    var body: some View {
        Button(action: onOpenBook) {
            HStack(alignment: .center, spacing: BookclubSpace.gutter) {
                cover

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(entry.title)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(2)
                        .multilineTextAlignment(.leading)

                    Text(entry.author)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(1)

                    listStatus
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.outline)
            }
            .padding(.horizontal, BookclubSpace.cardPaddingLg)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(minHeight: BookclubSpace.controlHeight)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .contextMenu {
            if let onSetPlannedYear {
                LibraryPlannedYearMenu(entry: entry, copy: copy, currentYear: plannedYearBase, onSelect: onSetPlannedYear)
            }
        }
    }

    @ViewBuilder
    private var cover: some View {
        let art = BookclubCover(
            title: entry.title,
            url: entry.coverURL,
            size: .sm
        )

        if let namespace {
            art.bookclubZoomSource(id: entry.id, in: namespace)
        } else {
            art
        }
    }

    /// A list row is read left to right, so its status has to hold its own line beside a
    /// 56pt cover. The two word states take the Badge — the one status mark this system
    /// has — and a reading book keeps the measurable mint track, because a fraction is a
    /// value and a badge cannot carry one. Tiles keep the inline mark instead: their
    /// footer is a fixed single line so a grid of covers stays aligned.
    @ViewBuilder
    private var listStatus: some View {
        LibraryStatusSlot {
            if entry.isFinished {
                BookclubStatusBadge(
                    label: copy.libraryFinishedBadge,
                    tone: .progress,
                    systemImage: "checkmark.circle.fill"
                )
            } else if entry.hasStarted {
                BookclubProgressBar(fraction: entry.fraction, showsPercent: false)
                    .frame(maxWidth: BookclubLibraryCardMetric.compactStatusMaxWidth)
            } else {
                BookclubStatusBadge(label: entry.userBook.plannedYear.map { copy.plannedYearBadge($0) } ?? copy.bookStatusWantToRead)
            }
        }
    }
}
