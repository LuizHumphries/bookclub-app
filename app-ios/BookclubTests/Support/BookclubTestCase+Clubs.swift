import Foundation
import XCTest
@testable import Bookclub

extension BookclubTestCase {
    func makeMembership(role: String, state: String) -> APIClubMembership {
        APIClubMembership(
            id: "membership",
            role: role,
            state: state,
            joinedAt: nil,
            blockedAt: nil,
            createdAt: "2026-01-01T00:00:00Z",
            updatedAt: "2026-01-01T00:00:00Z",
            user: nil,
            availableActions: nil
        )
    }

    func notice(for failure: ClubInvitationRevokeFailure) -> ClubInvitationsNotice? {
        switch failure {
        case .notFound: .notFound
        case .expired: .expired
        case .alreadyRevoked: .alreadyRevoked
        case .alreadyAccepted: .alreadyAccepted
        case .conflict: .conflict
        default: nil
        }
    }

    func makeSharedReadingRound(
        id: String = contractFixtureUUID(10),
        clubID: String = contractFixtureUUID(1),
        bookID: String = contractFixtureUUID(2),
        state: SharedReadingRoundState = .active,
        startsAt: String = "2026-09-01T18:00:00Z",
        readings: [APIClubReading] = []
    ) -> APISharedReadingRound {
        APISharedReadingRound(
            id: id,
            clubId: clubID,
            clubBookId: bookID,
            state: state,
            startsAt: startsAt,
            deadlineAt: "2026-10-01T18:00:00Z",
            durationDays: 30,
            lateJoinPolicySnapshot: "join_current",
            startedAt: state == .active ? startsAt : nil,
            finalizedAt: nil,
            readings: readings
        )
    }

    func makeSharedReadingPoll(
        id: String = contractFixtureUUID(20),
        clubID: String = contractFixtureUUID(1),
        firstBookID: String = contractFixtureUUID(2),
        secondBookID: String = contractFixtureUUID(3)
    ) -> APISharedReadingPoll {
        APISharedReadingPoll(
            id: id,
            clubId: clubID,
            state: .open,
            selectedClubBookId: nil,
            options: [
                APISharedReadingPollOption(clubBookId: firstBookID, voteCount: 1),
                APISharedReadingPollOption(clubBookId: secondBookID, voteCount: 0)
            ],
            totalVotes: 1,
            viewerVoteClubBookId: firstBookID,
            createdAt: "2026-09-01T18:00:00Z",
            closedAt: nil
        )
    }

    func makeTestClub(
        id: String = contractFixtureUUID(1),
        state: ClubState = .open,
        viewerMembership: APIClubMembership? = nil,
        availableActions: [ClubAction] = []
    ) -> APIClub {
        APIClub(
            id: id,
            name: "Thursday readers",
            description: nil,
            avatarPreset: nil,
            state: state,
            closedAt: nil,
            createdAt: nil,
            updatedAt: nil,
            viewerMembership: viewerMembership,
            availableActions: availableActions
        )
    }

    func makeLifecycleTestClub(
        id: String = contractFixtureUUID(1),
        state: ClubState = .open,
        viewerMembership: APIClubMembership? = nil,
        availableActions: [ClubAction] = []
    ) -> APIClub {
        makeTestClub(
            id: id,
            state: state,
            viewerMembership: viewerMembership ?? makeTestMembership(role: "owner"),
            availableActions: availableActions
        )
    }

    func makeTestMembership(
        id: String = contractFixtureUUID(3),
        role: String,
        state: String = "active",
        availableActions: [MembershipAction]? = nil
    ) -> APIClubMembership {
        APIClubMembership(
            id: id,
            role: role,
            state: state,
            joinedAt: nil,
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: nil,
            availableActions: availableActions
        )
    }

    static func clubBookJSON(id: String, clubID: String) -> Data {
        Data(#"{"id":"\#(id)","clubId":"\#(clubID)","state":"available","registeredAt":"2026-08-24T00:00:00Z","archivedAt":null,"createdAt":"2026-08-24T00:00:00Z","updatedAt":"2026-08-24T00:00:00Z","book":{"id":"\#(id)","source":"google_books","externalId":"external-\#(id)","title":"A club book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"isbn10":null,"isbn13":null,"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null,"createdAt":"2026-08-24T00:00:00Z","updatedAt":"2026-08-24T00:00:00Z"}}"#.utf8)
    }

    func makeTestClubBook(
        id: String = contractFixtureUUID(20),
        state: String
    ) -> APIClubBook {
        APIClubBook(
            id: id,
            clubId: contractFixtureUUID(1),
            state: state,
            registeredAt: "2026-08-24T00:00:00Z",
            archivedAt: state == "archived" ? "2026-08-24T01:00:00Z" : nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            book: APIBook(
                id: id,
                source: "google_books",
                externalId: "external-\(id)",
                title: "A club book",
                subtitle: nil,
                description: nil,
                authors: ["An author"],
                pageCount: 100,
                publisher: "Publisher",
                publishedDate: nil,
                mainCategory: nil,
                categories: [],
                coverImageUrl: nil,
                language: "en",
                averageRating: nil,
                ratingsCount: nil
            )
        )
    }

    func makeClubReading(
        id: String = contractFixtureUUID(10),
        membershipID: String = contractFixtureUUID(3),
        bookID: String = contractFixtureUUID(20),
        outcome: String?,
        startedAt: String = "2026-08-24T00:00:00Z",
        lifecycle: String? = nil
    ) -> APIClubReading {
        APIClubReading(
            id: id,
            clubMembershipId: membershipID,
            clubBookId: bookID,
            trackedPages: 24,
            outcome: outcome,
            startedAt: startedAt,
            resolvedAt: outcome == nil ? nil : "2026-08-24T01:00:00Z",
            lifecycle: lifecycle
        )
    }

    func makeOwnershipMembership(
        id: String,
        role: String = "member",
        state: String = "active",
        availableActions: [MembershipAction]? = [.transferOwnership]
    ) -> APIClubMembership {
        APIClubMembership(
            id: id,
            role: role,
            state: state,
            joinedAt: "2026-08-24T00:00:00Z",
            blockedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            user: APIClubUser(id: "user-\(id)", name: "Reader \(id)", avatarPreset: nil),
            availableActions: availableActions
        )
    }

    func makeOwnershipSnapshot(
        club: APIClub,
        memberships: [APIClubMembership]
    ) -> ClubSnapshot {
        ClubSnapshot(
            club: club,
            memberships: memberships,
            membershipPolicy: nil,
            books: [],
            readings: []
        )
    }

    func makeOwnershipPreview(
        candidateID: String,
        eligible: Bool = true,
        rejectionReason: OwnershipTransferRejectionReason? = nil
    ) -> OwnershipTransferPreview {
        OwnershipTransferPreview(
            candidateMembershipID: candidateID,
            eligible: eligible,
            rejectionReason: rejectionReason,
            policy: OwnershipTransferPolicy(
                maxOpenOwnedClubs: 3,
                openOwnedClubs: 1,
                openOwnedClubsAfterTransfer: 0
            )
        )
    }
}
