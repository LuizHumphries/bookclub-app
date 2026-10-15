import Foundation
import XCTest
@testable import Bookclub

extension ClubBooksTests {
    func testClubBookDeleteKeepsRemovalAndDismissalUntilRefreshAndLibraryReloadSucceed() async {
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
        let removedSnapshot = snapshot.removingClubBook(id: book.id)
        var refreshCount = 0
        var reloadCount = 0
        var removeCount = 0
        var installedSnapshots = 0

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in book },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in },
            refresh: {
                refreshCount += 1
                if refreshCount == 1 { throw URLError(.timedOut) }
                return removedSnapshot
            },
            installSnapshot: { _ in installedSnapshots += 1 },
            removeBook: { removeCount += 1 },
            reloadLibrary: {
                reloadCount += 1
                return reloadCount > 1
            },
            idProvider: { "delete-refresh-id" }
        )

        XCTAssertTrue(coordinator.requestDeleteConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.retryTarget, .refresh)
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(removeCount, 0)
        XCTAssertEqual(installedSnapshots, 0)

        XCTAssertFalse(coordinator.cancel())
        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.retryTarget, .refresh)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(removeCount, 0)

        await coordinator.retry()

        XCTAssertEqual(coordinator.phase, .retryableFailure)
        XCTAssertEqual(coordinator.failure, .refresh)
        XCTAssertEqual(coordinator.retryTarget, .refresh)
        XCTAssertTrue(coordinator.requiresExplicitResolution)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(removeCount, 0)
        XCTAssertEqual(installedSnapshots, 0)

        await coordinator.retry()

        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.completionEvent, .deleted)
        XCTAssertNil(coordinator.failure)
        XCTAssertEqual(coordinator.retryTarget, .none)
        XCTAssertEqual(refreshCount, 3)
        XCTAssertEqual(reloadCount, 2)
        XCTAssertEqual(removeCount, 1)
        XCTAssertEqual(installedSnapshots, 1)
        XCTAssertTrue(coordinator.snapshot.books.isEmpty)
    }

    func testClubBookInUseKeepsBookAndOffersArchiveWithoutWithdrawalCopy() async {
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let snapshot = ClubSnapshot(
            club: makeTestClub(viewerMembership: owner),
            memberships: [owner],
            membershipPolicy: nil,
            books: [book],
            readings: [makeClubReading(bookID: book.id, outcome: "withdrawn")]
        )
        var archiveCalls = 0
        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: book.id,
            archive: { _, _, _ in
                archiveCalls += 1
                return self.makeTestClubBook(id: book.id, state: "archived")
            },
            unarchive: { _, _, _ in book },
            delete: { _, _, _ in
                throw APIClientError.http(
                    status: 409,
                    code: APIErrorCode(rawValue: "CLUB_BOOK_IN_USE"),
                    message: "in use"
                )
            },
            refresh: { snapshot },
            idProvider: { "delete-in-use-id" }
        )

        XCTAssertTrue(coordinator.requestDeleteConfirmation())
        await coordinator.confirm()

        XCTAssertEqual(coordinator.failure, .inUse)
        XCTAssertEqual(coordinator.currentBook?.id, book.id)
        XCTAssertTrue(coordinator.canOfferArchiveAlternative)
        XCTAssertTrue(coordinator.requestArchiveAlternative())
        XCTAssertEqual(coordinator.intent, .archive)
        XCTAssertEqual(archiveCalls, 0)

        let copy = BookclubCopy(language: .englishUS)
        XCTAssertFalse(copy.clubBookInUseBody.localizedCaseInsensitiveContains("withdraw"))
    }

    func testClubBookCapacityCopyUsesReturnedPolicyValues() {
        let copy = BookclubCopy(language: .englishUS)
        let policy = ClubBookPolicy(maxAvailableClubBooks: 9, availableClubBooks: 2)
        let message = copy.clubBookManagementFailure(.limitReached, policy: policy)

        XCTAssertTrue(message.contains("2"))
        XCTAssertTrue(message.contains("9"))
    }

    func testClubBookAddConflictUsesExplicitFullMessage() {
        let copy = BookclubCopy(language: .englishUS)
        let full = APIClientError.http(
            status: 409,
            code: .known("CLUB_BOOK_LIMIT_REACHED"),
            message: "The Club has reached its available Book limit."
        )
        let otherConflict = APIClientError.http(
            status: 409,
            code: .known("IDEMPOTENCY_KEY_REUSED"),
            message: "Mutation key was already used."
        )

        XCTAssertEqual(clubBookAddErrorMessage(for: full, copy: copy), copy.clubBookFull)
        XCTAssertEqual(clubBookAddErrorMessage(for: otherConflict, copy: copy), copy.apiErrorRequestAlreadyUsed)
    }

    func testClubCreateLimitAndOtherFailuresUseLocalizedCodeCopy() {
        let english = BookclubCopy(language: .englishUS)
        let portuguese = BookclubCopy(language: .portugueseBR)
        let limit = APIClientError.http(
            status: 422,
            code: .known("USER_CLUB_LIMIT_REACHED"),
            message: "Club limit reached."
        )
        let otherFailure = APIClientError.http(
            status: 500,
            code: .known("INTERNAL_SERVER_ERROR"),
            message: "Try again later."
        )

        XCTAssertEqual(
            clubCreateErrorMessage(for: limit, copy: english),
            "You have reached your club limit."
        )
        XCTAssertEqual(
            clubCreateErrorMessage(for: limit, copy: portuguese),
            "Você atingiu o limite de clubes."
        )
        XCTAssertEqual(clubCreateErrorMessage(for: otherFailure, copy: english), english.apiErrorInternal)
    }

    func testClubsTabCreateAndEnterActionsUseFreeLimitAtTwoMemberships() {
        func club(_ id: String, owner: Bool, state: ClubState = .open) -> ClubSummary {
            ClubSummary(id: id, name: id, memberCount: 1, isOwner: owner, reading: nil, state: state)
        }
        XCTAssertFalse(isClubCreationBlockedByFreeLimit(clubs: []))
        XCTAssertFalse(isClubEntryBlockedByFreeLimit(clubs: []))
        XCTAssertFalse(isClubCreationBlockedByFreeLimit(clubs: [club("a", owner: true)]))
        XCTAssertFalse(isClubEntryBlockedByFreeLimit(clubs: [club("a", owner: false)]))
        // Two total Memberships block both actions, owned or joined.
        let joinedTwo = [club("a", owner: false), club("b", owner: false)]
        XCTAssertTrue(isClubCreationBlockedByFreeLimit(clubs: joinedTwo))
        XCTAssertTrue(isClubEntryBlockedByFreeLimit(clubs: joinedTwo))
        // A Closed owned Club frees an open-owned place but still holds a Membership.
        let ownedClosedPlusJoined = [club("a", owner: true, state: .closed), club("b", owner: false)]
        XCTAssertTrue(isClubCreationBlockedByFreeLimit(clubs: ownedClosedPlusJoined))
        XCTAssertTrue(isClubEntryBlockedByFreeLimit(clubs: ownedClosedPlusJoined))
        XCTAssertTrue(isClubCreationBlockedByFreeLimit(clubs: joinedTwo + [club("c", owner: false)]))
    }

    func testClubBookServiceEpochFenceKeepsPreMutationLoadsAndLetsPostMutationDetailWin() throws {
        let service = ClubService(client: try makeAuthService().apiClient)
        let owner = makeTestMembership(role: "owner")
        let book = makeTestClubBook(state: "available")
        let archived = makeTestClubBook(id: book.id, state: "archived")
        let reading = makeClubReading(bookID: book.id, outcome: nil)
        let club = makeTestClub(viewerMembership: owner)

        func snapshot(
            books: [APIClubBook],
            epoch: UInt64,
            generation: UInt64? = nil
        ) -> ClubSnapshot {
            ClubSnapshot(
                club: club,
                memberships: [owner],
                membershipPolicy: nil,
                clubBookLoadEpoch: epoch,
                clubBookLoadGeneration: generation,
                books: books,
                readings: [reading]
            )
        }

        _ = service.store(snapshot(books: [book], epoch: 0))
        let preMutationEpoch = service.clubBookLoadEpoch(for: club.id)
        _ = try XCTUnwrap(service.adoptReturnedClubBook(archived, clubID: club.id))

        let fenced = service.store(snapshot(books: [book], epoch: preMutationEpoch))
        XCTAssertEqual(fenced.books.first?.typedState, .archived)

        let postMutationEpoch = service.clubBookLoadEpoch(for: club.id)
        let olderPostMutationLoad = service.beginClubBookCollectionLoad(for: club.id)
        let newerPostMutationLoad = service.beginClubBookCollectionLoad(for: club.id)
        let postMutation = service.store(
            snapshot(
                books: [book],
                epoch: postMutationEpoch,
                generation: newerPostMutationLoad
            )
        )
        _ = service.store(
            snapshot(
                books: [archived],
                epoch: postMutationEpoch,
                generation: olderPostMutationLoad
            )
        )
        XCTAssertEqual(postMutation.books.first?.typedState, .available)
        XCTAssertEqual(service.snapshot(for: club.id)?.books.first?.typedState, .available)
        let detailProjection = ClubDetailProjection()
        detailProjection.apply(postMutation)
        XCTAssertEqual(detailProjection.books.first?.typedState, .available)
        XCTAssertEqual(detailProjection.readings, [reading])

        let preDeleteLoad = service.beginClubBookCollectionLoad(for: club.id)
        let preDeleteEpoch = service.clubBookLoadEpoch(for: club.id)
        _ = service.adoptDeletedClubBook(clubID: club.id, clubBookID: book.id)
        XCTAssertTrue(
            service.store(
                snapshot(
                    books: [book],
                    epoch: preDeleteEpoch,
                    generation: preDeleteLoad
                )
            ).books.isEmpty
        )

        let postDeleteEpoch = service.clubBookLoadEpoch(for: club.id)
        let olderPostDeleteLoad = service.beginClubBookCollectionLoad(for: club.id)
        let newerPostDeleteLoad = service.beginClubBookCollectionLoad(for: club.id)
        XCTAssertTrue(
            service.store(
                snapshot(
                    books: [],
                    epoch: postDeleteEpoch,
                    generation: newerPostDeleteLoad
                )
            ).books.isEmpty
        )
        XCTAssertTrue(
            service.store(
                snapshot(
                    books: [book],
                    epoch: postDeleteEpoch,
                    generation: olderPostDeleteLoad
                )
            ).books.isEmpty
        )
        XCTAssertTrue(service.snapshot(for: club.id)?.books.isEmpty == true)
    }

    func testAdoptingFinishedClubBookReleasesCapacityBeforeAFailedRefresh() throws {
        let service = ClubService(client: try makeAuthService().apiClient)
        let owner = makeTestMembership(role: "owner")
        let available = makeTestClubBook(state: "available")
        let finished = makeTestClubBook(id: available.id, state: "past_read")
        let club = makeTestClub(viewerMembership: owner)
        let snapshot = ClubSnapshot(
            club: club,
            memberships: [owner],
            membershipPolicy: nil,
            clubBookPolicy: ClubBookPolicy(maxAvailableClubBooks: 4, availableClubBooks: 4),
            books: [available],
            readings: []
        )

        _ = service.store(snapshot)
        let adopted = try XCTUnwrap(service.adoptReturnedClubBook(finished, clubID: club.id))

        XCTAssertEqual(adopted.books.first?.typedState, .pastRead)
        XCTAssertEqual(adopted.clubBookPolicy?.availableClubBooks, 3)
        XCTAssertTrue(adopted.clubBookPolicy?.isAtCapacity == false)
        // A failed follow-up collection must leave the accepted terminal projection
        // available for the next render and retry path.
        XCTAssertEqual(service.snapshot(for: club.id)?.books.first?.typedState, .pastRead)
        XCTAssertEqual(service.snapshot(for: club.id)?.clubBookPolicy?.availableClubBooks, 3)
    }

    func testDirectUnarchiveKeepsMutationIDAcrossAmbiguousRetryAndBlocksDismissal() async {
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
        var attempts = 0
        var mutationIDs: [String] = []

        let coordinator = ClubBookManagementCoordinator(
            snapshot: snapshot,
            clubBookID: archived.id,
            archive: { _, _, _ in archived },
            unarchive: { _, _, mutationID in
                attempts += 1
                mutationIDs.append(mutationID)
                if attempts == 1 { throw URLError(.timedOut) }
                return available
            },
            delete: { _, _, _ in },
            refresh: { availableSnapshot },
            idProvider: { "direct-unarchive-id" }
        )

        XCTAssertTrue(coordinator.requestMakeAvailable())
        XCTAssertEqual(coordinator.phase, .unarchiving)
        XCTAssertFalse(coordinator.canDismiss)
        await coordinator.executePending()

        XCTAssertEqual(coordinator.retryTarget, .mutation)
        XCTAssertFalse(coordinator.canDismiss)
        XCTAssertEqual(coordinator.pendingMutationID, "direct-unarchive-id")
        await coordinator.retry()

        XCTAssertEqual(mutationIDs, ["direct-unarchive-id", "direct-unarchive-id"])
        XCTAssertEqual(coordinator.phase, .succeeded)
        XCTAssertEqual(coordinator.snapshot.books.first?.typedState, .available)
    }
}
