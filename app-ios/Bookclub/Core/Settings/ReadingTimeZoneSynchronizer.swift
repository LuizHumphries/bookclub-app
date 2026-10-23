import Foundation

/// Keeps the account-wide reading timezone aligned with a device's first use or an
/// actual system-timezone change. Push permission and provider availability are
/// deliberately unrelated to this synchronization.
@MainActor
final class ReadingTimeZoneSynchronizer {
    private struct Key: Equatable {
        let accountID: String
        let generation: UUID
        let deviceTimeZone: String
    }

    private struct InFlight {
        let id: UUID
        let key: Key
        let task: Task<EngagementSettings, Error>
    }

    private struct Completed {
        let key: Key
        let settings: EngagementSettings
        let refreshedAt: Date
    }

    private let settingsService: EngagementSettingsService
    private let defaults: UserDefaults
    private let currentTimeZoneIdentifier: () -> String
    private let isCurrent: (String, UUID) -> Bool
    private let now: () -> Date
    private var inFlight: InFlight?
    private var completed: Completed?

    init(
        settingsService: EngagementSettingsService,
        defaults: UserDefaults = .standard,
        currentTimeZoneIdentifier: @escaping () -> String = { TimeZone.autoupdatingCurrent.identifier },
        isCurrent: @escaping (String, UUID) -> Bool,
        now: @escaping () -> Date = Date.init
    ) {
        self.settingsService = settingsService
        self.defaults = defaults
        self.currentTimeZoneIdentifier = currentTimeZoneIdentifier
        self.isCurrent = isCurrent
        self.now = now
    }

    /// Authenticated launch/resume requests refresh the stored setting. Date-sensitive
    /// reads and writes can use the cached result for this session and device zone.
    func synchronize(
        accountID: String,
        generation: UUID,
        forceRefresh: Bool = false
    ) async throws -> EngagementSettings {
        guard isCurrent(accountID, generation) else { throw CancellationError() }
        var key = makeKey(accountID: accountID, generation: generation)

        // A settings read already in flight owns freshness for its key. Check it before
        // the successful-result cache so ordinary callers cannot bypass a forced resume
        // refresh with an older value.
        while let pending = inFlight {
            let result = await pending.task.result
            guard isCurrent(accountID, generation) else { throw CancellationError() }
            key = makeKey(accountID: accountID, generation: generation)
            if pending.key == key {
                return try result.get()
            }
            if inFlight?.id == pending.id { inFlight = nil }
        }

        if let completed, completed.key == key {
            if !forceRefresh || now().timeIntervalSince(completed.refreshedAt) < 10 {
                return completed.settings
            }
        }

        guard isCurrent(accountID, generation) else { throw CancellationError() }
        // Once a refresh starts, the older success is no longer proof that the account
        // setting is current. In particular, a failed foreground refresh must leave
        // subsequent positive-activity preparations retryable instead of serving stale data.
        completed = nil
        let operationID = UUID()
        let operationKey = key
        let task = Task { @MainActor in
            try await self.fetchAndReconcile(operationKey)
        }
        inFlight = InFlight(id: operationID, key: operationKey, task: task)
        do {
            let settings = try await task.value
            guard isCurrent(accountID, generation) else { throw CancellationError() }
            completed = Completed(key: operationKey, settings: settings, refreshedAt: now())
            if inFlight?.id == operationID { inFlight = nil }
            return settings
        } catch {
            if inFlight?.id == operationID { inFlight = nil }
            throw error
        }
    }

    private func fetchAndReconcile(_ key: Key) async throws -> EngagementSettings {
        guard isCurrent(key.accountID, key.generation) else { throw CancellationError() }
        let fetched = try await settingsService.get()
        guard isCurrent(key.accountID, key.generation) else { throw CancellationError() }
        guard makeKey(accountID: key.accountID, generation: key.generation).deviceTimeZone == key.deviceTimeZone else {
            throw CancellationError()
        }
        guard Self.isValidIANA(fetched.timeZone) else {
            throw ReadingTimeZoneSyncError.invalidAccountTimeZone
        }

        let preferenceKey = "reading_timezone.last_reported.\(key.accountID)"
        let lastReported = defaults.string(forKey: preferenceKey)
        // Offset-only device zones such as "GMT+0530" have no IANA name the API accepts.
        // Keep the account's stored zone instead of blocking reading on them.
        let canReportDeviceZone = Self.isReportable(key.deviceTimeZone)
        let settings: EngagementSettings
        if canReportDeviceZone, lastReported != key.deviceTimeZone, fetched.timeZone != key.deviceTimeZone {
            guard isCurrent(key.accountID, key.generation) else { throw CancellationError() }
            settings = try await settingsService.updateTimeZone(key.deviceTimeZone)
            guard isCurrent(key.accountID, key.generation) else { throw CancellationError() }
            guard makeKey(accountID: key.accountID, generation: key.generation).deviceTimeZone == key.deviceTimeZone else {
                throw CancellationError()
            }
            guard Self.isValidIANA(settings.timeZone) else {
                throw ReadingTimeZoneSyncError.invalidAccountTimeZone
            }
        } else {
            settings = fetched
        }

        guard isCurrent(key.accountID, key.generation) else { throw CancellationError() }
        guard makeKey(accountID: key.accountID, generation: key.generation).deviceTimeZone == key.deviceTimeZone else {
            throw CancellationError()
        }
        if canReportDeviceZone {
            defaults.set(key.deviceTimeZone, forKey: preferenceKey)
        }
        return settings
    }

    private func makeKey(accountID: String, generation: UUID) -> Key {
        Key(accountID: accountID, generation: generation, deviceTimeZone: currentTimeZoneIdentifier())
    }

    private static func isValidIANA(_ identifier: String) -> Bool {
        TimeZone(identifier: identifier) != nil
    }

    /// `TimeZone(identifier:)` also accepts offset forms such as "GMT+0530" that the API
    /// rejects, so those device zones are never reported.
    private static func isReportable(_ identifier: String) -> Bool {
        isValidIANA(identifier)
            && identifier.range(of: #"^(GMT|UTC)?[+-]"#, options: .regularExpression) == nil
    }
}

enum ReadingTimeZoneSyncError: Error, Equatable {
    case invalidAccountTimeZone
}
