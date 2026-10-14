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

## Android layout

Android push lives in `app-android/app/src/main/java/com/bookclub/app/feature/push/`, moved from
`core/push` and `feature/push/PushController.kt` with only package, import and manifest/ProGuard
wiring edits. Folder slots match iOS (`models/`, `services/`, `state/`). Renames to mirror iOS:
`PushTokenSynchronizer` -> `PushInstallationSynchronizer`, `PushTokenSyncResult` -> `PushSyncResult`,
`InstallationIdProvider` -> `PushInstallationIDProviding`, `FirebaseInstallationIdProvider` ->
`FirebasePushInstallationIDProvider`. `PushDestination`, `PushSessionBinding` and the ID-provider
interface were split into their own files (one type per file). Tests moved to
`src/test/.../feature/push/{models,services}`. The Android `PushController` (iOS
`PushSettingsModel`) carries the engagement settings, consent and changelog-acknowledge logic;
`EngagementSettings` lives in `core/product/changelog` on Android and is not part of this package.
There is no push UI on either platform.

## iOS and Android differences (recorded, not fixed)

- iOS `PushInstallationSynchronizer` is split into `+Synchronize/+Remove/+Journal/+OperationGate`
  extensions; Android keeps it in one file (429 lines).
- iOS `PushSettingsModel` is split into `+Load/+Changelog/+Preferences/+Updates`; Android
  `PushController` stays one file.
- iOS request/error models (`PushInstallationRequest`, `EngagementSettingsRequest`, errors) and the
  `PushCredentialStore` family have no Android file: Android builds the JSON inline in the
  synchronizer and uses `core/security` `CredentialStore`.
- The release-note presentation state is owned by `PushSettingsModel` on iOS (it shares the
  signed-in session gate), so its types sit in `Features/WhatsNew` while the model stays here.

## Component pairing (iOS <-> Android)

Machine-readable pairing checked by `scripts/architecture/check_component_parity.py`. Names are
file stems.

```parity
ios: Features/Push
android: feature/push
PushNotificationCoordinator <-> BookclubMessagingService
PushSettingsModel <-> PushController
PushPayload <-> PushPayload
PushDestination <-> PushDestination
PushSyncResult <-> PushSyncResult
PushInstallationSynchronizer <-> PushInstallationSynchronizer
PushInstallationIDProviding <-> PushInstallationIDProviding
FirebasePushInstallationIDProvider <-> FirebasePushInstallationIDProvider
ios-only: BookclubAppDelegate - UIKit delegate hook for APNs registration; Android registers BookclubMessagingService through the manifest
android-only: PushSessionBinding - Android passes the session identity to the synchronizer as a value; iOS reads it from the session gate
```
