# Account (Android)

Package `com.bookclub.app.feature.account`; verbatim move of `AccountScreen.kt` and `LegalAccess.kt` (verify_split: 0 removed, 0 added), one composable per file.

| Composable | File |
| --- | --- |
| `AccountScreen` | `AccountScreen.kt` (state owner, about 270 lines) |
| `AccountDataExportGroup` | `AccountDataExportGroup.kt` (verified recipient, format picker, server status and cooldown) |
| `AccountExportController` | `AccountExportController.kt` (session-bound status restore and single request lifecycle) |
| `AccountExportApi`, `AccountExportRepository` | `core/product/accountexport/AccountExportApi.kt` (strict authenticated transport) |
| `IdentityHeader` (+ private `IdentityDetails`), `VerificationBadge` | same-named files (iOS names) |
| `ProfileGroup`, `SecurityGroup`, `PreferencesGroup`, `ChoiceRow` | same-named files |
| `NotificationsGroup`, `NotificationCategoryRow` | same-named files |
| `AccountSheet` | Host that dispatches to `EditNameSheet`, `ChangePasswordSheet`, `DeleteAccountSheet` (same-named files) |
| `LegalGroup`, `LegalAccessLinks`, `LegalLink` | same-named files |
| `openExternalDestination` | `ExternalDestination.kt` |

No behavior, copy, layout or accessibility change. The Literary page backdrop parity assertion now reads `feature/account/AccountScreen.kt`.
