import SwiftUI

/// Title and subtitle at the top of the create-club form.
struct ClubCreateHeader: View {
    let copy: BookclubCopy

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.clubCreateTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            Text(copy.clubCreateSubtitle)
                .bookclubText(.bodyLg)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}
