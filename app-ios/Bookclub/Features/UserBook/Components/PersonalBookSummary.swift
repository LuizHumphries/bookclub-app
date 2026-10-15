import SwiftUI

/// Cover on the left; title, author, publisher, badges and the "more details" link on
/// the right. The cover and the badges are slots so the host keeps the zoom-transition
/// source and the status vocabulary.
struct PersonalBookSummary<Cover: View, Badges: View>: View {
    let title: String
    let author: String
    let publisher: String
    let detailsLabel: String
    let detailsRoute: AppRoute
    @ViewBuilder let cover: () -> Cover
    @ViewBuilder let badges: () -> Badges

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
            cover()

            VStack(alignment: .leading, spacing: 6) {
                Text(title)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)

                Text(author)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if !publisher.isEmpty {
                    Text(publisher)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .padding(.top, 2)
                        .fixedSize(horizontal: false, vertical: true)
                }

                // Three marks next to a large cover run out of room quickly — a
                // club's name can be as long as the book's. They wrap rather than
                // all three truncating to ellipses.
                ViewThatFits(in: .horizontal) {
                    HStack(spacing: BookclubSpace.s1) {
                        badges()
                    }

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        badges()
                    }
                }
                .padding(.top, BookclubSpace.s1)

                // Pinned to the cover's bottom edge: the spacer absorbs whatever
                // height the cover has over the text.
                Spacer(minLength: 0)

                NavigationLink(value: detailsRoute) {
                    HStack(spacing: BookclubSpace.micro) {
                        Text(detailsLabel)
                            .bookclubText(.labelBold)
                        Image(systemName: "chevron.right")
                            .bookclubIcon(BookclubIcon.sm)
                    }
                    .foregroundStyle(BookclubColor.primary)
                    .frame(minHeight: BookclubSpace.tapTarget, alignment: .bottomLeading)
                    .contentShape(Rectangle())
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityIdentifier("book.details.open")
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        }
    }
}
