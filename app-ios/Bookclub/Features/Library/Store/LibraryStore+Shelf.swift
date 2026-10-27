import Foundation

extension LibraryStore {
    /// The book Home offers to continue: the one most recently touched that is still
    /// open. If there is no active pass, a want-to-read book keeps the section useful
    /// instead of showing an empty state while the shelf already has a next book.
    var activeReading: LibraryBook? {
        homeReadings.first
    }

    /// The books Home pages through. Keep one live status group together so the counter
    /// describes one kind of current work: all `reading` records when present, otherwise
    /// all paused records, otherwise the existing single next-book fallback.
    var homeReadings: [LibraryBook] {
        let reading = books.filter { $0.status == .reading }
        if !reading.isEmpty { return reading }

        let paused = books.filter { $0.status == .paused }
        if !paused.isEmpty { return paused }

        return books.first(where: \.isWantToRead).map { [$0] } ?? []
    }

    /// The club whose book the reader is behind on, else the first one. Home shows one
    /// club, not a list — the list is the Clubs tab.
    var focusClub: ClubSummary? {
        homeClubs.first
    }

    /// Home keeps the currently behind Club first, then pages through every remaining
    /// Club in the server-provided order. The Clubs tab remains the full collection.
    var homeClubs: [ClubSummary] {
        guard let focus = clubs.first(where: { $0.reading?.isOnPace == false }) ?? clubs.first
        else { return [] }
        return [focus] + clubs.filter { $0.id != focus.id }
    }

    /// Reading now means the record says `reading`. It used to mean "started and not
    /// finished", which put a paused book and an abandoned one in the same list as the
    /// book the reader is actually holding — and the server now pauses records on its
    /// own, whenever a club reading starts on another book, so that list would fill up
    /// with books nobody had touched. An unknown status stays here rather than falling
    /// out of every filter but All: a status this build has never heard of is more
    /// likely to be a live one than a spent one.
    func entries(for filter: LibraryFilter) -> [LibraryBook] {
        entries(for: filter, query: LibraryQuery())
    }

    func entries(
        for filter: LibraryFilter,
        query: LibraryQuery,
        calendar: Calendar = .current
    ) -> [LibraryBook] {
        query.applying(to: books, filter: filter, calendar: calendar)
    }

    /// The first useful view of the library. Prefer live work, then want-to-read, paused,
    /// and finished records; an entirely empty shelf resolves to All so its whole-library
    /// empty state remains honest and does not imply an empty Reading filter.
    var preferredLibraryFilter: LibraryFilter {
        for candidate in [LibraryFilter.reading, .wantToRead, .paused, .finished, .all]
        where !entries(for: candidate).isEmpty {
            return candidate
        }
        return .all
    }

    func book(id: String) -> LibraryBook? {
        books.first { $0.id == id }
    }

    /// The Club connection shown on a personal book screen.
    ///
    /// A Club summary's focus reading is only one book, so it cannot be used as the
    /// eligibility test here. A pending ClubReading is also not a personal connection:
    /// it is the server-owned handoff waiting for `start_new` or `import_existing`.
    /// Only the summary's actual viewer-reading projection can put the Club tape on a
    /// personal book screen.
    func connectedClub(for entry: LibraryBook) -> ClubSummary? {
        for club in clubs {
            guard let connection = club.bookConnections.first(where: {
                $0.matches(entry.book)
            }) else {
                continue
            }

            if connection.hasViewerReading {
                return club
            }
        }

        return nil
    }

    /// Resolves the currently eligible ClubBooks for one catalogue edition. A
    /// list summary can tell us which Clubs contain the edition, but only the
    /// detail snapshot carries the concrete ClubBook ID and active/available
    /// states needed for an audience mutation.
    func annotationAudienceOptions(for book: APIBook) async -> [ClubBookAudienceOption] {
        guard let clubService else { return [] }

        var options: [ClubBookAudienceOption] = []
        for summary in clubs where !summary.isRestricted {
            guard summary.bookConnections.contains(where: { $0.matches(book) }) else {
                continue
            }

            guard let snapshot = try? await clubService.fetchSnapshot(for: summary.id),
                  !snapshot.club.isRestricted,
                  snapshot.club.state == .open,
                  snapshot.club.viewerMembership?.state == "active",
                  let clubBook = snapshot.books.first(where: {
                      $0.book.id == book.id ||
                          ($0.book.source == book.source &&
                              $0.book.externalId?.isEmpty == false &&
                              $0.book.externalId == book.externalId)
                  }),
                  clubBook.typedState == .available else {
                continue
            }

            options.append(
                ClubBookAudienceOption(
                    clubID: summary.id,
                    clubName: summary.name,
                    clubBookID: clubBook.id,
                    bookID: clubBook.book.id
                )
            )
        }
        return options.sorted {
            $0.clubName.localizedCaseInsensitiveCompare($1.clubName) == .orderedAscending
        }
    }

    /// PageReaction composer eligibility keeps load failures distinct from a successful empty
    /// result. The legacy note picker intentionally fails closed to an array; reaction creation
    /// needs a retry affordance so it never hides Personalized after an unavailable Club request.
    func pageReactionAudienceOptions(for book: APIBook) async throws -> [ClubBookAudienceOption] {
        guard let clubService else { return [] }
        var options: [ClubBookAudienceOption] = []
        for summary in clubs where !summary.isRestricted {
            guard summary.bookConnections.contains(where: { $0.matches(book) }) else { continue }
            let snapshot = try await clubService.fetchSnapshot(for: summary.id)
            guard !snapshot.club.isRestricted,
                  snapshot.club.state == .open,
                  snapshot.club.viewerMembership?.state == "active" else { continue }
            guard let clubBook = snapshot.books.first(where: {
                $0.book.id == book.id ||
                    ($0.book.source == book.source &&
                        $0.book.externalId?.isEmpty == false &&
                        $0.book.externalId == book.externalId)
            }), clubBook.typedState == .available else { continue }
            options.append(
                ClubBookAudienceOption(
                    clubID: summary.id,
                    clubName: summary.name,
                    clubBookID: clubBook.id,
                    bookID: clubBook.book.id
                )
            )
        }
        return options.sorted {
            $0.clubName.localizedCaseInsensitiveCompare($1.clubName) == .orderedAscending
        }
    }

    /// The latest personal-mutation refresh revision for one Club. Views retain the
    /// value they last applied so a later mutation cannot disappear inside one global
    /// observation update.
    func clubDataRefreshRevision(for clubID: String) -> UInt64 {
        clubDataRefreshRevisions[clubID] ?? 0
    }

    /// Whether the latest targeted Club detail refresh failed. The confirmed personal
    /// mutation and any previous valid Club snapshot remain usable in that case.
    func clubDataRefreshFailed(for clubID: String) -> Bool {
        clubDataRefreshFailureStates[clubID] ?? false
    }

    // MARK: Loading
}
