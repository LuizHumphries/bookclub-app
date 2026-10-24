# Auth parity manifest (iOS <-> Android)

Signed-out screens live in `app-ios/Bookclub/Features/Auth/` and
`app-android/app/src/main/java/com/bookclub/app/feature/auth/`. Both sides use the same file-per-
component names; screens are `<Name>View.swift` <-> `<Name>Screen.kt`. Account state (`AccountViewModel`
on iOS, `AuthController` in `feature/account` on Android) is paired in `account.md`.

## Pairing

| iOS | Android | Props / slots |
| --- | --- | --- |
| `AccountLandingView` | `AccountLandingScreen` | model/state, `onNavigate` / actions, `sessionNotice`, legal access |
| `SignInView` | `SignInScreen` | model/state, `onNavigate`, `onReturnToLanding` |
| `CreateAccountView` | `CreateAccountScreen` | model/state, `onNavigate`, legal access |
| `PasswordResetRequestView` | `PasswordResetRequestScreen` | model/state; asks for the reset link |
| `VerificationInstructionsView` | `VerificationInstructionsScreen` | model/state; "check your inbox" after sign-up |
| `VerificationRecoveryView` | `VerificationRecoveryScreen` | model/state, `onReturnToSignIn`; resend from a failed link |
| `VerificationResultView` | `VerificationResultScreen` | `token`, model/state, `onDone`, `onRecover`; result of the verify-email link |
| `ResetPasswordView` | `ResetPasswordScreen` | `token`, model/state, `onDone`, `onRecover`; new password from the reset link |
| `EmailNotVerifiedView` | `EmailNotVerifiedScreen` | model/state, `onReturnToSignIn` |
| `AccountFooterLink` | `AccountFooterLink` | `prompt`, `action`, `onTap()` |
| `AuthEmailChip` | `AuthEmailChip` | `email` |

## Platform-only

- iOS `AccountInlineLink`: Android reuses the shared `ui/components/BookclubInlineLink`, which
  `feature/account/LegalLink` also uses.
- Android `AuthPageWithBack`: iOS uses the navigation bar back button.
- Android `AuthPresentation`: iOS `AccountViewModel` maps errors itself.
- Android `FormNotice`: iOS uses `BookclubNotice` inline.
- Android `ResendingIndicator`: iOS renders the spinner and pending text inline in the view.
- Android `BookclubHeroArtwork`: iOS shares it through `BookclubTheme`.

## Differences not aligned

- Android screens take `(state, copy, actions)`; iOS views take `(model, callbacks)` because iOS has
  one `AccountViewModel` behind all views.
- iOS `accessibilityIdentifier` and Android `testTag` carry the same identifiers.

```parity
ios: Features/Auth
android: feature/auth
AccountLandingView <-> AccountLandingScreen
SignInView <-> SignInScreen
CreateAccountView <-> CreateAccountScreen
PasswordResetRequestView <-> PasswordResetRequestScreen
VerificationInstructionsView <-> VerificationInstructionsScreen
VerificationRecoveryView <-> VerificationRecoveryScreen
VerificationResultView <-> VerificationResultScreen
ResetPasswordView <-> ResetPasswordScreen
EmailNotVerifiedView <-> EmailNotVerifiedScreen
AccountFooterLink <-> AccountFooterLink
AuthEmailChip <-> AuthEmailChip
ios-only: AccountInlineLink - Android uses the shared ui/components BookclubInlineLink
android-only: AuthPageWithBack - iOS uses the navigation bar back button
android-only: AuthPresentation - iOS AccountViewModel maps field errors itself
android-only: FormNotice - iOS renders BookclubNotice inline
android-only: ResendingIndicator - iOS renders the spinner and pending text inline
android-only: BookclubHeroArtwork - iOS shares the artwork through BookclubTheme
ios-only: BirthDatePicker - Android port lands in Phase 2.3 (docs/architecture/parity/age-gate.md)
ios-only: UnderAgeView - Android port lands in Phase 2.3 (docs/architecture/parity/age-gate.md)
```
