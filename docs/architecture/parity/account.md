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
| `AccountLandingView`, `SignInView`, `CreateAccountView`, `PasswordResetView`, `EmailVerificationView`, `EmailNotVerifiedView` | `Features/Auth/<Type>.swift` | unchanged |
| `AccountInlineLink`, `AccountFooterLink` | `Features/Auth/Components/` | unchanged |

`NotificationCategoryRow` replaces three copies of the same switch row. The master-switch guard is
kept in the leaf through `acceptsChange`, and each caller supplies only the model mutation.

## iOS and Android differences noticed (not fixed)

- Android splits sign-in, sign-up, reset and verification into separate screens
  (`feature/auth/*Screen.kt`); iOS keeps one `AccountViewModel` behind all six auth views.
- Android hosts the auth-link result screens in `VerificationResultScreen`; iOS still has
  `VerificationRecoveryView` inside `ContentView.swift` until the app shell moves.
- The email capsule chip is repeated in `EmailVerificationView` and `EmailNotVerifiedView`. It was
  left inline because the accessibility dump must stay identical.
- Android groups the legal links in `AccountLegalGroup`; iOS uses both `LegalGroup` and
  `LegalAccessLinks` (the latter is also used on the landing screen).
