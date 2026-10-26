# Account (Android)

The account feature mirrors `Features/Account` on iOS. `AccountTabView` receives the same typed inputs in the same order; it does not receive `BookclubUiState` or `BookclubActions`. Its components live under `feature/account/components`, matching the Swift `Components` slot.

| Owner | Responsibility |
| --- | --- |
| `AccountTabViewModel` | Profile/name/avatar requests, signed-in verification and confirmation state, password-reset mail, deletion, sign-out, and export recovery |
| `AccountExportService` / `AccountExportServicing` | Strict authenticated export GET/POST; format and mutation ID only, no editable delivery recipient |
| `core/auth/AuthService` | Typed access to the shell's existing `AuthRepository` and authoritative user/session generation; accepted-user, signed-out, and captured-account-deletion callbacks |
| `feature/push/state/PushSettingsModel` | Notification preferences, load/mutation/session lifetimes, changelog acknowledgement and sign-out fence |
| `core/settings/EngagementSettingsService` | Typed preferences/timezone/changelog transport; protection defaults remain server-owned |
| `AccountTabView` | Identity, profile, perks, security, optional notification/protection groups, preferences, legal, export, danger; account sheets and entry load |
| `components/AccountAvatarSheet` | Optimistic draft selection, failed-save rollback, accepted-save toast and dismissal |
| `AccountSheet` | Compose native modal/dismiss/scroll/IME adapter, with no account state or action routing |

`SessionViewModel` constructs the account/push owners and supplies the existing session callbacks. It does not mirror their fields into a global account state. Every authenticated session transition clears those feature lifetimes; accepted profile updates keep the same session generation. The same reading-timezone synchronizer serves reading and push opt-in; notification permission is supplied by the native runtime, and registration/consent durability remains in `PushInstallationSynchronizer`.

The old `AccountController`, `AccountExportController`, `PushController`, `AccountUiState`, and delegated `core/product/accountexport` transport are removed. The signed-out `AuthController`, `AccountVerificationController`, `AuthFormWriter`, and composition root still use the existing auth shell; that is a separate remaining ownership migration, not a platform requirement or an account-host parity exception.

Boundary proof is owned by `AccountTabViewModelTests`, `AccountExportServiceTests`, and `PushSettingsModelTests`. Existing transport, reading-timezone, and push-registration tests retain their distinct contracts. Native sheets, Activity permission delivery, and the shared shell still require integration compilation and device flows; a model unit pass does not establish those boundaries.
