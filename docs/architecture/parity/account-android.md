# Account (Android)

Package `com.bookclub.app.feature.account`; verbatim move of `AccountScreen.kt` and `LegalAccess.kt` (verify_split: 0 removed, 0 added), one composable per file.

| Composable | File |
| --- | --- |
| `AccountScreen` | `AccountScreen.kt` (state owner, about 270 lines) |
| `NotificationsSettings`, `NotificationSettingSwitch` | same-named files |
| `AccountIdentity`, `AccountVerificationBadge`, `AccountSheet` | same-named files |
| `LegalAccessLinks`, `LegalLink`, `AccountLegalGroup` | same-named files |
| `openExternalDestination` | `ExternalDestination.kt` |

No behavior, copy, layout or accessibility change. The Literary page backdrop parity assertion now reads `feature/account/AccountScreen.kt`.
