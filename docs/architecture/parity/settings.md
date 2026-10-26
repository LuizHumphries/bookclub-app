# Shared settings parity (iOS and Android)

Account settings consumed by multiple features live in iOS `Bookclub/Core/Settings/` and Android
`core/settings/`.

| Type | iOS | Android |
| --- | --- | --- |
| `EngagementSettings` | `Core/Settings/EngagementSettings.swift` | `core/settings/EngagementSettings.kt` |
| `EngagementSettingsService` | `Core/Settings/EngagementSettingsService.swift` | `core/settings/EngagementSettingsService.kt` |
| `ReadingTimeZoneSynchronizer` | `Core/Settings/ReadingTimeZoneSynchronizer.swift` | `core/settings/ReadingTimeZoneSynchronizer.kt` |

Reading timezone is an account-wide setting used to bucket timestamps for streaks and other
positive reading activity. It is independent of push permission, notification preferences and push
provider configuration. On authenticated launch/resume, each client reads the server setting and
reports its device's IANA timezone on first use and after an actual local timezone change. If the
device zone is unchanged, the account's server value wins; this prevents devices left in different
zones while travelling from repeatedly overwriting the account setting. The latest zone reported
by an active device therefore becomes the account-wide timezone until another device changes zone.

Each client validates IANA identifiers, guards asynchronous results by account and session
generation, and rejects a response if the device timezone changed during the request. Date-sensitive
reads and positive-activity writes wait for synchronization; failure suppresses those requests
rather than guessing a date from a stale zone. If the operating system reports an unsupported device
timezone, clients fail before fetching or patching settings instead of substituting UTC; a reading
action reports its recoverable mutation error so it can be retried after the device zone is valid.
Notification-preference updates omit `timeZone` to avoid restoring a stale value. Changing the
setting does not re-bucket historical activity rows or rewrite date-only partial dates.

```parity
ios: Core/Settings
android: core/settings
EngagementSettings <-> EngagementSettings
ReadingTimeZoneSynchronizer <-> ReadingTimeZoneSynchronizer
EngagementSettingsService <-> EngagementSettingsService
ios-only: EngagementSettingsRequest - Android constructs the typed-service PATCH payload inline
android-only: AppIconManager - platform launcher icon selection
android-only: AppPreferences - Android account-scoped and local preferences
```

PushSettingsModel uses the paired EngagementSettingsService for notification/changelog updates.
The existing ReadingTimeZoneSynchronizer is shared with reading operations, retaining its original
ProductRepository adapter and cache; this migration does not create a second timezone authority.

The root `AppSettings` counterpart owns language, appearance, launcher icon and the device's
one-time notification-prompt claim. Account reads that typed object through `LocalAppSettings`,
the Compose equivalent of SwiftUI's environment. Preference serialization and launcher component
activation remain Android adapters; their stored keys are retained for installed readers.
