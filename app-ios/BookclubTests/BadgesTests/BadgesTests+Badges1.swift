import Foundation
import XCTest
@testable import Bookclub

extension BadgesTests {
    func testBadgesDecodeUnknownFamilyAndPreserveNullableServerFields() throws {
        let data = Data(
            #"{"items":[{"id":"server_future","family":"future_family","title":"Future","description":"From the server","threshold":null,"earnedAt":null,"seenAt":null}],"families":[{"family":"future_family","current":null,"nextThreshold":null,"nextBadgeId":null}]}"#.utf8
        )

        let response = try JSONDecoder().decode(BadgesResponse.self, from: data)

        XCTAssertEqual(response.items.first?.family, .unknown("future_family"))
        XCTAssertNil(response.items.first?.threshold)
        XCTAssertNil(response.items.first?.earnedAt)
        XCTAssertNil(response.items.first?.seenAt)
        XCTAssertEqual(response.families.first?.family, .unknown("future_family"))
    }

    func testBadgesLocalizeSpecialFamilyAliases() {
        let portuguese = BookclubCopy(language: .portugueseBR)
        let english = BookclubCopy(language: .englishUS)

        XCTAssertEqual(portuguese.badgeFamilyTitle(.firstEvents), "Primeiras conquistas")
        XCTAssertEqual(english.badgeFamilyTitle(.firstEvents), "First milestones")
        XCTAssertEqual(english.badgeFamilyTitle(.specials), "Specials")
        XCTAssertEqual(BadgeFamily(rawValue: "SPECIAL"), .specials)
        XCTAssertEqual(portuguese.badgeFamilyTitle(.unknown("SPECIAL")), "Especiais")
        XCTAssertEqual(portuguese.badgeFamilyTitle(.unknown("specials")), "Especiais")
        XCTAssertEqual(english.badgeFamilyTitle(.unknown("special")), "Specials")
    }

    func testBadgesDecodeSeenAtAndSeenReceipt() throws {
        let data = Data(
            #"{"items":[{"id":"earned","family":"first_events","title":"Earned","description":"Done","threshold":null,"earnedAt":"2026-09-01T00:00:00Z","seenAt":"2026-09-02T00:00:00Z"}],"families":[]}"#.utf8
        )
        let response = try JSONDecoder().decode(BadgesResponse.self, from: data)
        XCTAssertEqual(response.items.first?.seenAt, "2026-09-02T00:00:00Z")

        let receipt = try JSONDecoder().decode(
            BadgeSeenReceipt.self,
            from: Data(#"{"id":"earned","seenAt":"2026-09-02T00:00:00Z"}"#.utf8)
        )
        XCTAssertEqual(receipt.id, "earned")
        XCTAssertEqual(receipt.seenAt, "2026-09-02T00:00:00Z")

        let missingSeenAt = Data(
            #"{"items":[{"id":"earned","family":"first_events","title":"Earned","description":"Done","threshold":null,"earnedAt":null}],"families":[]}"#.utf8
        )
        XCTAssertThrowsError(try JSONDecoder().decode(BadgesResponse.self, from: missingSeenAt))
    }

    func testBadgesEarnedOrderUsesAwardDateThenCatalogueOrderAndGroupsByCanonicalOrder() async {
        let response = BadgesResponse(
            items: [
                makeBadge(id: "older", family: .libraryMilestones, earnedAt: "2026-08-01T00:00:00Z"),
                makeBadge(id: "newer", family: .firstEvents, earnedAt: "2026-08-03T00:00:00Z"),
                makeBadge(id: "same-date-first", family: .firstEvents, earnedAt: "2026-08-02T00:00:00Z"),
                makeBadge(id: "same-date-second", family: .duration, earnedAt: "2026-08-02T00:00:00Z"),
                makeBadge(id: "locked", family: .duration)
            ],
            families: []
        )
        let service = StubBadgesService(result: .success(response))
        let store = BadgesStore(service: service)

        XCTAssertTrue(store.isInitialLoading)
        await store.loadIfNeeded()
        XCTAssertEqual(
            store.earnedItems.map(\.id),
            ["newer", "same-date-first", "same-date-second", "older"]
        )
        XCTAssertEqual(response.groupedItems.map(\.family), [.firstEvents, .libraryMilestones, .duration])
        XCTAssertEqual(
            response.groupedItems.flatMap(\.items).map(\.id),
            ["newer", "same-date-first", "older", "same-date-second", "locked"]
        )
    }

    func testBadgesMergesSpecialAliasesIntoSecondGroupAndLeavesUnknownFamiliesLast() {
        let response = BadgesResponse(
            items: [
                makeBadge(id: "duration", family: .duration),
                makeBadge(id: "special", family: .unknown("special")),
                makeBadge(id: "first", family: .firstEvents),
                makeBadge(id: "specials", family: .unknown("specials")),
                makeBadge(id: "library", family: .libraryMilestones),
                makeBadge(id: "future", family: .unknown("future_family")),
                makeBadge(id: "reading", family: .readingMilestones)
            ],
            families: []
        )

        XCTAssertEqual(
            response.groupedItems.map(\.family),
            [.firstEvents, .specials, .libraryMilestones, .readingMilestones, .duration, .unknown("future_family")]
        )
        XCTAssertEqual(response.groupedItems[1].items.map(\.id), ["special", "specials"])
    }

    func testBadgesStorePreservesSnapshotOnRecoverableRefreshAndClearsOnSessionLoss() async {
        let initial = BadgesResponse(
            items: [
                makeBadge(id: "first_book_added", family: .firstEvents, earnedAt: "2026-08-01T00:00:00Z"),
                makeBadge(id: "library_books_2", family: .libraryMilestones, threshold: 2)
            ],
            families: [
                BadgeFamilyProgress(family: .libraryMilestones, current: 1, nextThreshold: 2, nextBadgeId: "library_books_2")
            ]
        )
        let service = StubBadgesService(result: .success(initial))
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        XCTAssertEqual(store.state, .loaded)
        XCTAssertEqual(store.earnedItems.map(\.id), ["first_book_added"])
        store.select("library_books_2")
        XCTAssertEqual(store.selectedID, "library_books_2")

        service.result = .failure(URLError(.notConnectedToInternet))
        await store.refresh()
        XCTAssertEqual(store.state, .failed)
        XCTAssertEqual(store.items.map(\.id), initial.items.map(\.id))
        XCTAssertEqual(store.selectedID, "library_books_2")
        XCTAssertTrue(store.hasLoaded)
        XCTAssertFalse(store.isSuccessfulEmpty)

        store.clearForSessionLoss()
        XCTAssertEqual(store.state, .sessionLost)
        XCTAssertTrue(store.items.isEmpty)
        XCTAssertTrue(store.families.isEmpty)
        XCTAssertNil(store.selectedID)
        XCTAssertTrue(store.awardQueue.isEmpty)
        XCTAssertFalse(store.isAwardPresented)
    }

    func testBadgesStoreQueuesEveryUnseenEarnedBadgeAndSuppressesPresentedIDsForTheSession() async {
        let historical = makeBadge(
            id: "first_book_added",
            family: .firstEvents,
            earnedAt: "2026-08-01T00:00:00Z"
        )
        let newlyEarned = makeBadge(
            id: "first_book_completed",
            family: .firstEvents,
            earnedAt: "2026-09-01T00:00:00Z"
        )
        let service = StubBadgesService(result: .success(BadgesResponse(
            items: [historical],
            families: []
        )))
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        XCTAssertEqual(store.awardQueue.map(\.id), [historical.id])
        XCTAssertTrue(store.isAwardPresented)

        store.dismissAwardPresentation()
        store.advanceAwardQueue()
        XCTAssertTrue(store.awardQueue.isEmpty)

        service.result = .success(BadgesResponse(items: [historical, newlyEarned, newlyEarned], families: []))
        await store.refresh()
        XCTAssertEqual(store.awardQueue.map(\.id), [newlyEarned.id])
        XCTAssertTrue(store.isAwardPresented)

        await store.refresh()
        XCTAssertEqual(store.awardQueue.map(\.id), [newlyEarned.id], "Repeated responses must not duplicate an award")

        store.dismissAwardPresentation()
        let secondAward = makeBadge(
            id: "first_club_created",
            family: .firstEvents,
            earnedAt: "2026-09-02T00:00:00Z"
        )
        service.result = .success(BadgesResponse(
            items: [historical, newlyEarned, secondAward],
            families: []
        ))
        await store.refresh()
        XCTAssertEqual(store.awardQueue.map(\.id), [newlyEarned.id, secondAward.id])
        XCTAssertFalse(store.isAwardPresented, "A response during dismissal must wait for the native cover to finish")

        store.advanceAwardQueue()
        XCTAssertEqual(store.awardQueue.map(\.id), [secondAward.id])
        XCTAssertTrue(store.isAwardPresented)
        store.dismissAwardPresentation()
        store.advanceAwardQueue()
        XCTAssertTrue(store.awardQueue.isEmpty)
        XCTAssertFalse(store.isAwardPresented)

        service.result = .success(BadgesResponse(items: [historical, newlyEarned], families: []))
        await store.refresh()
        XCTAssertTrue(store.awardQueue.isEmpty, "Presented IDs stay suppressed until the session ends")

        store.clearForSessionLoss()
        let nextSession = BadgesStore(service: service)
        await nextSession.loadIfNeeded()
        XCTAssertEqual(nextSession.awardQueue.map(\.id), [historical.id, newlyEarned.id])
    }

    func testBadgesStoreRetriesOnlyAmbiguousSeenAcknowledgementWithTheSameMutationIDAfterDismissal() async {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let service = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        service.seenResults = [
            .failure(URLError(.networkConnectionLost)),
            .success(BadgeSeenReceipt(id: earned.id, seenAt: "2026-09-02T00:00:00Z"))
        ]
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        store.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        store.dismissAwardPresentation()
        store.advanceAwardQueue()
        XCTAssertTrue(store.awardQueue.isEmpty)

        await store.refresh()
        for _ in 0..<4 { await Task.yield() }
        XCTAssertEqual(service.seenCalls.count, 2)
        XCTAssertEqual(service.seenCalls[0].mutationID, service.seenCalls[1].mutationID)
        XCTAssertEqual(store.items.first?.seenAt, "2026-09-02T00:00:00Z")
        XCTAssertTrue(store.awardQueue.isEmpty)
        XCTAssertFalse(store.isAwardPresented)
    }

    func testBadgesStoreResumesJournaledSeenAcknowledgementWithSameIDAfterRelaunch() async throws {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let persistence = InMemoryPendingMutationJournalDataStore()
        let firstJournal = KeychainPendingMutationJournal(dataStore: persistence)
        let firstService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        firstService.seenResults = [.failure(URLError(.networkConnectionLost))]
        let firstStore = BadgesStore(
            service: firstService,
            pendingMutationJournal: firstJournal,
            accountID: "account-a"
        )

        await firstStore.loadIfNeeded()
        firstStore.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        XCTAssertEqual(firstService.seenCalls.count, 1)
        let originalMutationID = try XCTUnwrap(firstService.seenCalls.first?.mutationID)

        let restartedJournal = KeychainPendingMutationJournal(dataStore: persistence)
        let restartedService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        restartedService.seenResults = [.success(BadgeSeenReceipt(id: earned.id, seenAt: "2026-09-02T00:00:00Z"))]
        let restartedStore = BadgesStore(
            service: restartedService,
            pendingMutationJournal: restartedJournal,
            accountID: "account-a"
        )

        await restartedStore.loadIfNeeded()
        for _ in 0..<4 { await Task.yield() }
        XCTAssertEqual(restartedService.seenCalls.map(\.mutationID), [originalMutationID])
        XCTAssertEqual(restartedStore.items.first?.seenAt, "2026-09-02T00:00:00Z")
        let intent = PendingMutationIntentDescriptor(operation: "badge.markSeen", target: earned.id)
        XCTAssertEqual(restartedJournal.latest(for: intent, accountID: "account-a")?.phase, .completed)
    }

    func testBadgesStoreNeverReusesSeenMutationIDAcrossAccounts() async throws {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let persistence = InMemoryPendingMutationJournalDataStore()
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let firstService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        firstService.seenResults = [.failure(URLError(.networkConnectionLost))]
        let firstStore = BadgesStore(service: firstService, pendingMutationJournal: journal, accountID: "account-a")

        await firstStore.loadIfNeeded()
        firstStore.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        let firstMutationID = try XCTUnwrap(firstService.seenCalls.first?.mutationID)

        let secondService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        secondService.seenResults = [.success(BadgeSeenReceipt(id: earned.id, seenAt: "2026-09-03T00:00:00Z"))]
        let secondStore = BadgesStore(service: secondService, pendingMutationJournal: journal, accountID: "account-b")
        await secondStore.loadIfNeeded()
        secondStore.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }

        XCTAssertEqual(secondService.seenCalls.count, 1)
        XCTAssertNotEqual(secondService.seenCalls.first?.mutationID, firstMutationID)
        let intent = PendingMutationIntentDescriptor(operation: "badge.markSeen", target: earned.id)
        XCTAssertNotNil(journal.latest(for: intent, accountID: "account-a"))
        XCTAssertEqual(journal.latest(for: intent, accountID: "account-b")?.phase, .completed)
    }

    func testBadgesStoreStartsFreshSeenMutationIDAfterJournalExpiry() async throws {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let persistence = InMemoryPendingMutationJournalDataStore()
        var now = Date()
        let journal = KeychainPendingMutationJournal(dataStore: persistence, now: { now })
        let firstService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        firstService.seenResults = [.failure(URLError(.networkConnectionLost))]
        let firstStore = BadgesStore(service: firstService, pendingMutationJournal: journal, accountID: "account-a")

        await firstStore.loadIfNeeded()
        firstStore.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        let oldMutationID = try XCTUnwrap(firstService.seenCalls.first?.mutationID)

        now = now.addingTimeInterval(KeychainPendingMutationJournal.maxAge + 1)
        let restartedService = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        restartedService.seenResults = [.success(BadgeSeenReceipt(id: earned.id, seenAt: "2026-09-04T00:00:00Z"))]
        let restartedStore = BadgesStore(service: restartedService, pendingMutationJournal: journal, accountID: "account-a")
        await restartedStore.loadIfNeeded()
        for _ in 0..<4 { await Task.yield() }

        let newMutationID = try XCTUnwrap(restartedService.seenCalls.first?.mutationID)
        XCTAssertNotEqual(newMutationID, oldMutationID)
        let intent = PendingMutationIntentDescriptor(operation: "badge.markSeen", target: earned.id)
        XCTAssertEqual(journal.latest(for: intent, accountID: "account-a")?.phase, .completed)
        XCTAssertTrue(journal.allIntents(accountID: "account-a").contains {
            $0.mutationID == oldMutationID && $0.phase == .expired
        })
    }

    func testBadgesStoreDoesNotRetryKnownSeenAcknowledgementFailure() async {
        let earned = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let service = StubBadgesService(result: .success(BadgesResponse(items: [earned], families: [])))
        service.seenResults = [.failure(APIClientError.http(status: 400, code: APIErrorCode(rawValue: "BAD_REQUEST"), message: "invalid"))]
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        store.awardDidAppear(earned.id)
        for _ in 0..<4 { await Task.yield() }
        store.dismissAwardPresentation()
        store.advanceAwardQueue()
        await store.refresh()
        await store.refresh()
        XCTAssertEqual(service.seenCalls.count, 1)
    }

    func testBadgesStoreMergesConfirmedSeenAtOverAStaleGET() async {
        let unseen = makeBadge(id: "earned", family: .firstEvents, earnedAt: "2026-09-01T00:00:00Z")
        let service = StubBadgesService(result: .success(BadgesResponse(items: [unseen], families: [])))
        service.seenResults = [.success(BadgeSeenReceipt(id: unseen.id, seenAt: "2026-09-02T00:00:00Z"))]
        let store = BadgesStore(service: service)

        await store.loadIfNeeded()
        store.awardDidAppear(unseen.id)
        for _ in 0..<4 { await Task.yield() }
        await store.refresh() // Deliberately returns the stale unseen projection.

        XCTAssertEqual(store.items.first?.seenAt, "2026-09-02T00:00:00Z")
        XCTAssertEqual(store.awardQueue.first?.seenAt, "2026-09-02T00:00:00Z")
    }

    func testBadgesStoreDrainsMutationRefreshRequestedWhileBaselineIsInFlight() async {
        let initial = makeBadge(id: "first_book_added", family: .firstEvents)
        let earned = makeBadge(
            id: "first_book_added",
            family: .firstEvents,
            earnedAt: "2026-09-01T00:00:00Z"
        )
        let gate = BadgeResponseGate()
        let service = SequencedBadgesService(
            responses: [
                BadgesResponse(items: [initial], families: []),
                BadgesResponse(items: [earned], families: [])
            ],
            firstResponseGate: gate
        )
        let store = BadgesStore(service: service)

        let initialLoad = Task { await store.loadIfNeeded() }
        while service.callCount == 0 { await Task.yield() }
        let mutationRefresh = Task { await store.refresh() }
        await Task.yield()
        await gate.open()

        await initialLoad.value
        await mutationRefresh.value
        XCTAssertEqual(service.callCount, 2)
        XCTAssertEqual(store.awardQueue.map(\.id), [earned.id])
    }
}
