import Foundation
import XCTest
@testable import Bookclub

extension MutationJournalTests {
    func testPendingMutationJournalSurvivesRestartWithExactSafeFieldsAndPhase() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let safeIntent = PendingMutationIntentDescriptor.searchAdd(
            itemID: "search-item-1",
            externalID: "google-book-123"
        )
        let now = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(dataStore: persistence, maxEntries: 2) { now }

        journal.save(mutationID: "mutation-a", intent: safeIntent, accountID: "account-a", createdAt: now)
        journal.mark(mutationID: "mutation-a", intent: safeIntent, accountID: "account-a", phase: .retryable)
        let recovered = try XCTUnwrap(journal.recoverableIntents(accountID: "account-a").first)
        XCTAssertEqual(recovered.operation, "user-book.add")
        XCTAssertEqual(recovered.target, "search-item-1")
        XCTAssertEqual(recovered.payload, "google-book-123")
        XCTAssertEqual(recovered.mutationID, "mutation-a")
        XCTAssertEqual(recovered.createdAt, now)
        XCTAssertEqual(recovered.phase, .retryable)

        XCTAssertTrue(
            String(decoding: try XCTUnwrap(persistence.data), as: UTF8.self)
                .contains("google-book-123")
        )

        let restarted = KeychainPendingMutationJournal(dataStore: persistence, maxEntries: 2) { now }
        XCTAssertEqual(restarted.mutationID(for: safeIntent, accountID: "account-a"), "mutation-a")
        restarted.mark(mutationID: "mutation-a", intent: safeIntent, accountID: "account-a", phase: .completed)
        XCTAssertEqual(
            restarted.latest(for: safeIntent, accountID: "account-a")?.phase,
            .completed
        )
        XCTAssertTrue(restarted.recoverableIntents(accountID: "account-a").isEmpty)
        XCTAssertFalse(
            String(decoding: try XCTUnwrap(persistence.data), as: UTF8.self)
                .contains("invite-token-must-stay-memory-only")
        )
    }

    func testReadingStartDescriptorRetainsPreviousRecordIdentity() {
        let firstPass = PendingMutationIntentDescriptor.library(key: "reading-start:book-1")
        let replacementPass = PendingMutationIntentDescriptor.library(
            key: "reading-start:book-1:record-7"
        )

        XCTAssertEqual(firstPass?.operation, "reading.start")
        XCTAssertEqual(firstPass?.target, "book-1")
        XCTAssertNil(firstPass?.payload)
        XCTAssertEqual(replacementPass?.operation, "reading.start")
        XCTAssertEqual(replacementPass?.target, "book-1")
        XCTAssertEqual(replacementPass?.payload, "record-7")
        XCTAssertNotEqual(firstPass, replacementPass)
    }

    func testAnnotationMutationDescriptorsClassifyTextAndIDsSeparately() {
        let create = PendingMutationIntentDescriptor.library(
            key: "user-book-annotation-create:book-1:private:thought"
        )
        XCTAssertEqual(create?.operation, "user-book.annotation.create")
        XCTAssertEqual(create?.target, "book-1")
        XCTAssertEqual(create?.payload, "private:thought")
        XCTAssertEqual(create?.classification, .sensitive)

        let deletion = PendingMutationIntentDescriptor.library(
            key: "user-book-annotation-delete:book-1:annotation-7"
        )
        XCTAssertEqual(deletion?.operation, "user-book.annotation.delete")
        XCTAssertEqual(deletion?.target, "book-1")
        XCTAssertEqual(deletion?.payload, "annotation-7")
        XCTAssertEqual(deletion?.classification, .safe)
    }

    func testSensitiveMutationDescriptorNeverReachesProtectedJournal() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let sensitive = PendingMutationIntentDescriptor.sensitive(
            operation: "invitation.accept",
            target: "invitation-token",
            payload: "invite-token-must-stay-memory-only"
        )
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        journal.save(
            mutationID: "mutation-secret",
            intent: sensitive,
            accountID: "account-a",
            createdAt: Date(timeIntervalSince1970: 1_000)
        )
        XCTAssertNil(persistence.data)
        XCTAssertNil(journal.mutationID(for: sensitive, accountID: "account-a"))
    }

    func testExpiredMutationRequiresExplicitReconciliationBeforeNewID() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let intent = PendingMutationIntentDescriptor.searchAdd(itemID: "item-1", externalID: "book-1")
        var current = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(
            dataStore: persistence,
            now: { current }
        )
        journal.save(mutationID: "old-id", intent: intent, accountID: "account-a", createdAt: current)
        current = current.addingTimeInterval(KeychainPendingMutationJournal.maxAge + 1)

        XCTAssertTrue(journal.isExpired(intent: intent, accountID: "account-a"))
        XCTAssertNil(journal.mutationID(for: intent, accountID: "account-a"))
        XCTAssertEqual(journal.expiredIntents(accountID: "account-a").first?.phase, .expired)

        journal.reconcileExpired(
            intent: intent,
            accountID: "account-a",
            newMutationID: "new-id",
            createdAt: current
        )
        XCTAssertEqual(journal.mutationID(for: intent, accountID: "account-a"), "new-id")
    }

    func testExpiredCorrectionPairStaysRetainedUntilExplicitRetry() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let now = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(dataStore: persistence, maxEntries: 2) { now }
        let deletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete", target: "record-old", payload: "book-1"
        )
        let replacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start", target: "book-1", payload: "record-old"
        )
        journal.save(mutationID: "delete-id", intent: deletion, accountID: "account-a", createdAt: now)
        journal.save(mutationID: "replacement-id", intent: replacement, accountID: "account-a", createdAt: now)
        journal.mark(mutationID: "delete-id", intent: deletion, accountID: "account-a", phase: .completed)
        journal.mark(mutationID: "replacement-id", intent: replacement, accountID: "account-a", phase: .expired)

        let terminal = PendingMutationIntentDescriptor.searchAdd(itemID: "terminal", externalID: "book-terminal")
        journal.save(mutationID: "terminal-id", intent: terminal, accountID: "account-a", createdAt: now)
        XCTAssertEqual(
            journal.latest(for: replacement, accountID: "account-a")?.phase,
            .expired
        )
        XCTAssertEqual(
            journal.latest(for: deletion, accountID: "account-a")?.phase,
            .completed
        )
    }

    func testCompletedCorrectionPairIsEvictedAsAGroup() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let now = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(dataStore: persistence, maxEntries: 4)
        let oldDeletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete", target: "record-old", payload: "book-1"
        )
        let oldReplacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start", target: "book-1", payload: "record-old"
        )
        let newDeletion = PendingMutationIntentDescriptor(
            operation: "reading.correction.delete", target: "record-new", payload: "book-1"
        )
        let newReplacement = PendingMutationIntentDescriptor(
            operation: "reading.correction.start", target: "book-1", payload: "record-new"
        )
        journal.save(mutationID: "old-delete", intent: oldDeletion, accountID: "account-a", createdAt: now)
        journal.save(mutationID: "old-replacement", intent: oldReplacement, accountID: "account-a", createdAt: now)
        journal.save(mutationID: "new-delete", intent: newDeletion, accountID: "account-a", createdAt: now)
        journal.save(mutationID: "new-replacement", intent: newReplacement, accountID: "account-a", createdAt: now)
        journal.mark(mutationID: "new-delete", intent: newDeletion, accountID: "account-a", phase: .completed)
        journal.mark(mutationID: "new-replacement", intent: newReplacement, accountID: "account-a", phase: .completed)

        let terminal = PendingMutationIntentDescriptor.searchAdd(itemID: "terminal", externalID: "book-terminal")
        journal.save(mutationID: "terminal", intent: terminal, accountID: "account-a", createdAt: now)

        XCTAssertNil(journal.latest(for: oldReplacement, accountID: "account-a"))
        XCTAssertNil(journal.latest(for: oldDeletion, accountID: "account-a"))
        XCTAssertNil(journal.latest(for: newReplacement, accountID: "account-a"))
        XCTAssertNil(journal.latest(for: newDeletion, accountID: "account-a"))
    }

    func testExpiredLibraryActionRefreshesBeforeMintingAFreshMutationID() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-expired-library-action")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let entry = makeLibraryEntry(id: "expired-library-action", status: nil)
        let persistence = InMemoryPendingMutationJournalDataStore()
        var current = Date(timeIntervalSince1970: 1_000)
        let journal = KeychainPendingMutationJournal(dataStore: persistence, now: { current })
        let scope = PendingMutationAccountScope(accountID: "account-a", journal: journal)
        let intent = PendingMutationIntentDescriptor.library(key: "reading-start:expired-library-action:new")!
        journal.save(mutationID: "expired-id", intent: intent, accountID: "account-a", createdAt: current)
        current = current.addingTimeInterval(KeychainPendingMutationJournal.maxAge + 1)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [entry],
            pendingMutationJournal: journal,
            pendingMutationAccountScope: scope
        )

        do {
            _ = try await store.startReading(id: entry.id)
            XCTFail("An expired mutation must require reconciliation")
        } catch is PendingMutationExpiredError {
            // The stale id is blocked before any POST.
        }
        XCTAssertTrue(store.mutationReconciliationRequired)

        let userBookObject = String(
            decoding: Self.userBookResponseData(externalID: entry.id),
            as: UTF8.self
        ).replacingOccurrences(of: "user-book-expired-library-action", with: entry.id)
        let userBookList = Data(
            ("{\"items\":[" + userBookObject + "],\"page\":1,\"hasNextPage\":false}").utf8
        )
        var postedMutationID: String?
        MockURLProtocol.requestHandler = { request in
            switch request.url?.path {
            case "/v1/user-books":
                return (try Self.emptyResponse(for: request, status: 200), userBookList)
            case "/v1/reading-records":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
                )
            case "/v1/user-books/expired-library-action/reading-records":
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
                postedMutationID = payload["clientMutationId"]
                return (
                    try Self.emptyResponse(for: request, status: 201),
                    Data(#"{"id":"record-after-reconciliation","userBookId":"expired-library-action","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-expired-library-action","source":"google_books","externalId":"expired-library-action","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
                )
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.requestHandler = nil }

        let reconciled = await store.reconcileExpiredMutations()
        XCTAssertTrue(reconciled)
        XCTAssertFalse(store.mutationReconciliationRequired)
        _ = try await store.startReading(id: entry.id)

        XCTAssertNotEqual(postedMutationID, "expired-id")
        XCTAssertEqual(journal.latest(for: intent, accountID: "account-a")?.phase, .completed)
    }

    func testExpiredReconciliationPreservesAnUnrelatedInFlightMutationID() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("session-token-inflight-reconciliation")
        let authService = try makeAuthService(tokenStore: tokenStore)
        let entry = makeLibraryEntry(id: "inflight-library-action", status: nil)
        let persistence = InMemoryPendingMutationJournalDataStore()
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let scope = PendingMutationAccountScope(accountID: "account-a", journal: journal)
        let store = LibraryStore(
            service: UserBookService(client: authService.apiClient),
            books: [entry],
            pendingMutationJournal: journal,
            pendingMutationAccountScope: scope
        )
        let postGate = InvitationAcceptanceGate()
        let postStarted = expectation(description: "reading start is in flight")
        var postedMutationID: String?
        let userBookObject = String(
            decoding: Self.userBookResponseData(externalID: entry.id),
            as: UTF8.self
        ).replacingOccurrences(of: "user-book-inflight-library-action", with: entry.id)
        let userBookList = Data(
            ("{\"items\":[" + userBookObject + "],\"page\":1,\"hasNextPage\":false}").utf8
        )
        MockURLProtocol.asyncRequestHandler = { request in
            switch request.url?.path {
            case "/v1/user-books":
                return (try Self.emptyResponse(for: request, status: 200), userBookList)
            case "/v1/reading-records":
                return (
                    try Self.emptyResponse(for: request, status: 200),
                    Data(#"{"items":[],"page":1,"hasNextPage":false}"#.utf8)
                )
            case "/v1/user-books/inflight-library-action/reading-records":
                let body = try XCTUnwrap(MockURLProtocol.bodyData(for: request))
                let payload = try XCTUnwrap(JSONSerialization.jsonObject(with: body) as? [String: String])
                postedMutationID = payload["clientMutationId"]
                postStarted.fulfill()
                await postGate.wait()
                return (
                    try Self.emptyResponse(for: request, status: 201),
                    Data(#"{"id":"record-inflight","userBookId":"inflight-library-action","status":"reading","currentPage":0,"totalPagesSnapshot":100,"startedAt":"2026-08-03T00:00:00Z","completedAt":null,"updatedAt":"2026-08-03T00:00:00Z","book":{"id":"book-inflight-library-action","source":"google_books","externalId":"inflight-library-action","title":"A book","subtitle":null,"description":null,"authors":["An author"],"pageCount":100,"publisher":"Publisher","publishedDate":null,"mainCategory":null,"categories":[],"coverImageUrl":null,"language":"en","averageRating":null,"ratingsCount":null}}"#.utf8)
                )
            default:
                XCTFail("Unexpected request: \(request.url?.path ?? "missing path")")
                throw URLError(.badURL)
            }
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }

        let pendingStart = Task { try await store.startReading(id: entry.id) }
        await fulfillment(of: [postStarted], timeout: 1)
        let reconciled = await store.reconcileExpiredMutations()
        XCTAssertTrue(reconciled)
        await postGate.open()
        _ = try await pendingStart.value

        let intent = PendingMutationIntentDescriptor.library(key: "reading-start:inflight-library-action:new")!
        XCTAssertEqual(journal.latest(for: intent, accountID: "account-a")?.phase, .completed)
        XCTAssertNotNil(postedMutationID)
    }

    func testPendingMutationAccountScopeClearsOldAccountOnRebindAndSignOut() throws {
        let persistence = InMemoryPendingMutationJournalDataStore()
        let intent = PendingMutationIntentDescriptor.searchAdd(itemID: "item-1", externalID: "book-1")
        let journal = KeychainPendingMutationJournal(dataStore: persistence)
        let scope = PendingMutationAccountScope(journal: journal)

        scope.bind("account-a")
        journal.save(
            mutationID: "account-a-id",
            intent: intent,
            accountID: "account-a",
            createdAt: Date()
        )
        scope.bind("account-b")
        XCTAssertNil(journal.mutationID(for: intent, accountID: "account-a"))

        journal.save(
            mutationID: "account-b-id",
            intent: intent,
            accountID: "account-b",
            createdAt: Date()
        )
        scope.bind(nil)
        XCTAssertNil(journal.mutationID(for: intent, accountID: "account-b"))
    }
}
