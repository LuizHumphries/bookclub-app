import SwiftUI
struct ClubBookLimitExplanation: View {
    let copy: BookclubCopy
    var maxAvailableClubBooks: Int? = nil
    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
            Text(copy.clubBookLimitTitle).bookclubText(.headlineMd).foregroundStyle(BookclubColor.onSurface)
            Text(maxAvailableClubBooks.map { copy.clubBookLimitBody(maxAvailableClubBooks: $0) } ?? copy.clubBookLimitBody)
                .bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurfaceVariant)
            Text(copy.clubBookLimitTiming).bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurfaceVariant)
        }.frame(maxWidth: .infinity, alignment: .leading)
    }
}
