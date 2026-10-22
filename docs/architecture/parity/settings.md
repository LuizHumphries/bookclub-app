# Shared settings parity (iOS and Android)

Account settings consumed across features live in iOS `Bookclub/Core/Settings/` and Android
`core/settings/`.

| Type | iOS | Android |
| --- | --- | --- |
| `EngagementSettings` | `Core/Settings/EngagementSettings.swift` | `core/settings/EngagementSettings.kt` |
| `EngagementSettingsService` | `Core/Settings/EngagementSettingsService.swift` | `BadgesApi` and `BadgesRepository` |

The Android API and repository expose the same settings operations; its PATCH request is built
in `BadgesRepository`.

```parity
ios: Core/Settings
android: core/settings
EngagementSettings <-> EngagementSettings
ios-only: EngagementSettingsService - Android exposes these operations through BadgesApi and BadgesRepository
ios-only: EngagementSettingsRequest - Android builds the PATCH payload in BadgesRepository
android-only: AppIconManager - platform launcher icon selection
android-only: AppPreferences - Android account-scoped and local preferences
android-only: ProfileImageStore - local profile-image storage
```
