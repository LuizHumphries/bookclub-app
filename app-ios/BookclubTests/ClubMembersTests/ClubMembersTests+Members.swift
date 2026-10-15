import Foundation
import XCTest
@testable import Bookclub

extension ClubMembersTests {
    func testMemberChangeIsPublishedToTheSharedClubSnapshot() throws {
        let service = ClubService(client: try makeAuthService().apiClient)
        let owner = makeTestMembership(role: "owner")
        let member = makeTestMembership(id: contractFixtureUUID(4), role: "member")
        let club = makeTestClub(viewerMembership: owner)
        _ = service.store(ClubSnapshot(
            club: club,
            memberships: [owner, member],
            membershipPolicy: ClubMembershipPolicy(maxMembershipsPerClub: 10, totalMemberships: 2),
            books: [],
            readings: []
        ))

        let blocked = makeTestMembership(id: member.id, role: "member", state: "blocked")
        service.applyMemberChange(clubID: club.id, membershipID: member.id, updated: blocked)
        XCTAssertEqual(service.snapshot(for: club.id)?.memberships.last?.state, "blocked")
        XCTAssertEqual(service.snapshot(for: club.id)?.membershipPolicy?.totalMemberships, 2)

        service.applyMemberChange(clubID: club.id, membershipID: member.id, updated: nil)
        XCTAssertEqual(service.snapshot(for: club.id)?.memberships.map(\.id), [owner.id])
        XCTAssertEqual(service.snapshot(for: club.id)?.membershipPolicy?.totalMemberships, 1)
    }

    func testAcceptedMemberChangeSurvivesStaleRosterUntilARosterAgrees() throws {
        let service = ClubService(client: try makeAuthService().apiClient)
        let owner = makeTestMembership(role: "owner")
        let member = makeTestMembership(id: contractFixtureUUID(4), role: "member")
        let club = makeTestClub(viewerMembership: owner)
        func roster(_ members: [APIClubMembership]) -> ClubSnapshot {
            ClubSnapshot(
                club: club,
                memberships: members,
                membershipPolicy: ClubMembershipPolicy(maxMembershipsPerClub: 10, totalMemberships: members.count),
                books: [],
                readings: []
            )
        }
        _ = service.store(roster([owner, member]))

        let promoted = makeTestMembership(id: member.id, role: "admin")
        service.applyMemberChange(clubID: club.id, membershipID: member.id, updated: promoted)
        let stale = service.store(roster([owner, member]))
        XCTAssertEqual(stale.memberships.last?.role, "admin")

        _ = service.store(roster([owner, promoted]))
        let external = service.store(roster([owner, member]))
        XCTAssertEqual(external.memberships.last?.role, "member")

        service.applyMemberChange(clubID: club.id, membershipID: member.id, updated: nil)
        let staleRemoval = service.store(roster([owner, member]))
        XCTAssertEqual(staleRemoval.memberships.map(\.id), [owner.id])
        XCTAssertEqual(staleRemoval.membershipPolicy?.totalMemberships, 1)

        let agreed = service.store(roster([owner]))
        XCTAssertEqual(agreed.memberships.map(\.id), [owner.id])
        XCTAssertEqual(service.store(roster([owner, member])).memberships.count, 2)
    }

    func testMemberCountChangeUpdatesTheClubsListSummary() {
        let store = LibraryStore(clubs: [
            ClubSummary(id: "c1", name: "A", memberCount: 5, isOwner: true, reading: nil, bookCount: 3),
            ClubSummary(id: "c2", name: "B", memberCount: 2, isOwner: false, reading: nil)
        ])
        store.updateClubMemberCount(id: "c1", count: 4)
        XCTAssertEqual(store.clubs.map(\.memberCount), [4, 2])
        XCTAssertEqual(store.clubs.first?.bookCount, 3)
        XCTAssertEqual(store.clubs.first?.isOwner, true)
    }

    func testMembersRefreshNotFoundIsTerminalAndForgetsTheClub() throws {
        XCTAssertTrue(ClubMemberChange.isClubGone(
            APIClientError.http(status: 404, code: .known("NOT_FOUND"), message: "gone")
        ))
        XCTAssertFalse(ClubMemberChange.isClubGone(
            APIClientError.http(status: 500, code: .known("INTERNAL_ERROR"), message: "boom")
        ))

        let service = ClubService(client: try makeAuthService().apiClient)
        let owner = makeTestMembership(role: "owner")
        let club = makeTestClub(viewerMembership: owner)
        _ = service.store(ClubSnapshot(
            club: club, memberships: [owner], membershipPolicy: nil, books: [], readings: []
        ))
        service.forgetSnapshot(for: club.id)
        XCTAssertNil(service.snapshot(for: club.id))
    }

    func testMembersRouteIsRemovedWhenItsClubDeparts() {
        var navigation = AppShellNavigationState(
            selectedTab: .clubs,
            path: [.club("a"), .clubMembers("a")]
        )

        navigation.markClubDeparted("a")

        XCTAssertTrue(navigation.path.isEmpty)
    }

    func testMemberChangeToastNamesTheActionThatHappened() {
        let copy = BookclubCopy(language: .englishUS)
        let member = makeMembership(role: "member", state: "active")

        XCTAssertEqual(
            ClubMemberChange.toast(from: member, to: makeMembership(role: "admin", state: "active"), copy: copy),
            copy.clubMemberPromotedToast
        )
        XCTAssertEqual(
            ClubMemberChange.toast(from: member, to: makeMembership(role: "member", state: "blocked"), copy: copy),
            copy.clubMemberBlockedToast
        )
        XCTAssertEqual(ClubMemberChange.toast(from: member, to: nil, copy: copy), copy.clubMemberRemovedToast)
        XCTAssertNil(ClubMemberChange.toast(from: member, to: member, copy: copy))
    }
}
