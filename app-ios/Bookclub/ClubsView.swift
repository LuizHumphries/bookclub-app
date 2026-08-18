import SwiftUI

/// Clubs the reader belongs to.
///
/// You get in by starting a club or by opening an invite link someone sent you — the
/// link opens the app on its own, so there is nothing to type here. There is no
/// directory and no public search, and this screen never offers one.
struct ClubsView: View {
    let store: LibraryStore
    let onNavigate: (HomeRoute) -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(showsPattern: false) {
            Text(copy.clubsTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            if store.clubs.isEmpty {
                BookclubEmptyState(
                    title: copy.noClubsTitle,
                    message: copy.noClubsBody,
                    glyph: "person.2.fill",
                    accent: .clay
                ) {
                    Button(copy.clubsCreateAction) { onNavigate(.createClub) }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                }
            } else {
                VStack(spacing: BookclubSpace.gutter) {
                    ForEach(store.clubs) { club in
                        ClubRow(club: club, copy: copy) { onNavigate(.club(club.id)) }
                    }
                }

                Button(copy.clubsCreateAction) { onNavigate(.createClub) }
                    .buttonStyle(
                        BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                    )
                    .padding(.top, BookclubSpace.s1)
            }
        }
    }
}

private struct ClubRow: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            BookclubCard(padding: BookclubSpace.cardPadding) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    if let reading = club.reading {
                        BookclubCover(title: reading.book.title, url: reading.book.coverURL, size: .sm)
                    } else {
                        BookclubCoverPlaceholder(size: .sm)
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        Text(club.name)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(
                            club.isOwner
                                ? "\(copy.clubMemberCount(club.memberCount)) · \(copy.clubOwnerBadge)"
                                : copy.clubMemberCount(club.memberCount)
                        )
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                        if let reading = club.reading {
                            Text(reading.book.title)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .lineLimit(1)
                                .padding(.top, 2)
                        } else {
                            Text(copy.clubNoBookYet)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .padding(.top, 2)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    Image(systemName: "chevron.right")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(BookclubColor.outline)
                        .padding(.top, 4)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(.plain)
    }
}
