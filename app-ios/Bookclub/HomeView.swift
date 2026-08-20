import SwiftUI

/// Routing lives in the shell, so this view stays presentational.
enum HomeRoute: Hashable {
    case search
    case library(filter: LibraryFilter)
    case createClub
    case club(String)
}

/// The first screen after signing in. It answers two questions and nothing else: what
/// am I reading, and where is my club. Everything broader is a tab away.
struct HomeView: View {
    let userName: String
    let store: LibraryStore
    var namespace: Namespace.ID?
    let onNavigate: (HomeRoute) -> Void
    let onOpenBook: (String) -> Void

    @Environment(AppSettings.self) private var settings
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State private var isShowingFinishCelebration = false

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var hour: Int {
        Calendar.current.component(.hour, from: Date())
    }

    var body: some View {
        BookclubPage(showsPattern: false) {
            greeting
                .bookclubEntrance(0)

            ReadingStats(store: store, copy: copy) {
                onNavigate(.library(filter: .all))
            }
                .bookclubEntrance(1)

            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSectionHeader(title: copy.homeReadingSection)

                if let reading = store.activeReading {
                    ReadingCard(
                        reading: reading,
                        store: store,
                        copy: copy,
                        namespace: namespace,
                        onOpen: { onOpenBook(reading.id) },
                        onFinish: { isShowingFinishCelebration = true }
                    )
                } else {
                    BookclubEmptyState(
                        title: copy.homeNoReadingTitle,
                        message: copy.homeNoReadingBody,
                        glyph: "book.closed",
                        accent: .cobalt
                    ) {
                        Button(copy.addFirstBook) { onNavigate(.search) }
                            .buttonStyle(
                                BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                            )
                    }
                }
            }
            .bookclubEntrance(2)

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
                        glyph: "person.2",
                        accent: .lagoon
                    ) {
                        Button(copy.clubsCreateAction) { onNavigate(.createClub) }
                            .buttonStyle(
                                BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                            )
                    }
                }
            }
            .bookclubEntrance(3)
        }
        .overlay {
            if isShowingFinishCelebration {
                BookclubFinishCelebration(copy: copy) {
                    withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                        isShowingFinishCelebration = false
                    }
                }
                .transition(.opacity)
            }
        }
        .animation(
            reduceMotion ? nil : BookclubMotion.standard,
            value: isShowingFinishCelebration
        )
        .toolbar(.hidden, for: .navigationBar)
        .task { await store.loadIfNeeded() }
    }

    /// Two lines: the hour talks first, quietly, and the reader's own name is the
    /// headline. One name in cobalt is the whole masthead of this app.
    private var greeting: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(copy.homeGreeting(at: hour))
                .bookclubText(.bodyLg)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Text(userName)
                .bookclubText(.displayLg)
                .foregroundStyle(BookclubColor.primary)
                .lineLimit(2)
                .minimumScaleFactor(0.7)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

// MARK: - Reading

/// The book being read, kept short enough that the rest of Home fits under it.
///
/// It is two things stacked: the book, which opens it, and a mint strip along the
/// bottom carrying the dial. Splitting them is what keeps "open this book" and "I read
/// twelve more pages" from being the same tap.
///
/// The dial is the only place the page count is drawn. A bar above it saying the same
/// thing in a second shape was two answers to one question.
private struct ReadingCard: View {
    let reading: LibraryBook
    let store: LibraryStore
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onOpen: () -> Void
    let onFinish: () -> Void

    @Environment(BookclubToastCenter.self) private var toasts

    @State private var isEditingPage = false
    @State private var errorMessage: String?

    var body: some View {
        VStack(spacing: 0) {
            Button(action: onOpen) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    cover

                    VStack(alignment: .leading, spacing: 4) {
                        Text(reading.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(reading.author)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(BookclubSpace.cardPadding)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(BookclubColor.surfaceContainerLowest)
            }
            .buttonStyle(BookclubPressStyle())

            updateStrip

            if let errorMessage {
                Text(errorMessage)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.error)
                    .padding(.horizontal, BookclubSpace.cardPadding)
                    .padding(.bottom, BookclubSpace.stackSm)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(BookclubColor.tertiaryTint16)
            }
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level2)
        .sheet(isPresented: $isEditingPage) {
            BookPageSheet(entry: reading, copy: copy) { page, finish in
                await save(page: page, finishing: finish)
            }
            .presentationDetents([.height(420)])
            .presentationDragIndicator(.visible)
        }
    }

    private func save(page: Int, finishing: Bool) async {
        errorMessage = nil
        do {
            var updated = try await store.setPage(page, for: reading.id)
            if finishing, updated?.isFinished != true {
                updated = try await store.transition(id: reading.id, to: .complete)
            }
            if updated?.isFinished == true {
                onFinish()
            } else {
                toasts.show(copy.savedToast)
            }
        } catch {
            errorMessage = copy.bookUpdateFailed
        }
    }

    @ViewBuilder
    private var cover: some View {
        let art = BookclubCover(title: reading.title, url: reading.coverURL, size: .md)

        if let namespace {
            art.bookclubZoomSource(id: reading.id, in: namespace)
        } else {
            art
        }
    }

    /// Mint, because everything about a page count is reading progress. The dial is the
    /// tap; the sentence beside it is what the tap is for.
    private var updateStrip: some View {
        Button {
            isEditingPage = true
        } label: {
            HStack(spacing: BookclubSpace.gutter) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(reading.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(
                        reading.hasStarted
                            ? copy.homePageOf(reading.currentPage, reading.pageCount)
                            : copy.searchPageCount(reading.pageCount)
                    )
                    .bookclubText(.labelSm)
                    .monospacedDigit()
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                BookclubReadingDial(
                    page: reading.hasStarted ? reading.currentPage : nil,
                    pageCount: reading.pageCount,
                    diameter: 56,
                    label: copy.bookUpdatePrompt,
                    showsPercent: true
                )
            }
            .padding(.horizontal, BookclubSpace.cardPadding)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(BookclubColor.tertiaryTint16)
        }
        .buttonStyle(BookclubPressStyle())
    }
}

// MARK: - Stats

/// Four numbers the reader earned, above the book they are earning them in.
///
/// Every one of them is counted from the library already on this device. The API has no
/// aggregate stats, streaks or badges, so nothing here is invented to fill the row.
private struct ReadingStats: View {
    let store: LibraryStore
    let copy: BookclubCopy
    let onOpenLibrary: () -> Void

    private var onTheGo: Int {
        store.books.filter { $0.status == .reading || $0.status == .paused }.count
    }

    private var finished: Int {
        store.books.filter(\.isFinished).count
    }

    private var wantToRead: Int {
        store.books.filter { !$0.hasStarted }.count
    }

    private var pagesRead: Int {
        store.books.reduce(0) { $0 + max(0, $1.currentPage) }
    }

    var body: some View {
        Button(action: onOpenLibrary) {
            BookclubCard(padding: BookclubSpace.cardPadding) {
                HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                    tile(onTheGo, copy.homeStatsReading, ink: BookclubColor.onSurface)
                    tile(wantToRead, copy.homeStatsWantToRead, ink: BookclubColor.onSurface)
                    tile(finished, copy.homeStatsFinished, ink: BookclubColor.onSurface)
                    tile(pagesRead, copy.homeStatsPages, ink: BookclubColor.tertiary)
                }
                .frame(maxWidth: .infinity)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .animation(BookclubMotion.expressive, value: pagesRead)
    }

    private func tile(_ value: Int, _ label: String, ink: Color) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(value.formatted())
                .bookclubText(.headlineMd)
                .foregroundStyle(ink)
                .monospacedDigit()
                .contentTransition(.numericText(value: Double(value)))

            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }
}

// MARK: - Club

/// Home shows one club — the one you are behind on, if any. The list is the Clubs tab.
private struct ClubPaceCard: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let onOpen: () -> Void

    private var accent: BookclubAccent { BookclubAccent.forKey(club.name) }

    var body: some View {
        Button(action: onOpen) {
            BookclubCard(padding: 0) {
                VStack(spacing: 0) {
                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        Image(systemName: "person.3.fill")
                            .font(.system(size: 17, weight: .medium))
                            .foregroundStyle(accent.ink)
                            .frame(width: BookclubSpace.s6, height: BookclubSpace.s6)
                            .background(accent.fill)
                            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Text(copy.homeClubRoomLabel)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .tracking(1.1)

                            Text(club.name)
                                .bookclubText(.headlineMd)
                                .foregroundStyle(BookclubColor.onSurface)
                                .multilineTextAlignment(.leading)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)

                        Image(systemName: "arrow.up.right")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundStyle(BookclubColor.primary)
                            .padding(.top, BookclubSpace.s1)
                    }
                    .padding(BookclubSpace.cardPaddingLg)

                    HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                        if let reading = club.reading {
                            BookclubCover(title: reading.book.title, url: reading.book.coverURL, size: .md)
                        } else {
                            BookclubCoverPlaceholder(size: .md)
                        }

                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Text(copy.clubMemberCount(club.memberCount))
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)

                            if let reading = club.reading {
                                Text(reading.book.title)
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurface)
                                    .lineLimit(2)

                                Text(copy.homePageOf(reading.readerPage, reading.targetPage))
                                    .bookclubText(.labelSm)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .padding(.top, BookclubSpace.s1)

                                BookclubProgressBar(
                                    fraction: reading.fraction,
                                    label: reading.isOnPace
                                        ? copy.clubBookFinished
                                        : copy.clubPagesLeft(max(0, reading.targetPage - reading.readerPage)),
                                    showsPercent: false
                                )
                                .padding(.top, BookclubSpace.s1)
                            } else {
                                Text(copy.clubNoBookYet)
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .fixedSize(horizontal: false, vertical: true)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .padding(.horizontal, BookclubSpace.cardPaddingLg)
                    .padding(.bottom, BookclubSpace.cardPaddingLg)
                }
            }
        }
        .buttonStyle(BookclubPressStyle())
    }
}
