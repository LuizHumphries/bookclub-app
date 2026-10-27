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
| `AccountTabViewModel` | `Features/Account/AccountTabViewModel.swift` |
| `AuthService` | `Core/Auth/AuthService.swift` |
| `AuthUser`, `AuthUserEnvelope`, `SignOutScope`, `AuthServiceError`, `AuthRestoreState` | `Core/Auth/Models/<Type>.swift` |
| Auth request bodies (`SignInRequest`, `SignUpRequest`, ...), `UpdateAccountRequest` | `Core/Auth/Requests/` |
| `AuthTokenStore`, `AuthTokenStoreError`, `KeychainTokenStore`, `ResilientTokenStore` | `Core/Auth/Tokens/` |
| `PendingMutation*` types and `KeychainPendingMutationJournal` | `Core/Auth/PendingMutations/<Type>.swift` |

## UI components

| Type | File | Props |
| --- | --- | --- |
| `AccountTabView` | `Features/Account/AccountTabView.swift` | typed user/model/push/badges/perk callbacks; shared settings/copy/toast environment |
| `IdentityHeader` | `Components/IdentityHeader.swift` | `user`, `copy` |
| `VerificationBadge` | `Components/VerificationBadge.swift` | `isVerified`, `copy` |
| `ProfileGroup` | `Components/ProfileGroup.swift` | `user`, `copy`, `model`, `badges`, `onOpenBadges()` |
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

## Remaining signed-out auth scope

Android's existing sign-in, sign-up, reset and verification controllers still use the auth shell;
iOS owns those lifetimes in `Features/Auth/State/AccountViewModel`. That separate ownership gap is
recorded in `account-auth-controller-android.md`; it is not an authenticated Account host exception.
The legal groups and links now have same-named, typed counterparts in Account Components.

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
AccountTabViewModel <-> AccountTabViewModel
AccountDataExportGroup <-> AccountDataExportGroup
AccountExportService <-> AccountExportService
AccountAvatarSheet <-> AccountAvatarSheet
android-only: AccountSheet - native ModalBottomSheet, scroll/IME and dismiss environment adapter; account state and sheet selection stay in paired model/view
android-only: LegalLink - Android row leaf for the legal links list; iOS builds the rows with a private legalRow helper
android-only: ExternalDestination - Android intent launcher for external URLs; iOS uses openURL
android-only: AccountHost - existing signed-out AuthController session callbacks; authenticated account ownership moved to AccountTabViewModel and typed AuthService
android-only: AccountControllers - existing signed-out authentication composition root; no authenticated account/profile/export state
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

## Authenticated host ownership

`AccountTabView` and every paired component now accept the same feature inputs as Swift. Android
uses shared `LocalAppSettings`, localized `BookclubCopy`, `LocalBookclubToasts`, and a native dismiss
environment. `AccountTabViewModel` owns account/export lifetimes; no AccountUiState copy or
BookclubActions bundle crosses this host. `AuthService` reads one shell-authoritative identity and
session generation and uses the existing authenticated transport. Accepted profile responses update
that identity; deleting removes the captured account import-recovery key before clearing identity.
Ordinary logout retains that account's resumable import ID.

Avatar draft selection belongs to the sheet on both platforms: update immediately, restore the
previous draft after a failed save, then toast and dismiss only after accepted success. Name save
closes without a success toast. Optional push/badges dependencies and all perk navigation callbacks
are explicit inputs; capacity policies do not live in the account host.

Remaining signed-out auth-controller layering is recorded separately in
`account-auth-controller-android.md`; it is historical code awaiting its own ownership migration,
not an unavoidable Android adapter.


## Sheet mutation task lifetime

DeleteAccountSheet, EditNameSheet, AccountAvatarSheet and ChangePasswordSheet launch their asynchronous button work in the existing native session task scope, matching their Swift unstructured Tasks. AccountTabView uses the same scope for sign-out and its explicit export-status refresh; its keyed startup LaunchedEffect remains composition-cancellable, matching the source view task. Cancel, swipe and Back retain their source behavior; dismissing a sheet does not cancel an already submitted account DELETE, profile PATCH or reset-link request. The typed Account model/Auth service still own current-account/session publication fences and cleanup. No second session owner or disabled-dismissal variant is introduced.

Two distinct native runtime regressions use the actual rendered Account root/sheet and real SessionViewModel/AuthRepository transport. It holds an accepted204 DELETE response, cancels/disposes the sheet through its visible action, then releases the response and checks signed-out UI, cleared canonical account scope and a fresh real owner's inability to restore credentials. A second case holds accepted sign-out, switches through the actual Library tab, then verifies session/credential cleanup after release. Their pre-fix controls restore only the corresponding DeleteAccountSheet or AccountTabView composition scope. This new proof is authored; compiler/device execution remains pending the candidate gate. Existing model/service coverage owns the sibling command details, without duplicating this lifetime scenario four times.

Preferences was inspected and left unchanged: Android AppSettings.setIcon invokes the native synchronous PackageManager alias operation and updates its projection without suspending after launch. It has no confirmed in-flight HTTP/accepted-response cancellation gap corresponding to these four sheets.


AccountSheet explicitly exports descendant Compose test tags as native resource IDs within its separate modal window, matching Swift's existing avatar/edit/delete/password identifiers. The shared Avatar flow exposed the missing bridge: the picker was visibly open but the OS hierarchy had no avatar-preset IDs. The identifier names and flow remain unchanged; a fresh OS-level rerun is required for the repaired artifact.
