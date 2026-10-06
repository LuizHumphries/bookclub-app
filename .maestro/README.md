# Native authentication flows

These flows use the local synthetic API in `scripts/maestro/fixture_server.py`.
They never sign into a real account or contact a real mailbox. Every route uses
the `bookclub://auth/...` scheme so iOS and Android can exercise the same link
handling without depending on store association files.
The suite covers credential and session authentication journeys.

## Flow map

| Flow | Coverage |
| --- | --- |
| `auth.sign-in-validation-and-signup-202.yaml` | Empty sign-in validation; accepted create-account request remains signed out and keeps the destination email. |
| `auth.sign-in-invalid-then-success.yaml` | Wrong credentials stay on sign-in; corrected credentials enter the shell. |
| `auth.email-not-verified.yaml` | `EMAIL_NOT_VERIFIED` handoff; waits through `Retry-After`, successfully resends, and keeps the session signed out. |
| `auth.signup-validation-and-retry.yaml` | Required name, email format, password length, confirmation match, signup server failure, and successful retry. |
| `auth.email-verification-resend-retry.yaml` | Resend from signup instructions; recover from a server failure and receive the accepted response. |
| `auth.verify-link-retry.yaml` | Cold verification link; transport failure and retry; successful confirmation returns to sign-in. |
| `auth.verify-link-expired-and-invalid.yaml` | Expired and malformed verification links; request a new link from the recovery form. |
| `auth.verify-link-replacement.yaml` | A second link replaces the first while its invalid response is delayed. |
| `auth.password-reset-request.yaml` | Known and unknown addresses receive identical non-enumerating success copy. |
| `auth.password-reset-request-retry.yaml` | Recover from a failed reset-request call and receive accepted instructions. |
| `auth.reset-link-retry-success.yaml` | Reset-link transport retry; successful reset; sign in with the new password. |
| `auth.reset-link-terminal-states.yaml` | Confirmation mismatch plus expired and malformed reset links with recovery. |
| `auth.restore-and-shell.yaml` | Restore a valid stored session, relaunch into the shell, and sign out normally. |
| `auth.current-bearer-401.yaml` | Current session expires; relaunch returns to landing without the shell. |
| `auth.sign-out-expired-session.yaml` | Sign-out receives `401` because the server session is already gone; local session still clears. |
| `auth.account-email-verification.yaml` | Existing unverified session requests a confirmation email; retry after server failure. |
| `auth.account-password-reset.yaml` | Account Security sends a reset link instead of collecting a new password in-app; recovers from a server failure and succeeds on retry. |
| `auth.delete-account.yaml` | Empty password validation, wrong-password response, Club ownership rejection, and successful deletion. |
| `home.stat-navigation.yaml` | Home stat tiles open the Library on On the go, Want to read, and Finished (iOS and Android). |
| `club.stat-navigation.yaml` | Club Members tile opens the roster screen and Back returns to Club detail (iOS and Android). |
| `community.rating-and-notes.yaml` | Search shows the Bookclub community rating (1 voter, 12 voters); detail shows anonymous reader notes, a restricted placeholder, Report, and Show more pagination (iOS and Android). |
| `community.absent.yaml` | A book with no community rating or notes shows no community rating on the card or detail and no notes block (iOS and Android). |

All 18 authentication flows carry the `smoke` tag and can be selected one at a
time. `helpers/sign-in-form.yaml` is a shared subflow and is not a standalone
smoke test.

## Coverage limits

- `auth.storage.memory-only` requires forcing iOS Keychain or Android Keystore
  writes to fail. The current Maestro fixture has no safe storage-failure
  injection, so keep that case in the platform auth tests.
- Email delivery is external. The signup flow verifies the neutral instructions
  screen and resend behavior; it does not claim a mailbox received a message.
- Link routing is tested through the custom URL scheme. HTTPS Universal Link and
  Android App Link association depends on signed host configuration and is not
  simulated here.
- Account profile name and photo edits through `PATCH /v1/auth/account` are
  separate profile-maintenance paths and are not part of this authentication
  suite.
- The `signed-in-unverified` fixture represents an already-established session
  whose account still needs verification. New sign-ins with an unverified email
  use the dedicated signed-out handoff flow.

The flows and fixtures are prepared for individual device runs. They have not
been run against a simulator or emulator in this change.
