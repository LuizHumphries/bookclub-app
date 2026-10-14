import SwiftUI

struct LibraryQueryEmptyState: View {
    let copy: BookclubCopy
    let onClearFilters: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    Image(systemName: "line.3.horizontal.decrease.circle")
                        .bookclubIcon(BookclubIcon.lg)
                        .foregroundStyle(BookclubAccent.cobalt.ink)
                        .frame(
                            width: BookclubSpace.controlHeightSm,
                            height: BookclubSpace.controlHeightSm + BookclubSpace.s1
                        )
                        .background(BookclubAccent.cobalt.fill)
                        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(copy.libraryQueryEmptyTitle)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(copy.libraryQueryEmptyBody)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }

                Button(action: onClearFilters) {
                    Label(copy.libraryQueryClearFilters, systemImage: "line.3.horizontal.decrease.circle")
                }
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
