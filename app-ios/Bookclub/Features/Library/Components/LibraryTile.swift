import SwiftUI

/// A card whose subject is the cover. Title and author live under it in a slot of fixed
/// height, so two tiles side by side line up whether one is called *It* and the other
/// *The Strange Case of Dr Jekyll and Mr Hyde*.
struct LibraryTile: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpen: () -> Void
    var plannedYearBase = Calendar.current.component(.year, from: .now)
    var onSetPlannedYear: ((Int?) -> Void)?

    var body: some View {
        Button(action: onOpen) {
            VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.contentGap) {
                cover

                LibraryMetadataSlot {
                    Text(entry.title)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                        .lineLimit(BookclubLibraryCardMetric.titleLineCount)
                        .multilineTextAlignment(.leading)
                } author: {
                    Text(entry.author)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(BookclubLibraryCardMetric.authorLineCount)
                }

                footer
            }
            .padding(BookclubLibraryCardMetric.cardInset)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(BookclubColor.surfaceContainerLowest)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
            .bookclubShadow(.level1)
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
            size: .md,
            fillsWidth: true
        )
        .padding(.horizontal, BookclubLibraryCardMetric.coverInlineInset)

        if let namespace {
            art.bookclubZoomSource(id: entry.id, in: namespace)
        } else {
            art
        }
    }

    /// One line, always present: a finished book says so, an open one shows the mint
    /// line it has filled, and a want-to-read book names the next action.
    @ViewBuilder
    private var footer: some View {
        LibraryStatusSlot {
            if entry.isFinished {
                HStack(spacing: BookclubSpace.inlineIconLabel) {
                    Image(systemName: "checkmark.circle.fill")
                        .bookclubIcon(BookclubIcon.xs)

                    Text(copy.libraryFinishedBadge)
                        .bookclubText(.labelSm)
                        .lineLimit(1)
                }
                .foregroundStyle(BookclubColor.tertiary)
            } else if entry.hasStarted {
                BookclubProgressBar(fraction: entry.fraction, showsPercent: false)
            } else {
                Text(entry.userBook.plannedYear.map { copy.plannedYearBadge($0) } ?? copy.bookStatusWantToRead)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(1)
            }
        }
    }
}
