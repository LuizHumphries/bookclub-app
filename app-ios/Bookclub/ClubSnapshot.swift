import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


/// One club identity plus the bounded list summary. Built once by
/// `ClubService.fetchClubSummaries`; the detail screen loads its complete snapshot separately.
struct ClubSnapshot: Sendable {
    let club: APIClub
    let memberships: [APIClubMembership]
    let membershipPolicy: ClubMembershipPolicy?
    let clubBookPolicy: ClubBookPolicy?
    /// Epoch captured when the ClubBook collection request began. A response from
    /// before a confirmed mutation is fenced by that mutation's overlay; a response
    /// from the same or newer epoch may reconcile it, including an externally newer
    /// state.
    let clubBookLoadEpoch: UInt64?
    /// Monotonic identity of the collection load that produced this snapshot. A
    /// response from an older load is ignored even when it shares the same mutation
    /// epoch as a newer concurrent load.
    let clubBookLoadGeneration: UInt64?
    let books: [APIClubBook]
    let readings: [APIClubReading]

    init(
        club: APIClub,
        memberships: [APIClubMembership],
        membershipPolicy: ClubMembershipPolicy?,
        clubBookPolicy: ClubBookPolicy? = nil,
        clubBookLoadEpoch: UInt64? = nil,
        clubBookLoadGeneration: UInt64? = nil,
        books: [APIClubBook],
        readings: [APIClubReading]
    ) {
        self.club = club
        self.memberships = memberships
        self.membershipPolicy = membershipPolicy
        self.clubBookPolicy = clubBookPolicy
        self.clubBookLoadEpoch = clubBookLoadEpoch
        self.clubBookLoadGeneration = clubBookLoadGeneration
        self.books = books
        self.readings = readings
    }

    var activeMemberCount: Int {
        memberships.lazy.filter { $0.state == "active" }.count
    }

    /// Returns only the viewer's own active ClubReading for the ClubBook currently
    /// shown. Every predicate is deliberately fail-closed: the viewer projection,
    /// the membership state, the open Club state, and the nullable outcome all have
    /// to be known before a withdrawal control can exist.
    func viewerActiveReading(for clubBookID: String) -> APIClubReading? {
        guard club.state == .open,
              let viewerMembership = club.viewerMembership,
              ["owner", "admin", "member"].contains(viewerMembership.role),
              viewerMembership.state == "active" else {
            return nil
        }

        // The nested viewer projection and the roster are independent authority
        // projections. Withdrawal is safe only with exactly one roster row whose
        // known role agrees with the viewer projection and whose state is active;
        // neither projection may override a contradictory or unknown roster value.
        let rosterMemberships = memberships.filter { $0.id == viewerMembership.id }
        guard rosterMemberships.count == 1,
              let rosterMembership = rosterMemberships.first,
              ["owner", "admin", "member"].contains(rosterMembership.role),
              rosterMembership.role == viewerMembership.role,
              rosterMembership.state == "active" else { return nil }

        return readings.first {
            $0.clubBookId == clubBookID
                && $0.clubMembershipId == viewerMembership.id
                // `nil` is the only active state. `read`, `abandoned`, `withdrawn`,
                // and every unknown non-null value are terminal/non-actionable.
                && $0.outcome == nil && $0.isLifecycleActive
                && $0.typedOutcome == nil
        }
    }

    /// Replaces one ClubReading only when all three contract identities agree. A
    /// response for another member or another ClubBook must never alter this
    /// snapshot, even if the reading ID happens to collide with stale local data.
    func replacingClubReading(
        _ returned: APIClubReading,
        matching expected: APIClubReading
    ) -> ClubSnapshot? {
        guard returned.id == expected.id,
              returned.clubMembershipId == expected.clubMembershipId,
              returned.clubBookId == expected.clubBookId,
              let index = readings.firstIndex(where: {
                  $0.id == expected.id
                      && $0.clubMembershipId == expected.clubMembershipId
                      && $0.clubBookId == expected.clubBookId
              }) else {
            return nil
        }

        var updatedReadings = readings
        updatedReadings[index] = returned
        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: clubBookPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: books,
            readings: updatedReadings
        )
    }

    /// Installs a confirmed pending-selection response in the cached Club detail.
    /// The selection endpoint returns the complete ClubReading, while the following
    /// Club GET can still be eventually consistent. Keep the returned row visible
    /// immediately and allow a missing row in an older cache to be appended.
    func installingClubReading(
        _ returned: APIClubReading,
        matching expected: APIClubReading
    ) -> ClubSnapshot? {
        guard returned.id == expected.id,
              returned.clubMembershipId == expected.clubMembershipId,
              returned.clubBookId == expected.clubBookId else {
            return nil
        }

        var updatedReadings = readings
        if let index = updatedReadings.firstIndex(where: {
            $0.id == expected.id &&
                $0.clubMembershipId == expected.clubMembershipId &&
                $0.clubBookId == expected.clubBookId
        }) {
            updatedReadings[index] = returned
        } else {
            updatedReadings.append(returned)
        }

        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: clubBookPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: books,
            readings: updatedReadings
        )
    }

    /// Applies a confirmed ClubBook response without touching ClubReadings. The
    /// identities are checked before replacing so a response for another book or
    /// Club cannot overwrite a visible vault.
    func replacingClubBook(
        _ returned: APIClubBook,
        matching expectedID: String
    ) -> ClubSnapshot? {
        guard returned.id == expectedID,
              returned.clubId == club.id,
              let index = books.firstIndex(where: { $0.id == expectedID }) else {
            return nil
        }

        var updatedBooks = books
        let current = updatedBooks[index]
        updatedBooks[index] = returned
        let updatedPolicy: ClubBookPolicy?
        if current.state == returned.state {
            updatedPolicy = clubBookPolicy
        } else {
            let wasAvailable = current.state == "available"
            let isAvailable = returned.state == "available"
            updatedPolicy = wasAvailable == isAvailable
                ? clubBookPolicy
                : clubBookPolicy.map { policy in
                    guard let available = policy.availableClubBooks else { return policy }
                    let delta = isAvailable ? 1 : -1
                    return ClubBookPolicy(
                        maxAvailableClubBooks: policy.maxAvailableClubBooks,
                        availableClubBooks: max(0, available + delta)
                    )
                }
        }
        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: updatedPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: updatedBooks,
            readings: readings
        )
    }

    /// Installs a newly created ClubBook in the cached snapshot immediately. The POST
    /// response is authoritative for the new row, while the capacity projection stays
    /// locally coherent until the next collection response arrives.
    func insertingClubBook(_ returned: APIClubBook) -> ClubSnapshot? {
        guard returned.clubId == club.id,
              !books.contains(where: { $0.id == returned.id }) else {
            return nil
        }

        let updatedPolicy = clubBookPolicy.map { policy in
            guard returned.state == "available",
                  let available = policy.availableClubBooks else {
                return policy
            }

            let nextAvailable = available + 1
            return ClubBookPolicy(
                maxAvailableClubBooks: policy.maxAvailableClubBooks,
                availableClubBooks: policy.maxAvailableClubBooks
                    .map { min(nextAvailable, $0) }
                    ?? nextAvailable
            )
        }

        return ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: updatedPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: [returned] + books,
            readings: readings
        )
    }

    /// Removes only the ClubBook row after a confirmed 204. Personal library data
    /// is intentionally outside this snapshot and is therefore untouched.
    func removingClubBook(id: String) -> ClubSnapshot {
        ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: membershipPolicy,
            clubBookPolicy: clubBookPolicy,
            clubBookLoadEpoch: clubBookLoadEpoch,
            clubBookLoadGeneration: clubBookLoadGeneration,
            books: books.filter { $0.id != id },
            readings: readings
        )
    }

    /// The club book the viewer is reading right now, if any.
    var viewerReading: APIClubReading? {
        guard let membershipID = club.viewerMembership?.id else { return nil }
        return latestOpenReadingByMember[membershipID]
    }

    /// A member can have several unresolved club readings in the response while the
    /// server is moving them between books. Attribute that member to their latest open
    /// reading so the Home count matches the book rows in the club detail.
    private var latestOpenReadingByMember: [String: APIClubReading] {
        var latest: [String: APIClubReading] = [:]
        for reading in readings where reading.outcome == nil && reading.isLifecycleActive {
            let held = latest[reading.clubMembershipId]
            if held == nil || (reading.startedAt ?? "") > (held?.startedAt ?? "") {
                latest[reading.clubMembershipId] = reading
            }
        }
        return latest
    }

    var summary: ClubSummary {
        let reading = viewerReading
        let book = reading.flatMap { reading in books.first { $0.id == reading.clubBookId } }
        let activeReaderCount = book.map { book in
            max(1, latestOpenReadingByMember.values.filter { $0.clubBookId == book.id }.count)
        } ?? 1
        let viewerReadingBookIDs: Set<String>
        if let viewerMembershipID = club.viewerMembership?.id {
            viewerReadingBookIDs = Set(readings.lazy.compactMap { reading -> String? in
                guard reading.clubMembershipId == viewerMembershipID,
                      reading.lifecycle != "pending",
                      reading.outcome != "withdrawn" else {
                    return nil
                }
                return reading.clubBookId
            })
        } else {
            viewerReadingBookIDs = []
        }
        let bookConnections = books.map { clubBook in
            ClubBookConnection(
                bookID: clubBook.book.id,
                externalID: clubBook.book.externalId,
                hasViewerReading: viewerReadingBookIDs.contains(clubBook.id)
            )
        }

        return ClubSummary(
            apiClub: club,
            memberCount: activeMemberCount,
            reading: book.map {
                ClubReading(
                    book: BookSummary($0.book),
                    targetPage: $0.book.pageCount,
                    readerPage: reading?.trackedPages ?? 0,
                    readerCount: activeReaderCount
                )
            },
            bookCount: books.count,
            bookConnections: bookConnections
        )
    }
}

/// The result of one club-list request. The summaries are the projection shown in the
/// list; snapshots are the detail data that may be cached only after the caller has
/// validated that this request still belongs to the current LibraryStore generation.
struct ClubSummaryFetch: Sendable {
    let summaries: [ClubSummary]
    let snapshots: [String: ClubSnapshot]
}

enum ClubLateJoinPolicy: String, CaseIterable, Codable, Hashable, Identifiable, Sendable {
    case waitForNext = "wait_for_next"
    case joinCurrent = "join_current"
    var id: String { rawValue }
}
