import SwiftUI

/// Routing lives in the shell, so this view stays presentational.
enum HomeRoute: Hashable {
    case search
    case library
    case createClub
    case updatePage
    case club(String)
}

/// The first screen after signing in. It answers two questions and nothing else: what
/// am I reading, and where is my club. Everything broader is a tab away.
struct HomeView: View {
    let userName: String
    let store: LibraryStore
    let onNavigate: (HomeRoute) -> Void

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(showsPattern: false) {
            // The name is the one word on the screen that is about *this* reader, so it
            // is the one word that gets the brand colour.
            (
                Text(copy.homeGreetingPrefix)
                    .foregroundStyle(BookclubColor.onSurface)
                    + Text(userName)
                    .foregroundStyle(BookclubColor.primary)
            )
            .bookclubText(.headlineLg)
            .fixedSize(horizontal: false, vertical: true)

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.homeReadingSection)

                if let reading = store.activeReading {
                    ReadingCard(reading: reading, copy: copy) {
                        onNavigate(.updatePage)
                    }
                } else {
                    BookclubEmptyState(
                        title: copy.homeNoReadingTitle,
                        message: copy.homeNoReadingBody,
                        glyph: "books.vertical.fill",
                        accent: .amber
                    ) {
                        Button(copy.addFirstBook) { onNavigate(.search) }
                            .buttonStyle(
                                BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                            )
                    }
                }
            }

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.homeClubSection)

                if let club = store.focusClub {
                    ClubPaceCard(club: club, copy: copy) {
                        onNavigate(.club(club.id))
                    }
                } else {
                    BookclubEmptyState(
                        title: copy.noClubsTitle,
                        message: copy.noClubsBody,
                        glyph: "person.2.fill",
                        accent: .clay
                    ) {
                        Button(copy.clubsCreateAction) { onNavigate(.createClub) }
                            .buttonStyle(
                                BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                            )
                    }
                }
            }
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}

// MARK: - Reading

/// The one card on Home that gets the full width and the big cover. Everything else on
/// the screen is sized to lose to it.
private struct ReadingCard: View {
    let reading: ActiveReading
    let copy: BookclubCopy
    let onUpdate: () -> Void

    /// Coloured from the book, so the card reads as belonging to this reading rather
    /// than to the app — one step off the cover's own pair, which sits on top of it.
    private var accent: BookclubAccent { BookclubAccent.behind(reading.book.title) }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg, fill: accent.fill) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: reading.book.title, url: reading.book.coverURL, size: .hero)

                    VStack(alignment: .leading, spacing: 4) {
                        Text(reading.book.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(reading.book.author)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(copy.homePagesLeft(reading.pagesLeft))
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .padding(.top, 2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                BookclubProgressBar(
                    fraction: reading.fraction,
                    label: copy.homePageOf(reading.currentPage, reading.pageCount)
                )

                Button(copy.homeUpdatePage, action: onUpdate)
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

// MARK: - Club

/// Home shows one club — the one you are behind on, if any. The list is the Clubs tab.
private struct ClubPaceCard: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            BookclubCard(padding: BookclubSpace.cardPadding) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    if let reading = club.reading {
                        BookclubCover(title: reading.book.title, url: reading.book.coverURL, size: .md)
                    } else {
                        BookclubCoverPlaceholder(size: .md)
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        Text(club.name)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(copy.clubMemberCount(club.memberCount))
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)

                        if let reading = club.reading {
                            Text(copy.clubTargetPage(reading.targetPage))
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .padding(.top, 2)

                            BookclubProgressBar(
                                fraction: reading.fraction,
                                label: reading.isOnPace
                                    ? copy.clubOnPace
                                    : copy.clubBehind(reading.targetPage - reading.readerPage),
                                showsPercent: false
                            )
                            .padding(.top, BookclubSpace.s1)
                        } else {
                            Text(copy.clubNoBookYet)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .padding(.top, 2)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(.plain)
    }
}
