# Account and Auth parity manifest (iOS)

iOS account and sign-in code now lives in `app-ios/Bookclub/Features/Account/`, `Features/Auth/`
and `Core/Auth/`. Type names are unchanged from the pre-split `AccountTabView.swift`,
`AccountViews.swift`, `AccountViewModel.swift`, `AuthService.swift` and `AuthTokenStore.swift`.
Types that were `private` are now internal because they live in their own files, and the
`AccountViewModel` stored properties and helpers lost `private` so its extensions can reach them.
Closure props end in `()`.

## Models, service and state

| Type | File |
| --- | --- |
| `AccountField`, `AccountRoute`, `AuthLinkResultState` | `Features/Auth/Models/<Type>.swift` |
| `AccountViewModel` (stored state, `init`, `normalizedEmail`, `clearFeedback`) | `Features/Auth/State/AccountViewModel.swift` |
| `AccountViewModel` validation (`validateSignIn`, `validateCreateAccount`, `validatePasswordReset`, `isValidEmail`, `fail`) | `Features/Auth/State/AccountViewModel+Validation.swift` |
| `AccountViewModel` password reset (`requestPasswordReset`, `begin/replacePasswordReset`, `resetPassword`) | `Features/Auth/State/AccountViewModel+PasswordReset.swift` |
| `AccountViewModel` email verification (`resendEmailVerification`, `begin/replace/confirm/retryEmailVerification`, cooldown, result state) | `Features/Auth/State/AccountViewModel+EmailVerification.swift` |
| `AccountViewModel` sign-in and sign-up (`signIn`, `createAccount`, error message mapping) | `Features/Auth/State/AccountViewModel+SignIn.swift` |
| `AccountViewModel` screen lifecycle (`leaveScreen`, `screenDidDisappear`, `reset`, `fieldDidChange`) | `Features/Auth/State/AccountViewModel+Lifecycle.swift` |
| `AccountTabViewModel` | `Features/Account/AccountTabViewModel.swift` (310 lines, moved whole) |
| `AuthService` | `Core/Auth/AuthService.swift` |
| `AuthUser`, `AuthUserEnvelope`, `SignOutScope`, `AuthServiceError`, `AuthRestoreState` | `Core/Auth/Models/<Type>.swift` |
| Auth request bodies (`SignInRequest`, `SignUpRequest`, ...), `UpdateAccountRequest` | `Core/Auth/Requests/` |
| `AuthTokenStore`, `AuthTokenStoreError`, `KeychainTokenStore`, `ResilientTokenStore` | `Core/Auth/Tokens/` |
| `PendingMutation*` types and `KeychainPendingMutationJournal` | `Core/Auth/PendingMutations/<Type>.swift` |

## UI components

| Type | File | Props |
| --- | --- | --- |
| `AccountTabView` | `Features/Account/AccountTabView.swift` | environment models |
| `IdentityHeader` | `Components/IdentityHeader.swift` | `user`, `copy` |
| `VerificationBadge` | `Components/VerificationBadge.swift` | `isVerified`, `copy` |
| `ProfileGroup` | `Components/ProfileGroup.swift` | `user`, `copy`, `model`, `badges`, `onOpenBadges()` |
| `PhotoPickerLabel` | `Components/PhotoPickerLabel.swift` | `title` |
| `EditNameSheet`, `ChangePasswordSheet`, `DeleteAccountSheet` | `Components/` | `model` (+ `email`) |
| `SecurityGroup` | `Components/SecurityGroup.swift` | `copy`, `model`, `isEmailVerified` |
| `NotificationsGroup` | `Components/NotificationsGroup.swift` | `copy`, `model` |
| `NotificationCategoryRow` (new) | `Components/NotificationCategoryRow.swift` | `title`, `isOn`, `copy`, `notificationsEnabled`, `acceptsChange`, `interactionReady`, `opacity`, `onChange()` |
| `PreferencesGroup`, `ChoiceRow` | `Components/` | `copy` / `title`, `note`, `options` slot |
| `LegalGroup`, `LegalAccessLinks` | `Components/` | `copy`, `legalAccess` (+ `introductoryText`) |
| `AccountExportService`, `AccountExportRequest` | `Features/Account/AccountExportService.swift` | authenticated status/request transport; no recipient parameter |
| `AccountDataExportGroup` | `Features/Account/Components/AccountDataExportGroup.swift` | verified address, server status/cooldown, format choice |
| Auth views and leaves | `Features/Auth/` | see `auth.md` |

`NotificationCategoryRow` replaces three copies of the same switch row. The master-switch guard is
kept in the leaf through `acceptsChange`, and each caller supplies only the model mutation.

The native legal-link components localize only recognized `/privacy` and `/terms` paths on the
configured API's HTTPS origin. English uses the `/en` routes; Portuguese uses the base routes.
Versioned Terms preserve their SHA-256 `version` query. Custom paths and external destinations stay
as configured, and missing or invalid destinations remain unavailable rather than falling back to
an inferred host.

## iOS and Android differences noticed (not fixed)

- Android splits sign-in, sign-up, reset and verification into separate screens
  (`feature/auth/*Screen.kt`); iOS keeps one `AccountViewModel` behind all the auth views (pairing in `auth.md`).
- Android groups the legal links in `AccountLegalGroup`; iOS uses both `LegalGroup` and
  `LegalAccessLinks` (the latter is also used on the landing screen).

## Component pairing (iOS <-> Android)

Machine-readable pairing checked by `scripts/architecture/check_component_parity.py`. Names are file
stems. Android renamed `AccountIdentity`, `AccountVerificationBadge`, `NotificationsSettings` and
`AccountLegalGroup` to the iOS names, and extracted `ProfileGroup`, `SecurityGroup`,
`PreferencesGroup`, `ChoiceRow`, `NotificationCategoryRow` and the three sheet bodies out of
`AccountScreen` and `AccountSheet`. The Android auth controllers live next to the account
composition root; their iOS counterpart is `AccountViewModel` in `Features/Auth/State` (see `auth.md`).

```parity
ios: Features/Account
android: feature/account
AccountTabView <-> AccountTabView
IdentityHeader <-> IdentityHeader
VerificationBadge <-> VerificationBadge
ProfileGroup <-> ProfileGroup
SecurityGroup <-> SecurityGroup
NotificationsGroup <-> NotificationsGroup
ProtectionsGroup <-> ProtectionsGroup
NotificationCategoryRow <-> NotificationCategoryRow
PreferencesGroup <-> PreferencesGroup
ChoiceRow <-> ChoiceRow
LegalGroup <-> LegalGroup
LegalAccessLinks <-> LegalAccessLinks
EditNameSheet <-> EditNameSheet
ChangePasswordSheet <-> ChangePasswordSheet
DeleteAccountSheet <-> DeleteAccountSheet
AccountTabViewModel <-> AccountController
AccountDataExportGroup <-> AccountDataExportGroup
ios-only: AccountExportService - Android's equivalent transport is in core/product/accountexport
AccountAvatarSheet <-> AccountAvatarSheet
android-only: AccountExportController - iOS keeps this request lifecycle in AccountTabViewModel
android-only: AccountSheet - one ModalBottomSheet host that dispatches ProductSheet; iOS presents each sheet with .sheet modifiers
android-only: LegalLink - Android row leaf for the legal links list; iOS builds the rows with a private legalRow helper
android-only: ExternalDestination - Android intent launcher for external URLs; iOS uses openURL
android-only: AccountHost - Android controller host interface; iOS models call the stores directly
android-only: AccountControllers - Android composition root of the account and auth controllers
android-only: AccountVerificationController - Android email verification controller; iOS keeps it in AccountViewModel (Features/Auth/State)
android-only: AuthController - Android sign-in and sign-up controller; iOS counterpart is AccountViewModel (Features/Auth/State)
android-only: AuthFormWriter - Android auth form state writer; iOS AccountViewModel mutates its own fields
android-only: AuthMessages - Android auth error copy mapping; iOS maps messages inside AccountViewModel+SignIn
AccountPerksGroup <-> AccountPerksGroup
```

The data-export group follows Legal and precedes the final Account/danger group on
both platforms. Both use the same `account.data-export.*` accessibility/test IDs,
display the server-verified address without an editable recipient, restore the
request and cooldown on account entry, and disable repeat requests while the
request is processing or the server cooldown is active. A failed POST refreshes
status before the UI can offer another request; if both the POST and status read
fail, the original attempt stays unresolved and the UI offers a GET-only status
check. Processing requests also expose a manual status check, with no automatic
polling. Both platforms fence older status reads from newer mutations and show
the same server status/cooldown copy. The export action is disabled while status
recovery is required, including when a new server status is unknown. An
authoritative GET resolves an unknown status; only a missing request or known
terminal statuses can admit another mutation. After `delivery_unknown`, it follows
the server cooldown and can create a new mutation only after that cooldown expires.
Both groups schedule one cancellable refresh at `nextAllowedAt`, so a screen left
open enables the action at the deadline without polling.

Phase 2.12 authoritative `Components/AccountPerksGroup.swift` inputs, in order:
`canOpenRetrospectiva: Bool`, `canImportLibrary: Bool`, `copy: BookclubCopy`,
`onOpenRetrospectiva: () -> Void`, `onOpenLibraryImport: () -> Void`. The group appears after
Profile/before Security, with Retrospectiva then Goodreads import rows and one divider only
when both are visible. Empty group/header omitted. Exact tags: `account.retrospectiva.open`,
`account.import-goodreads.open`; copy: `accountPerksSectionTitle`, `retrospectivaTitle`,
`libraryImportTitle`. Standard BookclubSettingsGroup/Row components on both platforms. Android
uses native Compose settings-group and row adapters while preserving shared inputs, order,
empty-state behavior, test tags, and copy keys.
