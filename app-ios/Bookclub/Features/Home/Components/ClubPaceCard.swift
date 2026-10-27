import SwiftUI

/// Home shows one club — the one you are behind on, if any. The list is the Clubs tab.
struct ClubPaceCard: View {
    let club: ClubSummary
    let copy: BookclubCopy
    let onOpen: () -> Void
    let onRequestReopen: () -> Void

    private var content: HomeClubCardContent {
        .resolve(club)
    }

    private var displayName: String {
        club.visibleName(restrictedFallback: copy.clubRestrictedFallback)
    }

    var body: some View {
        BookclubCard(padding: 0) {
            VStack(spacing: 0) {
                header

                switch content {
                case let .closed(canReopen):
                    closedContent(canReopen: canReopen)
                case .reading:
                    readingContent
                case .noBook:
                    noBookContent
                }
            }
        }
    }

    private var header: some View {
        Button(action: onOpen) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                BookclubAvatar(name: displayName, id: club.avatarID, preset: club.avatarPreset, size: BookclubSpace.s6)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(displayName)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(copy.clubSummary(club.memberCount, club.bookCount))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    if !club.isRestricted, let description = club.description?.trimmingCharacters(
                        in: .whitespacesAndNewlines
                    ), !description.isEmpty {
                        Text(description)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.outline)
            }
            .padding(BookclubSpace.cardPaddingLg)
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
    }

    private var readingContent: some View {
        Button(action: onOpen) {
            if let reading = club.reading {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(
                        title: reading.book.title,
                        url: reading.book.coverURL,
                        size: .md
                    )

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(reading.book.title)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .lineLimit(2)
                            .fixedSize(horizontal: false, vertical: true)

                        Text(reading.book.author)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(1)

                        Spacer(minLength: 0)

                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Text(
                                reading.readerCount == 1
                                    ? copy.clubYouAreReading
                                    : copy.clubActiveReaderCount(reading.readerCount)
                            )
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)

                            BookclubProgressBar(
                                fraction: reading.fraction,
                                label: copy.homePageOf(reading.readerPage, reading.targetPage),
                                showsPercent: false
                            )
                        }
                    }
                    .frame(minHeight: BookclubCover.Size.md.height, alignment: .top)
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.bottom, BookclubSpace.cardPaddingLg)
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
            }
        }
        .buttonStyle(BookclubPressStyle())
    }

    private var noBookContent: some View {
        Button(action: onOpen) {
            Text(club.bookCount == 0 ? copy.clubNoBooksYet : copy.clubNoBookYet)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(.leading)
                .fixedSize(horizontal: false, vertical: true)
                .frame(
                    maxWidth: .infinity,
                    minHeight: BookclubSpace.tapTarget,
                    alignment: .leading
                )
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.bottom, BookclubSpace.cardPaddingLg)
                .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
    }

    @ViewBuilder
    private func closedContent(canReopen: Bool) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: "lock.fill")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(BookclubColor.primary)

                Text(copy.homeClubClosed)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .accessibilityElement(children: .combine)

            if canReopen {
                Button(action: onRequestReopen) {
                    Label(copy.clubReopenAction, systemImage: "lock.open")
                }
                .buttonStyle(
                    BookclubButtonStyle(variant: .solid, size: .md)
                )
            }
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.bottom, BookclubSpace.cardPaddingLg)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
