import XCTest
@testable import Bookclub

extension AccountTests {
    func testSuccessfulDeletionClearsOnlyDeletedAccountsImportRecoveryID() async throws {
        let name = "ImportDeletion.\(UUID().uuidString)"; let defaults = UserDefaults(suiteName: name)!
        defer { defaults.removePersistentDomain(forName: name); MockURLProtocol.requestHandler = nil }
        defaults.set("job-a", forKey: "bookclub.library-import.last-id.a")
        defaults.set("job-b", forKey: "bookclub.library-import.last-id.b")
        let service = try makeAuthService()
        service.currentUser = .init(id: "a", name: "Synthetic", email: nil, emailVerified: true, image: nil)
        service.onAccountDeleted = { LibraryImportStore.removeRecoveryID(accountID: $0, defaults: defaults) }
        MockURLProtocol.requestHandler = { request in (try Self.emptyResponse(for: request, status: 204), Data()) }
        try await service.deleteAccount(password: "fixture-password")
        XCTAssertNil(defaults.string(forKey: "bookclub.library-import.last-id.a"))
        XCTAssertEqual(defaults.string(forKey: "bookclub.library-import.last-id.b"), "job-b")
    }
    func testRefusedDeletionAndOrdinaryLogoutKeepImportRecoveryID() async throws {
        let name = "ImportDeletion.\(UUID().uuidString)"; let defaults = UserDefaults(suiteName: name)!
        defer { defaults.removePersistentDomain(forName: name); MockURLProtocol.requestHandler = nil }
        defaults.set("job-a", forKey: "bookclub.library-import.last-id.a")
        let service = try makeAuthService()
        service.currentUser = .init(id: "a", name: "Synthetic", email: nil, emailVerified: true, image: nil)
        service.onAccountDeleted = { LibraryImportStore.removeRecoveryID(accountID: $0, defaults: defaults) }
        MockURLProtocol.requestHandler = { request in
            (try Self.emptyResponse(for: request, status: 403), Data(#"{"code":"FORBIDDEN","message":"refused"}"#.utf8))
        }
        do { try await service.deleteAccount(password: "fixture-password"); XCTFail("Expected refusal") } catch {}
        XCTAssertEqual(defaults.string(forKey: "bookclub.library-import.last-id.a"), "job-a")
        MockURLProtocol.requestHandler = { request in (try Self.emptyResponse(for: request, status: 200), Data()) }
        try await service.signOut()
        XCTAssertEqual(defaults.string(forKey: "bookclub.library-import.last-id.a"), "job-a")
    }
}
