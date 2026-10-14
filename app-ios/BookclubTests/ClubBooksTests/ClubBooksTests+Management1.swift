import Foundation
import XCTest
@testable import Bookclub

extension ClubBooksTests {
    func testClubBookManagementCapabilityRequiresMatchingActiveOwnerOrAdminAndOpenClub() {
        let available = makeTestClubBook(state: "available")
        let owner = makeTestMembership(role: "owner")
        let admin = makeTestMembership(role: "admin")
        let member = makeTestMembership(role: "member")

        XCTAssertTrue(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: owner),
                memberships: [owner]
            )
        )
        XCTAssertTrue(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: admin),
                memberships: [admin]
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: member),
                memberships: [member]
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(state: .closed, viewerMembership: owner),
                memberships: [owner]
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: owner),
                memberships: []
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: owner),
                memberships: [makeTestMembership(role: "owner", state: "blocked")]
            )
        )

        let contradictoryRole = APIClubMembership(
            id: owner.id,
            role: "admin",
            state: "active",
            joinedAt: nil,
            blockedAt: nil,
            createdAt: owner.createdAt,
            updatedAt: owner.updatedAt,
            user: nil,
            availableActions: nil
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canManage(
                club: makeTestClub(viewerMembership: owner),
                memberships: [contradictoryRole]
            )
        )
        XCTAssertFalse(
            ClubBookManagementCapability.canArchive(
                book: makeTestClubBook(state: "future_state"),
                snapshot: ClubSnapshot(
                    club: makeTestClub(viewerMembership: owner),
                    memberships: [owner],
                    membershipPolicy: nil,
                    books: [available],
                    readings: []
                )
            )
        )
    }

    func testArchivePreservesClubReadingsAndUsesOneMutationIDOnAmbiguousRetry() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let archived = makeTestClubBook(id: book.id, state: "archived")
        let reading = makeClubReading(bookID: book.id, outcome: nil)
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: [reading]
        )
        let archivedSnapshot = snapshot.replacingClubBook(archived, matching: book.id)!
        var attempts = 0
        var mutationIDs: [String] = []

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, mutationID in
                attempts += 1
                mutationIDs.append(mutationID)
                if attempts == 1 { throw URLError(.timedOut) }
                return archived
            },
            unarchive: { _, _, _ in archived },
            delete: { _, _, _ in },
            refresh: { archivedSnapshot },
            idProvider: { "archive-retry-id" }
        )

        XCTAssertTrue(coordinator.requestArchiveConfirmation())
        await coordinator.confirm()
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .mutation)
        await coordinator.retry()

        XCTAssertEqual(mutationIDs, ["archive-retry-id", "archive-retry-id"])
        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.snapshot.books.first?.typedState, .archived)
        XCTAssertEqual(coordinator.snapshot.readings, [reading])
    }

    func testAcceptedArchiveRefreshRetryCompletesMutationAfterFreshSnapshot() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let archived = makeTestClubBook(id: book.id, state: "archived")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: []
        )
        let archivedSnapshot = snapshot.replacingClubBook(archived, matching: book.id)!
        var refreshCount = 0
        var archiveCount = 0
        var events: [ClubBookManagementEvent] = []

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in
                archiveCount += 1
                return archived
            },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return archivedSnapshot
            },
            announce: { events.append($0) },
            idProvider: { "archive-refresh-id" }
        )

        XCTAssertTrue(coordinator.requestArchiveConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.retryTarget, .refresh)

        await coordinator.retry()

        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.completionEvent, .archived)
        XCTAssertNil(coordinator.failure)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertNil(coordinator.intent)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertEqual(coordinator.currentBook?.typedState, .archived)
        XCTAssertEqual(archiveCount, 1)
        XCTAssertEqual(events, [.refreshFailed, .archived])
    }

    func testAcceptedUnarchiveRefreshRetryCompletesMutationAfterFreshSnapshot() async {
        let owner = makeTestMembership(role: "owner")
        let archived = makeTestClubBook(state: "archived")
        let available = makeTestClubBook(id: archived.id, state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [archived],
            readings: []
        )
        let availableSnapshot = snapshot.replacingClubBook(available, matching: archived.id)!
        var refreshCount = 0
        var unarchiveCount = 0
        var events: [ClubBookManagementEvent] = []

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: archived.id,
            archive: { _, _, _ in archived },
            unarchive: { _, _, _ in
                unarchiveCount += 1
                return available
            },
            delete: { _, _, _ in },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return availableSnapshot
            },
            announce: { events.append($0) },
            idProvider: { "unarchive-refresh-id" }
        )

        XCTAssertTrue(coordinator.requestMakeAvailable())
        XCTAssertFalse(coordinator.canDismiss)
        await coordinator.executePending()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.retryTarget, .refresh)
        XCTAssertFalse(coordinator.canDismiss)

        await coordinator.retry()

        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.completionEvent, .unarchived)
        XCTAssertNil(coordinator.failure)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertNil(coordinator.intent)
        XCTAssertNil(coordinator.pendingMutationID)
        XCTAssertTrue(coordinator.canDismiss)
        XCTAssertEqual(coordinator.currentBook?.typedState, .available)
        XCTAssertEqual(unarchiveCount, 1)
        XCTAssertEqual(events, [.refreshFailed, .unarchived])
    }

    func testCancellingClubBookConfirmationMakesNoRequest() {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: []
        )
        var requests = 0
        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in requests += 1; return book },
            unarchive: { _, _, _ in requests += 1; return book },
            delete: { _, _, _ in requests += 1 },
            refresh: { snapshot },
            idProvider: { "cancel-id" }
        )

        XCTAssertTrue(coordinator.requestArchiveConfirmation())
        coordinator.cancel()
        XCTAssertEqual(requests, 0)
        XCTAssertEqual(coordinator.phase, .idle)
    }

    func testNewClubBookActionGetsADifferentMutationID() async {
        let owner = makeTestMembership(role: "owner")
        let available = makeTestClubBook(state: "available")
        let archived = makeTestClubBook(id: available.id, state: "archived")
        let availableSnapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [available],
            readings: []
        )
        let archivedSnapshot = availableSnapshot.replacingClubBook(archived, matching: available.id)!
        var ids: [String] = []

        let archiveCoordinator = ClubBookManagementCoordinator(
            snapshot: availableSnapshot,
            clubBookID: available.id,
            archive: { _, _, id in ids.append(id); return archived },
            unarchive: { _, _, id in ids.append(id); return available },
            delete: { _, _, _ in },
            refresh: { archivedSnapshot },
            idProvider: { "archive-new-id" }
        )
        XCTAssertTrue(archiveCoordinator.requestArchiveConfirmation())
        await archiveCoordinator.confirm()

        let unarchiveCoordinator = ClubBookManagementCoordinator(
            snapshot: archivedSnapshot,
            clubBookID: available.id,
            archive: { _, _, id in ids.append(id); return archived },
            unarchive: { _, _, id in ids.append(id); return available },
            delete: { _, _, _ in },
            refresh: { availableSnapshot },
            idProvider: { "unarchive-new-id" }
        )
        await unarchiveCoordinator.makeAvailable()

        XCTAssertEqual(ids, ["archive-new-id", "unarchive-new-id"])
    }

    func testClubBookMutationRejectsAResponseForAnotherIdentity() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let other = makeTestClubBook(id: contractFixtureUUID(21), state: "archived")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: []
        )
        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in other },
            unarchive: { _, _, _ in other },
            delete: { _, _, _ in },
            refresh: { snapshot },
            idProvider: { "identity-id" }
        )

        XCTAssertTrue(coordinator.requestArchiveConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.failure, .responseMismatch)
        XCTAssertEqual(coordinator.currentBook?.id, book.id)
        XCTAssertEqual(coordinator.currentBook?.typedState, .available)
    }

    func testClubBookDeleteRemovesOnlyAfter204AndLeavesPersonalDataUntouched() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let reading = makeClubReading(bookID: book.id, outcome: "withdrawn")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: [reading]
        )
        let personal = makeLibraryEntry(id: "personal-book", status: .reading)
        var deleteCompleted = false
        var removeCalled = false

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in book },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in deleteCompleted = true },
            refresh: { snapshot.removingClubBook(id: book.id) },
            removeBook: {
                XCTAssertTrue(deleteCompleted)
                removeCalled = true
            },
            idProvider: { "delete-id" }
        )

        XCTAssertTrue(coordinator.requestDeleteConfirmation())
        await coordinator.confirm()

        XCTAssertTrue(removeCalled)
        XCTAssertTrue(coordinator.snapshot.books.isEmpty)
        XCTAssertEqual(coordinator.snapshot.readings, [reading])
        XCTAssertEqual(personal.userBook.id, "personal-book")
        XCTAssertEqual(personal.record?.status, .reading)
    }
}
