# Native Maestro flows

These flows use the local synthetic API in `scripts/maestro/fixture_server.py`.
They never sign into a real account or contact a real mailbox. Every route uses
the `bookclub://auth/...` scheme so iOS and Android can exercise the same link
handling without depending on store association files.
The suite covers credential and session authentication journeys plus Account
Settings export.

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
| `auth.terms-reload-clears-acceptance.yaml` | Sign-up answers `409 TERMS_VERSION_OUTDATED`; the form clears the old acceptance while the revised Terms load (the fixture holds the reload until the flow releases it), the reloaded toggle is unchecked (Android submit disabled), and only the re-accepted revised version is sent on retry (iOS and Android). |
| `reading.offset-timezone-keeps-account-zone.yaml` | Device runs in the offset-only zone `GMT+05:30` (debug launch argument); signing in and saving progress keeps the account's `Asia/Kolkata` reading zone and never sends a timezone PATCH (iOS and Android). |
| `home.stat-navigation.yaml` | Home stat tiles open the Library on On the go, Want to read, and Finished (iOS and Android). |
| `home.streak-calendar.yaml` | Home shows the streak calendar section (streak line, month calendar with read-day marks, summary above the month selector, info button opening the reading-volume sheet); previous month pages back, next month is inert on the current month (iOS and Android). |
| `club.stat-navigation.yaml` | Club Members tile opens the roster screen and Back returns to Club detail (iOS and Android). |
| `community.rating-and-notes.yaml` | Search shows the Bookclub community rating (1 voter, 12 voters); detail shows anonymous reader notes, a restricted placeholder, Report, and Show more pagination (iOS and Android). |
| `community.absent.yaml` | A book with no community rating or notes shows no community rating on the card or detail and no notes block (iOS and Android). |
| `book.review.yaml` | Library book: "Write your review" opens the Review editor (2,000-character counter, "Share anonymously" toggle), saves, then Edit review reopens it (iOS and Android). |
| `reading.page-reaction.yaml` | Page reaction composer has the emoji slot and 200-character counter and no media picker; a text reaction publishes (iOS and Android). |
| `badges.detail-sheet.yaml` | Account → Badges: tapping a collection tile opens its detail sheet, Close dismisses it, and the same tile reopens it (iOS and Android). |
| `account.avatar-preset.yaml` | Account avatar opens the preset picker (24 presets plus "Use initials") and choosing one returns to the account (iOS and Android). |
| `account.retrospectiva.yaml` | Opens the unlocked annual recap, checks story pages and identity-off preview, opens the native share chooser, and confirms lapsed access preserves 2024 (iOS and Android). |
| `account.import-goodreads.yaml` | Selects a synthetic CSV through the platform document picker, resolves one unmatched row, skips another, and verifies completion (iOS and Android). |
| `library.stats.yaml` | Checks that Reading Stats stays absent from Library with or without the perk (iOS and Android). |
| `auth.signup-age-gate.yaml` | Create account opens on the birth-date step (Continue disabled until month and year are chosen); an under-16 sign-up shows the calm `auth.under-age` screen and returns to the start (iOS; Android in 2.3). |
| `account.age-confirm.yaml` | A signed-in account with age required is blocked by the confirm-birth-date sheet until a month and year are submitted, then reaches the shell (iOS; Android in 2.3). |
| `account.data-export.yaml` | Account Settings shows a seeded sent status and short cooldown, keeps format choice closed before the deadline, then enables it at expiry and restores the new sent status/cooldown after relaunch. Before another flow resets fixture state, it verifies exactly one authenticated JSON POST with a valid mutation UUID (iOS and Android; no real email). |

Every flow carries the `regression` tag and a `platform-ios` and/or
`platform-android` tag; the authentication flows also carry `smoke`. Flows can
be selected one at a time. `helpers/*.yaml` (`sign-in-form`, `reveal`) are shared
subflows and are not standalone tests. `helpers/reveal.yaml` scrolls an element
(`TARGET`) into view; use it before tapping a submit button that the soft
keyboard may cover.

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
- A Terms reload caused by a language change while Create account is open is not
  reachable before sign-in (the app language is fixed for the pre-auth screens),
  so that race stays in the platform auth tests. The Maestro flow covers the
  reachable reload, after `TERMS_VERSION_OUTDATED`.
- The `signed-in-unverified` fixture represents an already-established session
  whose account still needs verification. New sign-ins with an unverified email
  use the dedicated signed-out handoff flow.

## Running the flows

Requirements: Maestro 2.10.0, JDK 17 (`JAVA_HOME`, defaults to Homebrew
`openjdk@17`), Xcode for iOS, and the Android SDK platform-tools for Android.
Both runners start their own fixture server, build and install the debug app,
run the selected flows, and write results under `artifacts/maestro/<platform>/`
(override with `MAESTRO_ARTIFACT_DIR`).

```sh
scripts/maestro/run-ios.sh        # needs Xcode; creates a disposable simulator
scripts/maestro/run-android.sh    # needs a running emulator
```

### Choosing what to run

| Variable | Effect |
| --- | --- |
| `MAESTRO_SUITE=smoke` | Default. Flows tagged `smoke` for the platform. |
| `MAESTRO_SUITE=regression` | The full regression: every flow for the platform. |
| `MAESTRO_FLOW=a,b` | Only these flows (names with or without `.yaml`). Overrides the suite. |
| `MAESTRO_SINCE=<git-ref>` | Only flows touched since the ref (committed, staged, unstaged, untracked). Defaults the suite to `regression`. |

`MAESTRO_SINCE` widening: a changed `helpers/*` file selects every flow that
references it. A change to `.maestro/config.yaml`, `scripts/maestro/fixture_server.py`
or `scripts/maestro/*.js` selects every eligible flow. App-code changes are not
mapped to flows; name the flows with `MAESTRO_FLOW` for those. Preview a
selection with `scripts/maestro/select-flows.sh <ios|android> --since origin/dev`.

```sh
MAESTRO_SINCE=origin/dev scripts/maestro/run-ios.sh              # only what this branch touches
MAESTRO_FLOW=home.stat-navigation scripts/maestro/run-android.sh # one flow
MAESTRO_SUITE=regression scripts/maestro/run-ios.sh              # full iOS regression
```

### Fast iterations and parallel runs

Reuse devices and builds, and give each platform its own fixture port so iOS and
Android run at the same time on separate devices:

```sh
# one-time: boot your own simulator and emulator
xcrun simctl create harness-ios com.apple.CoreSimulator.SimDeviceType.iPhone-17-Pro <runtime id>
emulator -avd <avd> -memory 4096 ...    # see Android setup below

# build once per FIXTURE_PORT (the API URL is baked into the app), then skip builds
IOS_DEVICE_ID=<udid> FIXTURE_PORT=38791 MAESTRO_DERIVED_DATA=$HOME/maestro-dd \
  MAESTRO_SUITE=regression scripts/maestro/run-ios.sh &
ANDROID_DEVICE_ID=emulator-5554 FIXTURE_PORT=38792 \
  MAESTRO_SUITE=regression scripts/maestro/run-android.sh &
wait

# later runs on the same ports: no rebuild
MAESTRO_SKIP_BUILD=1 IOS_DEVICE_ID=<udid> FIXTURE_PORT=38791 MAESTRO_DERIVED_DATA=$HOME/maestro-dd \
  MAESTRO_SINCE=origin/dev scripts/maestro/run-ios.sh
```

- `IOS_DEVICE_ID` reuses an existing simulator; it is never shut down or deleted.
  Without it the runner creates and deletes a disposable one.
- `ANDROID_DEVICE_ID` selects the emulator when several are attached.
- `MAESTRO_SKIP_BUILD=1` reuses the installed app. The app must have been built
  for the same `FIXTURE_PORT`; `MAESTRO_DERIVED_DATA` keeps the iOS build between runs.
- Flows reset app state with `clearState`, and the fixture resets per flow, so no
  per-flow reboot is needed. Reboot a simulator only after a Maestro driver
  crash (`DeviceServerDiedException`); force-stopping `dev.mobile.maestro` and
  `dev.mobile.maestro.test` on the device is usually enough.
- A flow's fixture scripts read the `FIXTURE_PORT` global that the runners pass
  with `-e`, so parallel runs never share fixture state.

### iOS setup notes

- The runner pins the simulator to `en-US` (restarting it once if needed). Many
  flows assert English copy and a simulator that inherits a Portuguese host
  locale renders Portuguese, which showed up as unrelated text assertion
  failures and as dialogs that appeared to cascade into later flows.
- iOS does not expose the `tab.library.content` container identifier to Maestro;
  flows assert that id on Android only.

### Android setup notes (API 37 and newer)

Sign-in only works on a recent emulator when all of the following hold:

1. The app reaches the host fixture at the default `http://10.0.2.2:<FIXTURE_PORT>`.
   Android 17 (API 37) gates loopback and local-network traffic behind the
   `android.permission.ACCESS_LOCAL_NETWORK` runtime permission. The debug build
   (only; verified absent from the release and staging merged manifests)
   declares it in `app-android/app/src/debug/AndroidManifest.xml`.
2. The runner grants it with
   `adb shell pm grant com.bookclub.app.debug android.permission.ACCESS_LOCAL_NETWORK`
   after `pm clear`, and the flows launch with `permissions: all: allow`
   (plus `notifications: allow`). `clearState` revokes runtime permissions, and
   `all: unset` would revoke the local-network grant again and show
   "couldn't reach Bookclub" network errors.
3. The emulator has enough memory: use 4 GB RAM (`-memory 4096` or `hw.ramSize=4096`).
   The default 2 GB image gets ANRs under Maestro.
4. Do not use `hideKeyboard` when no keyboard is shown: on Android it sends Back
   and leaves the screen. Use `scrollUntilVisible` (see `helpers/reveal.yaml`).
5. Before running `account.import-goodreads.yaml` on Android, seed the emulator's
   Downloads through the Android fixture helper. It writes only the app-owned
   synthetic fixture folder and leaves the selected CSV unchanged:

   ```sh
   ANDROID_DEVICE_ID=emulator-5554 scripts/maestro/seed-import-csv-android.sh
   ```

## Fixture behavior worth knowing

- `scripts/maestro/fixture_server.py` is in memory and per run; `fixture-reset.js`
  resets it at the start of each flow.
- `account.data-export.yaml` reads and asserts its synthetic POST evidence before
  another flow can reset the in-memory journal.
- `home.streak-day-log.yaml` arms the account to UTC, denies notification
  permission, and expects the smoke device configured to `America/Sao_Paulo`.
  It checks the synthetic call journal for settings GET → timezone PATCH →
  reading progress. The fixture exposes only the current timezone and those
  synthetic event names through `GET /__fixture/reading-timezone-evidence`.
- `reading.offset-timezone-keeps-account-zone.yaml` sets the device zone with the
  debug-only `bookclubDeviceTimeZone` launch argument (`launchApp.arguments`),
  read by `FixtureDeviceTimeZone` on iOS and Android. Neither the simulator nor the
  emulator can select an offset-only zone. `fixture-arm-reading-timezone.js` takes
  an optional `READING_TIME_ZONE` (default `UTC`).
- The `terms-version-outdated` auth scenario rejects a sign-up whose
  `acceptedTermsVersion` is not current with `409 TERMS_VERSION_OUTDATED`, then
  serves a revised Terms version, holding that request until
  `fixture-release-terms.js` (or the next reset). `GET /__fixture/terms-evidence`
  returns the current version and every accepted version sent to sign-up.
- It follows the real API contract: `POST /v1/user-books` creates only a
  want-to-read entry. A reading record (and so "Page x of y" on Home and the
  On the go tile) exists only after `POST /v1/user-books/{id}/reading-records`.
- `fixture-fail-next.js` fails every `GET /v1/user-books` until
  `fixture-fail-clear.js` runs (the apps fetch the list more than once around
  sign-in, so a single failure would be consumed before the Library tab loads).

## Known app parity gaps (not changed by the harness)

- The Library card shows a progress bar rather than "Page x of y" text on both
  platforms; only Home shows the page text.
- Android does not expose `auth.email-instructions` (iOS does); flows assert it on iOS only.
- iOS does not expose `tab.library.content`.
- Android's reaction composer (a separate dialog window) does not expose testTags as
  resource ids, so `reactions.composer-privacy` drives it by visible text on Android.
- iOS Create account / Create club forms: `hideKeyboard` fails and secure fields garble the
  first keystrokes until revealed. Flows use `helpers/ios-reveal-passwords.yaml`,
  `birth-date.yaml` (iOS birth-date step before the sign-up form), `type-password.yaml`, `type-confirm.yaml`, `signup-submit.yaml` (Return-key chain) and a
  swipe-scroll instead. A `scrollDismissesKeyboard` change in the app would simplify them.

Unlike the earlier draft of this suite, the flows have now been run on both
platforms; see the pull request for the latest pass counts.
- The `under-16` auth scenario makes sign-up and `PUT /v1/auth/age` return `AGE_UNDER_MINIMUM`; `age-required` makes `/v1/auth/me` report `ageStatus: required` until `PUT /v1/auth/age` is called. The fixture decides by scenario, never by the chosen date.
