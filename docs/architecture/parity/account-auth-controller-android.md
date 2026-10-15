# Account and Auth controllers (Android)

`SessionViewModel` stays a facade; the former 713-line `AccountController` is split by responsibility in `feature/account` and is no longer baselined. `AccountControllers` is the composition root the ViewModel builds once.

| Type | Owns |
| --- | --- |
| `AccountController` | profile name and image, password change, account deletion |
| `AccountVerificationController` | send and resend verification email with cooldown, retry, confirm email |
| `AuthController` | sign in, create account, password reset, auth form field updates, reset-link opening |
| `AuthFormWriter` | shared auth form writes (`fail`, `setSubmitting`, `beginSubmission`, `updateField`, `validEmail`) and the screen fences `authScreenGeneration`, `passwordResetRequestInFlight` (not a controller; injected) |
| `AuthMessages` | maps auth and API failures to product copy (not a controller; injected) |

- Members moved verbatim with the same names. The only text changes are call-site qualification (`authMessages.`, `authForm.`) and `private` to `internal` on the shared collaborators' members.
- `applyAuthResult` and `installAuthenticatedUser` stay in the ViewModel and reach the controllers through `AccountHost`.
- The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
