# Push parity manifest (iOS)

iOS push, engagement-settings and notification-permission code lives in
`app-ios/Bookclub/Features/Push/`. It was split from `PushNotifications.swift` (1483 lines) and
`PushPayload.swift`. Type names are unchanged. Members that were `private` and are now used by
extensions in other files are internal (`PushInstallationSynchronizer` storage and helpers, and
`PushSettingsModel` storage). `isSignOutInProgress` keeps `private(set)` because every writer stays
in `PushSettingsModel.swift`. The `#if STAGING` Firebase code keeps the same conditions.
There is no UI in this feature, so verification relies on the unit tests.

## Models, services and state

| Type | File |
| --- | --- |
| `PushDestination`, `PushPayload` | `Models/<Type>.swift` |
| `PushSyncResult`, `PushSyncModelError`, `PushInstallationError`, `EngagementSettings`, `PushInstallationRequest`, `PushDeleteInstallationRequest`, `EngagementSettingsRequest` | `Models/<Type>.swift` |
| `Notification.Name` push names | `Models/Notification+PushNames.swift` |
| `PushCredentialStore`, `KeychainPushCredentialStore`, `InMemoryPushCredentialStore` | `Services/<Type>.swift` |
| `PushInstallationIDProviding`, `UnavailablePushInstallationIDProvider`, `FirebasePushInstallationIDProvider` (STAGING) | `Services/<Type>.swift` |
| `PushInstallationSynchronizer` (storage, init, consent, enable/disable/synchronize) | `Services/PushInstallationSynchronizer.swift` |
| `PushInstallationSynchronizer` upsert, delete, journal, operation gate | `Services/PushInstallationSynchronizer+Synchronize/+Remove/+Journal/+OperationGate.swift` |
| `EngagementSettingsService`, `NotificationPermissionRuntime` | `Services/<Type>.swift` |
| `PushNotificationCoordinator` (STAGING and fallback variants) | `PushNotificationCoordinator.swift` |
| `BookclubAppDelegate` | `BookclubAppDelegate.swift` |
| `PushSettingsModel` (storage, init, sign-out) | `State/PushSettingsModel.swift` |
| `PushSettingsModel` load, changelog acknowledge, preference setters, update helpers | `State/PushSettingsModel+Load/+Changelog/+Preferences/+Updates.swift` |
| `FirstLaunchNotificationPermissionCoordinator`, `NotificationPermissionPromptEnvironment`, `NotificationObserverToken` | `State/<Type>.swift` |
| `ChangelogPresentationState`, `ChangelogPresentationGate`, `ChangelogPresentation` | `Features/WhatsNew/State/` and `Models/` (they belong to the release-note modal) |

## iOS and Android differences noticed (not fixed)

- Android mirrors this under `core/push` and `core/settings`; the two were not compared line by
  line in this pass.
- The release-note presentation state is owned by `PushSettingsModel` on iOS (it shares the
  signed-in session gate), so its types sit in `Features/WhatsNew` while the model stays here.
