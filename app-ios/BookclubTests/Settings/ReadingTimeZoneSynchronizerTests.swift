import Foundation
import XCTest
@testable import Bookclub

@MainActor
final class ReadingTimeZoneSynchronizerTests: BookclubTestCase {
    func testOffsetOnlyDeviceTimezoneKeepsTheStoredZoneWithoutPatchOrPreferenceWrite() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("timezone-test-token")
        let authService = try makeAuthService(tokenStore: tokenStore)
        authService.currentUser = AuthUser(
            id: "timezone-reader",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        var deviceZone = "GMT+0530"
        let defaults = UserDefaults(suiteName: "reading-timezone-offset-device.\(UUID().uuidString)")!
        let script = EngagementSettingsResponseScript(timeZone: "America/Sao_Paulo")
        MockURLProtocol.asyncRequestHandler = { request in
            await script.respond(to: request)
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }
        let generation = authService.sessionGeneration
        let synchronizer = ReadingTimeZoneSynchronizer(
            settingsService: EngagementSettingsService(client: authService.apiClient),
            defaults: defaults,
            currentTimeZoneIdentifier: { deviceZone },
            isCurrent: { accountID, currentGeneration in
                authService.currentUser?.id == accountID && authService.sessionGeneration == currentGeneration
            }
        )

        let settings = try await synchronizer.synchronize(accountID: "timezone-reader", generation: generation)

        XCTAssertEqual(settings.timeZone, "America/Sao_Paulo")
        let offsetMethods = await script.methods()
        XCTAssertEqual(offsetMethods, ["GET"])
        XCTAssertNil(defaults.string(forKey: "reading_timezone.last_reported.timezone-reader"))

        deviceZone = "Asia/Kolkata"
        let reported = try await synchronizer.synchronize(accountID: "timezone-reader", generation: generation)
        let methods = await script.methods()
        let patchedZones = await script.patchedZones()

        XCTAssertEqual(reported.timeZone, "Asia/Kolkata")
        XCTAssertEqual(methods, ["GET", "GET", "PATCH"])
        XCTAssertEqual(patchedZones, ["Asia/Kolkata"])
        XCTAssertEqual(defaults.string(forKey: "reading_timezone.last_reported.timezone-reader"), "Asia/Kolkata")
    }

    func testUTCAccountZoneCanBeSynchronizedToTheDeviceZone() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("timezone-test-token")
        let authService = try makeAuthService(tokenStore: tokenStore)
        authService.currentUser = AuthUser(
            id: "timezone-reader",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        let defaults = UserDefaults(suiteName: "reading-timezone-utc.\(UUID().uuidString)")!
        let script = EngagementSettingsResponseScript(timeZone: "UTC")
        MockURLProtocol.asyncRequestHandler = { request in
            await script.respond(to: request)
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }
        let generation = authService.sessionGeneration
        let synchronizer = ReadingTimeZoneSynchronizer(
            settingsService: EngagementSettingsService(client: authService.apiClient),
            defaults: defaults,
            currentTimeZoneIdentifier: { "America/Sao_Paulo" },
            isCurrent: { accountID, currentGeneration in
                authService.currentUser?.id == accountID && authService.sessionGeneration == currentGeneration
            }
        )

        let settings = try await synchronizer.synchronize(accountID: "timezone-reader", generation: generation)
        let methods = await script.methods()
        let patchedZones = await script.patchedZones()

        XCTAssertEqual(settings.timeZone, "America/Sao_Paulo")
        XCTAssertEqual(methods, ["GET", "PATCH"])
        XCTAssertEqual(patchedZones, ["America/Sao_Paulo"])
    }

    func testInvalidServerTimezoneIsRejectedBeforePatchOrPersistence() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("timezone-test-token")
        let authService = try makeAuthService(tokenStore: tokenStore)
        authService.currentUser = AuthUser(
            id: "timezone-reader",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        let defaults = UserDefaults(suiteName: "reading-timezone-invalid.\(UUID().uuidString)")!
        let script = EngagementSettingsResponseScript(timeZone: "Mars/Olympus_Mons")
        MockURLProtocol.asyncRequestHandler = { request in
            await script.respond(to: request)
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }
        let generation = authService.sessionGeneration
        let synchronizer = ReadingTimeZoneSynchronizer(
            settingsService: EngagementSettingsService(client: authService.apiClient),
            defaults: defaults,
            currentTimeZoneIdentifier: { "America/Sao_Paulo" },
            isCurrent: { accountID, currentGeneration in
                authService.currentUser?.id == accountID && authService.sessionGeneration == currentGeneration
            }
        )

        do {
            _ = try await synchronizer.synchronize(accountID: "timezone-reader", generation: generation)
            XCTFail("Invalid server timezones must not be accepted or overwritten")
        } catch is ReadingTimeZoneSyncError {
            // Expected: only server-accepted IANA identifiers may be cached or replaced.
        }

        let methods = await script.methods()
        XCTAssertEqual(methods, ["GET"])
        XCTAssertNil(defaults.string(forKey: "reading_timezone.last_reported.timezone-reader"))
    }

    func testTimezoneChangeDuringPatchCannotPersistOrRestoreTheOlderDeviceZone() async throws {
        let tokenStore = InMemoryTokenStore()
        try tokenStore.save("timezone-test-token")
        let authService = try makeAuthService(tokenStore: tokenStore)
        authService.currentUser = AuthUser(
            id: "timezone-reader",
            name: "Reader",
            email: "reader@example.com",
            emailVerified: true,
            image: nil
        )
        var deviceZone = "Pacific/Kiritimati"
        let defaults = UserDefaults(suiteName: "reading-timezone-race.\(UUID().uuidString)")!
        defaults.set("America/Sao_Paulo", forKey: "reading_timezone.last_reported.timezone-reader")
        let script = TimeZoneChangeRequestScript()
        MockURLProtocol.asyncRequestHandler = { request in
            await script.respond(to: request)
        }
        defer { MockURLProtocol.asyncRequestHandler = nil }
        let synchronizer = ReadingTimeZoneSynchronizer(
            settingsService: EngagementSettingsService(client: authService.apiClient),
            defaults: defaults,
            currentTimeZoneIdentifier: { deviceZone },
            isCurrent: { accountID, generation in
                authService.currentUser?.id == accountID && authService.sessionGeneration == generation
            }
        )
        let generation = authService.sessionGeneration

        let oldZoneSync = Task {
            try await synchronizer.synchronize(accountID: "timezone-reader", generation: generation)
        }
        await script.waitForPatch()
        deviceZone = "Asia/Tokyo"
        await script.releasePatch()

        do {
            _ = try await oldZoneSync.value
            XCTFail("A timezone change during the request must invalidate the old sync")
        } catch is CancellationError {
            // Expected: an in-flight response for the former device zone is stale.
        }
        XCTAssertEqual(
            defaults.string(forKey: "reading_timezone.last_reported.timezone-reader"),
            "America/Sao_Paulo"
        )

        let current = try await synchronizer.synchronize(accountID: "timezone-reader", generation: generation)
        XCTAssertEqual(current.timeZone, "Asia/Tokyo")
        XCTAssertEqual(
            defaults.string(forKey: "reading_timezone.last_reported.timezone-reader"),
            "Asia/Tokyo"
        )
        let methods = await script.methods()
        XCTAssertEqual(methods, ["GET", "PATCH", "GET", "PATCH"])
    }

}

private actor TimeZoneChangeRequestScript {
    private var storedZone = "UTC"
    private var requestMethods: [String] = []
    private var firstPatchStarted = false
    private var firstPatchReleased = false
    private var patchStartWaiters: [CheckedContinuation<Void, Never>] = []
    private var patchReleaseWaiter: CheckedContinuation<Void, Never>?

    func respond(to request: URLRequest) async -> (HTTPURLResponse, Data) {
        let method = request.httpMethod ?? ""
        requestMethods.append(method)
        if method == "PATCH", !firstPatchReleased {
            firstPatchStarted = true
            let waiters = patchStartWaiters
            patchStartWaiters.removeAll()
            waiters.forEach { $0.resume() }
            await withCheckedContinuation { patchReleaseWaiter = $0 }
            firstPatchReleased = true
            if let body = MockURLProtocol.bodyData(for: request),
               let json = try? JSONSerialization.jsonObject(with: body) as? [String: Any],
               let zone = json["timeZone"] as? String {
                storedZone = zone
            }
        } else if method == "PATCH",
                  let body = MockURLProtocol.bodyData(for: request),
                  let json = try? JSONSerialization.jsonObject(with: body) as? [String: Any],
                  let zone = json["timeZone"] as? String {
            storedZone = zone
        }
        let response = HTTPURLResponse(
            url: request.url!,
            statusCode: 200,
            httpVersion: nil,
            headerFields: nil
        )!
        let body = Data(#"{"timeZone":"\#(storedZone)","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":4}"#.utf8)
        return (response, body)
    }

    func waitForPatch() async {
        if firstPatchStarted { return }
        await withCheckedContinuation { patchStartWaiters.append($0) }
    }

    func releasePatch() {
        firstPatchReleased = true
        patchReleaseWaiter?.resume()
        patchReleaseWaiter = nil
    }

    func methods() -> [String] { requestMethods }
}

private actor EngagementSettingsResponseScript {
    private var storedTimeZone: String
    private var requestMethods: [String] = []
    private var patches: [String] = []

    init(timeZone: String) {
        storedTimeZone = timeZone
    }

    func respond(to request: URLRequest) -> (HTTPURLResponse, Data) {
        let method = request.httpMethod ?? ""
        requestMethods.append(method)
        if method == "PATCH",
           let body = MockURLProtocol.bodyData(for: request),
           let json = try? JSONSerialization.jsonObject(with: body) as? [String: Any],
           let timeZone = json["timeZone"] as? String {
            storedTimeZone = timeZone
            patches.append(timeZone)
        }
        let response = HTTPURLResponse(
            url: request.url!,
            statusCode: 200,
            httpVersion: nil,
            headerFields: nil
        )!
        let body = Data("""
        {"timeZone":"\(storedTimeZone)","streakReminderEnabled":true,"streakReminderLocalHour":20,"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":true,"lastPresentedChangelogSequence":4}
        """.utf8)
        return (response, body)
    }

    func methods() -> [String] { requestMethods }
    func patchedZones() -> [String] { patches }
}
