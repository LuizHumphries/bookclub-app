# Account and Auth controller (Android)

`SessionViewModel` delegates the profile, email-verification, password and delete-account flows and the signed-out auth forms (sign in, create account, password reset, field updates, validation, error mapping) to `feature/account/AccountController`. Account and Auth share the form state, submission flags and error mapping, so they live in one controller.

- Moved verbatim with the same private member names (`mutableState`, `viewModelScope`, `updateAccountState`, `resendCooldownJob`, `authScreenGeneration`, `passwordResetRequestInFlight`). The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
- `applyAuthResult` (the session lifecycle reset that touches every feature) and `installAuthenticatedUser` stay in the ViewModel and reach the controller through the small `AccountHost` interface.
- verify_split against `HEAD` (`--ignore-visibility`): 0 removed; added lines are only constructor, delegate and wiring declarations.
