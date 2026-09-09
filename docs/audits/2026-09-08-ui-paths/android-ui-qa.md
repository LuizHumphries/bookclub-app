# Android live UI QA — 2026-09-08 to 2026-09-09

This report covers the current Debug build against staging on a Pixel_8. Every
product mutation and mailbox action recorded here was performed through the
rendered Android UI or rendered mailbox UI. No API, database, fixture, mock, or
product-source change was used. Earlier Android matrix entries that had been
copied from iOS were withdrawn before this pass; the statuses below contain
only the corrected Android observations.

## Environment and evidence policy

- Build: `app-android/./gradlew assembleDebug`, `lintDebug`, and
  `testDebugUnitTest` — all PASS.
- Source revision: `c4ca7bdb215f74da693ee4bffb325c6af7a93681`.
- Runtime: Pixel_8 emulator, Android 17 / API 37, 1080×2400 at 420 dpi,
  package `com.bookclub.app.debug`, staging API target.
- Evidence omits passwords, reset links, invitation tokens, bearer tokens, FCM
  material, and raw secret-bearing accessibility dumps.
- Two disposable verified QA accounts were used for this audit. Their credentials
  are not recorded; both accounts were deleted through the rendered Account flow
  during cleanup.
- `QA Club Recovery` and `QA Club Free Choice` were deleted through their
  rendered owner controls. No disposable QA account or club remains.

## Setup checkpoint

- Signed-out landing: PASS — `Read together.`, Create account, Log in, Privacy
  policy, Terms and Community Standards, and Contact support rendered.
- Signup form: PASS — Name, Email, Password, Confirm password, show-password
  controls, legal copy, and Create account rendered.
- Account A signup and verification: PASS — the rendered submission showed
  `Check your email`; a fresh rendered mailbox message and verification page
  completed verification.
- No credentials or authentication links are retained in this report.

## Coverage matrix

| # | Journey | iOS audit path | Android status | Observed evidence |
|---:|---:|---|---|---|
| 1 | 2 | Personal book add/search | PASS | Search rendered `O Grande Gatsby: The Great Gatsby`; Add to library opened personal detail. |
| 2 | 2 | Personal reading start/progress | PASS | Start reading opened page 0 of 224; +5 saved page 5 and 2% on personal detail. |
| 3 | 2 | Personal reading pause | PASS | More → Pause rendered `Paused` with page 5 of 224. |
| 4 | 2 | Personal reading resume | PASS | More → Pick it back up rendered `Reading` with page 5 of 224. |
| 5 | 2 | Personal reading completion | PASS | More → I finished it rendered completion state; history showed `Read in 2 min`. |
| 6 | 2 | Personal reading abandon | PASS | Reread reopened page 0; More → Drop it rendered `Dropped`. |
| 7 | 2 | Personal reread | PASS | Reread book reset the new reading to page 0 and retained prior history. |
| 8 | 2 | Personal reading reset/history deletion | PASS | History delete confirmation named the September 2026 reading; Delete rendered `Reading deleted`. |
| 9 | 2 | Personal lower/equal page persistence | PASS | Pride and Prejudice page 5 was lowered to 0, saved, and reopened at 0 repeatedly. |
| 10 | 2 | Personal note add | PASS | `Loved the pacing.` was saved and rendered with Delete note. |
| 11 | 2 | Personal note delete confirmation | PASS | `Delete this note?` rendered; deleting rendered `Note deleted`. |
| 12 | 2 | Personal rating | PASS | Reopened personal detail rendered four filled stars and one outline. |
| 13 | 3 | Club creation | FAIL | A no-image `QA Book Club` submission reproducibly rendered `We couldn't create the club. Check your connection and try again.` Image-backed forms created two QA clubs that were subsequently deleted in cleanup. |
| 14 | 4 | Invite creation and member join | PASS | Fresh rendered invite joined by B; Free Choice rendered 2 members and `You joined the club.` |
| 15 | 6 | Club member rejoin | PASS | Owner removed B, created a fresh invite, and B rejoined once; Free Choice again rendered 2 members. |
| 16 | 3 | Club book add | PASS | Recovery accepted Pride and Prejudice, O Grande Gatsby, and Moby Dick through Add a club book. |
| 17 | 4 | ClubBook archive | PASS | Moby Dick manager menu → Archive rendered the consequences sheet and `Archived`. |
| 18 | 4 | ClubBook unarchive | PASS | Make available rendered the confirmation and `Book is available again`. |
| 19 | 4 | ClubBook delete | PASS | Unused Moby Dick delete confirmation rendered the no-history guard; Delete rendered `Book removed from club`. |
| 20 | 6 | Club member promote | PASS | Owner promoted B; roster rendered `Admin` and `Now an admin`. |
| 21 | 6 | Club member demote | PASS | Owner demoted B; roster rendered `Member` and `Now a member`. |
| 22 | 6 | Club member block/unblock | PASS | Block and Unblock confirmations rendered matching blocked/member roster states. |
| 23 | 6 | Club member remove | PASS | Remove confirmation completed; B disappeared and `Member removed` rendered. |
| 24 | 5 | Shared reading manual selection and round lifecycle | PASS | Manual selection chose Alice; Start now created a 30-day round and Extend +7 changed Oct 9 to Oct 16. Alice then finalized successfully, history rendered `Finished Sep 9, 2026, 3:20 AM`, Reopen restored `Reading now` with the existing Oct 16 deadline, and refinalization succeeded. |
| 25 | 5 | Shared reading random draw selection | PASS | The random picker selected Moby Dick from the eligible books. |
| 26 | 5 | Shared reading random draw again | PASS | Draw again reran the animation and selected Pride and Prejudice. |
| 27 | 5 | Shared reading random draw commit | PASS | Use this book → Start shared reading created an active round with a 30-day deadline. |
| 28 | 5 | Shared reading poll setup | PASS | Start poll rendered all three available ClubBooks and Open voting. |
| 29 | 5 | Shared reading poll vote | PASS | Pride and Prejudice vote rendered `1 vote`, `Your vote`, and `Vote saved`. |
| 30 | 5 | Shared reading poll change vote | PASS | Selecting O Grande Gatsby moved the vote and rendered `Vote saved`. |
| 31 | 5 | Shared reading poll cancellation | PASS | Manager Cancel poll returned to setup and rendered `Voting canceled`. |
| 32 | 5 | Shared reading schedule create | PASS | A genuine future schedule for Literary Afterlife rendered `Starts soon`, `Scheduled for Sep 10, 2026, 4:29 AM`, and the saved shared-reading card showed `Deadline: Oct 10, 2026, 4:29 AM`. |
| 33 | 5 | Shared reading schedule edit | PASS | The earlier rendered editor changed the 14-day default to 15 days and saved; cancellation then returned `No round is scheduled`. A later future-card inspection also opened the rendered `Edit schedule` editor with its date and duration controls. |
| 34 | 5 | Shared reading schedule start now (future scheduled round) | BLOCKED | The genuine future card rendered only `Edit schedule` and `Cancel round` while it was `Starts soon`; `Start now` is not rendered until the scheduled round is due. No Start now request was available in the permitted future-round UI. A manual cancel/recreate Start now flow was excluded from this row. |
| 35 | 5 | Shared reading schedule cancellation | PASS | Cancelling the genuine future Literary Afterlife round returned `No round is scheduled`; its prior saved schedule and deadline were observed before cancellation. |
| 36 | 5 | Shared reading finalization guard/completion | PASS | Unfinished-reading guard rendered `Every remaining Club Reading must be Read or Abandoned before early finalization.` The Hobbit was completed with I finished it → Save, Finalize succeeded, and history rendered `Finished Sep 9, 2026, 1:51 AM`. Alice then rendered `Reading complete`, finalized successfully, reopened, and refinalized successfully. |
| 37 | 6 | Club close | PASS | Close confirmation explained read-only behavior; Confirmed state rendered `Closed` while existing ClubReadings remained connected. |
| 38 | 6 | Club reopen | PASS | Reopen returned the club to `Open`; Alice reopened at page 15 of 356 with `Alice preservation note`. |
| 39 | 6 | Club ownership transfer | PASS | Eligibility policy rendered, transfer committed, and roster showed B `Owner` / A `Admin`. |
| 40 | 6 | Club leave after transfer | PASS | Former owner A confirmed Leave club; `You left the club.` rendered and B retained access. |
| 41 | 7 | Account display-name edit | PASS | Account Name editor saved `QA Reader`; header and Name row updated. |
| 42 | 7 | Account language/theme/icon preferences | PASS | Portuguese was restored to English; Dark and Spark rendered and were restored to Light and Original. |
| 43 | 7 | Account badges | PASS | Badges rendered `0 of 36 earned` with the locked milestone catalogue. |
| 44 | 1/7 | Account legal/support links | PASS | Authenticated Privacy and Terms each rendered `This link is not available yet.`; Contact support rendered `We couldn't open that link. Try again later.` No outbound message was sent. |
| 45 | 7 | Account auth restore | PASS | Force-stop/relaunch restored the signed-in Home shell and active reading. |
| 46 | 4 | ClubReading withdrawal and personal-data preservation | PASS | B's imported reading retained page 20/256 and `B Android preservation QA note` after rendered withdrawal. Rating preservation was not claimed. |
| 47 | 8 | Forgot password and reset email | PASS | B submitted Forgot password once at 2026-09-09 01:41:03 -03; neutral confirmation rendered and the authorized mailbox received the reset email. |
| 48 | 8 | Password reset submission/new-password login | PASS | User-assisted reset completed; fresh credentials rendered the signed-in Home shell. |
| 49 | 4 | Invite revoke | PASS | Invitations rendered `Open`; revoke confirmation completed with `Revoked`, `This invite no longer works.`, and `Invite revoked`. |
| 50 | 6 | Safety report | PASS | Neutral staging report returned `Report sent. Thank you for helping keep Bookclub safe.` No reference or sensitive text is retained. |
| 51 | 8 | Account deletion wrong-password guard | PASS | Wrong password rendered `That password isn't right.`; Cancel returned without deletion. |
| 52 | 8 | Account deletion and post-delete login rejection | PASS | Recovery club and Account A were deleted through rendered owner controls; a fresh post-delete login attempt rendered `That email and password don't match. Check both and try again.` |
| 53 | 8 | Final follow-up account deletion | PASS | Free Choice club and Account B were deleted through rendered owner controls; a fresh post-delete login attempt rendered `That email and password don't match. Check both and try again.` |

**Matrix count: 51 PASS / 1 FAIL / 1 BLOCKED (53 rows).**

Rows 24 and 36 now include the completed Alice finalize → reopen → refinalize
sequence. Row 34 remains blocked because the genuine future scheduled card did
not render Start now before its due time; the manual cancel/recreate flow was
excluded. Rows 52–53 pass: both disposable clubs and both disposable accounts were
deleted through the rendered UI, and both post-delete login attempts were
rejected. Row 34 is the sole remaining matrix blocker.

Row 13 is the only 53-row matrix failure. A9 is a separate account-switching
defect in the authentication checklist. The image-backed creation path
works, while the no-image create path still returns the rendered neutral error.

## Authentication checklist

| # | Auth item | Android status | Observed evidence |
|---:|---|---|---|
| A1 | Landing and public legal/support link presence | PASS | Landing rendered all expected actions. Signed-out Privacy, Terms and Community Standards, and Contact support each rendered the bounded unavailable-link behavior; no message was sent. |
| A2 | Signup invalid fields | PASS | Blank submit rendered `Enter your name.`; `invalid` rendered `Enter a valid email, like you@example.com.`; valid-format `a@example.com` with seven-character matching passwords rendered `The password needs at least 8 characters.` No account was created. |
| A3 | Signup password mismatch | PASS | Mismatched passwords rendered `The passwords don't match.` |
| A4 | Signup valid submission | PASS | `Check your email` rendered with resend and Back to log in. |
| A5 | Verification through mailbox | PASS | Fresh rendered verification message and page rendered `Email verified` and `Your email address is verified.` |
| A6 | Resend and cooldown | PASS | Resend rendered neutral eligible confirmation followed by `Try again in 60s`; fresh verification mail arrived. |
| A7 | Login validation/error | PASS | Empty login rendered `Enter a valid email, like you@example.com.`; invalid credentials rendered the non-enumerating mismatch message. |
| A8 | Successful login | PASS | Fresh credentials rendered the signed-in Home shell. |
| A9 | Logout and account switching | FAIL | Cross-account Library/Club projections appeared after switching; force-stop/relaunch restored account-scoped state. The stale-cache behavior is reproducible. |
| A10 | Password reset email | PASS | Reset message arrived through the rendered mailbox; user-assisted reset recovery completed. |

**Authentication count: 9 PASS / 1 FAIL.**

## Android-specific checks

| Check | Status | Evidence |
|---|---|---|
| Five-tab shell and Android navigation | PASS | Home, Library, Clubs, Search, and Account rendered and opened. |
| System Back and keyboard submission/dismissal | PASS | Android Back returned from login to landing; keyboard Return submitted invalid credentials and rendered the neutral error. |
| Sheet scrolling and rendered control activation | PASS | Personal detail, More menu, history confirmation, note controls, and club sheets were activated through rendered controls. |
| App-link handoff | PASS | Raw HTTPS Android VIEW opened Chrome with `Open your club invitation` and `Open in Bookclub`. Activating that rendered button launched `com.bookclub.app.debug`; after A login, pending invite review rendered `Enter a club`, the membership warning, Invite token, Join club, and Cancel. Cancel returned without joining; A remained a nonmember. |
| Session restoration after app restart | PASS | Force-stop/relaunch restored the signed-in Home shell with active reading. |
| Large-font representative screen | PASS | Font scale 1.3 reflowed the landing; settings were restored to 1.0. |
| App dark appearance preference | PASS | Account Theme → Dark rendered the dark Account backdrop and selected control; Light was restored. |
| TalkBack/accessibility labels on representative controls | PASS | TalkBack was enabled through Android Accessibility settings; rendered Clubs controls exposed semantic labels, and the final Accessibility list showed TalkBack Off. |

**Android-specific count: 8 PASS.**

On the Debug Pixel_8 run, the ordinary raw-HTTPS route opened Chrome as a
browser fallback, and the rendered browser button launched the Debug app. This
is a scoped observation; it does not establish expected routing behavior or any
release/prod association. No invite token is recorded.

## Additional Android subchecks

| Subcheck | Android status | Evidence |
|---|---|---|
| Library empty state | PASS | After a clean B restart before membership mutation, Library rendered `Your library is empty` and `Add a book`. |
| Library populated state | PASS | Signed-in Library Reading rendered Pride and Prejudice with author and saved progress. |
| Library filters, filter-empty state and layout choices | PASS | Paused rendered its empty state; Finished and Want to read controls were present; List view rendered a single book row. |
| Undo completion and history retention | PASS | Completed reading rendered `Reading complete`, `Reread book`, and `Undo completion`; restored state rendered Reading at page 0. |
| Club settings and shared-reading rules | PASS | Settings exposed Shared Reading mode, 29/30/31-day choices, Late join, Past reading, and Past reading points options. |
| Club close preserves active ClubReading data | PASS | Close made the club read-only while retaining the Alice reading; reopen preserved page 15/356 and `Alice preservation note`. |
| Club settings delete guard | PASS | Delete club confirmation rendered `Delete this club?` and the permanent-removal consequence; Cancel preserved the club. |
| Correct-password owner-account deletion guard | PASS | While Account A still owned `QA Club Recovery`, the rendered guard accepted the authorized password and returned `You still own a club. Hand it to another member or delete the club first.` No account was deleted by this guard. |

**Additional subcheck count: 8 PASS.**

## Fresh Android retest evidence — sections 2–6

### Section 2 — authenticated legal/support and auth edge cases

Authenticated Account Privacy and Terms each rendered `This link is not
available yet.`; Contact support rendered `We couldn't open that link. Try
again later.` Account B submitted Forgot password once at 01:41:03 -03, the
neutral confirmation rendered, and the authorized mailbox received the reset
email. The wrong-password account-deletion guard rendered `That password isn't
right.` and was cancelled. Blank signup rendered `Enter your name.`.

### Section 3 — shared-reading schedule and completion

The unfinished-reading guard rendered `Every remaining Club Reading must be
Read or Abandoned before early finalization.` The retained Hobbit round was
completed through I finished it → Save → Finalize; history rendered `Finished
Sep 9, 2026, 1:51 AM`. Manual selection chose Alice. Alice finalized, reopened,
and refinalized successfully; history retained `Finished Sep 9, 2026, 3:20 AM`.
A genuine future Literary Afterlife schedule rendered `Starts soon`, `Scheduled
for Sep 10, 2026, 4:29 AM`, and `Deadline: Oct 10, 2026, 4:29 AM`; its card
exposed only Edit schedule and Cancel round. Cancellation returned `No round is
scheduled`. The future Start now control was not rendered before due time, so
row 34 remains blocked.

### Section 4 — report and invite handoff

The neutral staging safety report returned `Report sent. Thank you for helping
keep Bookclub safe.` Raw HTTPS VIEW opened Chrome. The rendered Open in Bookclub
button launched the Debug app; after A login, pending invite review rendered
Enter a club, the membership warning, Invite token, Join club, and Cancel.
Cancel was tapped and A remained a nonmember of Free Choice.

### Section 5 — close/reopen and settings preservation

On A's retained Recovery club, Alice was at page 15 of 356 with `Alice
preservation note`. Settings exposed Shared Reading and all configured round,
late-join, past-reading, and point-count choices. Delete club confirmation was
opened and cancelled. Close rendered read-only state and preserved the reading;
reopen returned Open and the personal reading still rendered page 15/356 and
the note. Alice completion rendered `Reading complete`; finalization then
succeeded, Reopen restored `Reading now`, and refinalization succeeded.
Secret-free evidence links are listed below.

### Section 6 — signup validation and lifecycle follow-up

The invalid email `invalid` rendered `Enter a valid email, like
you@example.com.`. The valid-format `a@example.com` plus seven-character
matching passwords rendered `The password needs at least 8 characters.`; no
account was created. The authorized Alice finalize → reopen → refinalize
sequence completed successfully. The future scheduled card's Start now action
was unavailable before its due time and remains row 34 BLOCKED.

## App-link detail

For the exact fresh invitation URL observed in the rendered share sheet, an
ordinary Android VIEW opened Chrome, whose page rendered `Open your club
invitation` and `Open in Bookclub`. Activating the rendered button launched the
Debug package. With A signed in and still a nonmember, the app showed the pending
invite review with `Enter a club`, the membership warning, Invite token, Join
club, and Cancel. Cancel was used; no membership was created. The token is
intentionally absent from this report.

## Evidence files

- [Android signed-out landing](evidence/android-landing.png)
- [Android personal completed](evidence/android-personal-completed.png)
- [Android personal rating](evidence/android-personal-detail-rating.png)
- [Android Account dark](evidence/android-account-dark.png)
- [Android Account Spark](evidence/android-account-spark.png)
- [Android authenticated Home](evidence/android-home-authenticated.png)
- [Android Accessibility restored](evidence/android-accessibility-restored.png)
- [Android Club manager](evidence/android-club-manager-empty.png)
- [Android second Free Choice Club](evidence/android-club-free-choice.png)
- [Android Shared Reading poll setup](evidence/android-shared-poll-setup.png)
- [Android active Shared Reading](evidence/android-club-shared-active.png)
- [Android Shared Reading route](evidence/android-shared-reading-route.png)
- [Android membership transfer](evidence/android-membership-transfer.png)
- [Android finalize guard](evidence/android-finalize-guard.png)
- [Android withdrawal preservation](evidence/android-withdrawal-preserved.png)

Signup, reset, verification, report, and invite-review outcomes were recorded
by rendered text only so that sensitive addresses, links, report references,
and invite tokens are not copied into evidence.

## Approved lifecycle and future schedule evidence

- Alice's completed shared-reading round finalized successfully; the rendered
  state returned `No round is scheduled`, and history rendered `Finished Sep 9,
  2026, 3:20 AM` with `Reopen`. Reopen restored `Reading now` with the
  existing Oct 16 deadline; refinalization succeeded and history remained.
- The genuine future Literary Afterlife card rendered `Starts soon`,
  `Scheduled for Sep 10, 2026, 4:29 AM`, and `Deadline: Oct 10, 2026, 4:29
  AM`. It exposed Edit schedule and Cancel round only. Start now was not
  rendered before due time; the manual cancel/recreate flow is excluded.
- Evidence: [Alice finalized](evidence/android-alice-finalized.png),
  [Alice reopened](evidence/android-alice-reopened.png), and
  [Alice refinalized](evidence/android-alice-refinalized.png).

## Findings and cleanup

- **Confirmed product failure:** row 13 no-image club creation returns `We
  couldn't create the club. Check your connection and try again.`; the
  image-backed creation path succeeds.
- **Confirmed auth failure:** A9 has a reproducible stale cross-account
  Library/Club projection after switching accounts; force-stop/relaunch
  restores the correct account-scoped state.
- **Schedule limitation:** row 34 remains BLOCKED because Android does not
  render Start now while a future schedule is still `Starts soon`; no request
  was available to exercise in the permitted UI.
- **Cleanup status:** rows 52–53 PASS. Both disposable clubs and accounts were
  deleted through rendered owner/account controls, and both post-delete login
  attempts rendered the same non-enumerating mismatch message. The
  correct-password owner-account guard also PASSed with the club-ownership
  message before cleanup.
- **Follow-up implementation status:** the two user-reported defects are now fixed in source. Android sends the required sign-out session scope and maps `USER_CLUB_LIMIT_REACHED` to the neutral localized Club-limit notice; iOS create-club handling and the generated copy catalog stay in parity. Focused Android/iOS tests, Android lint/unit/assemble, screenshot validation, connected Android tests, the iOS focused test, and the iOS Staging build passed. These are source/build validations only; no new staging UI reproduction was run after the disposable accounts were deleted, so the historical matrix remains **51 PASS / 1 FAIL / 1 BLOCKED**.

## User-reported follow-up diagnosis — 2026-09-09

The user reported two additional Android symptoms after the completed UI pass.
The diagnosis below describes the behavior before the follow-up fix; the
source and test links now point at the corrected implementation.

- **Logout showed `Invalid request body.`** Before this fix, the Android `SignOutRequest` gave `session` a default value and the shared `Json` instance did not enable `encodeDefaults`, so `encodeToString(SignOutRequest())` emitted `{}`. The contract requires `{ "session": "this" | "all" }`; the backend validated that required field before calling Better Auth. The corrected request now sends the explicit `this` session scope, with focused request-shape coverage in [`AuthRepositoryTest.kt`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/test/java/com/bookclub/app/core/auth/AuthRepositoryTest.kt). The original diagnosis is supported by [`AuthRepository.kt:42-43`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:42), [`AuthRepository.kt:138-141`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:138), [`ApiClient.kt:133-138`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:133), [`bookclub-api-v1.openapi.json`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/bookclub-api-v1.openapi.json), and the iOS reference which explicitly encodes `scope.rawValue` at [`AuthService.swift:185-190`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AuthService.swift:185).

- **Create Club at the two-club limit showed the generic internet error.** Before this fix, the server's free-plan policy capped open-owned Clubs at two and returned `USER_CLUB_LIMIT_REACHED` when ownership or total-membership capacity was exhausted. Android preserved that code in `ApiErrorCode`, but `clubError` did not map it and fell back to `clubCreateFailed`, whose copy said to check the connection. The corrected mapping now returns the neutral localized Club-limit notice, with focused coverage in [`ClubErrorMappingTest.kt`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/test/java/com/bookclub/app/app/ClubErrorMappingTest.kt). This explains the misleading UI while leaving the prior no-image creation failure as a separate defect: before that separate fix, the create payload also emitted explicit `null` values for optional `description`/`image`, while the contract and backend create schema defined those fields as optional non-null strings. See [`ApiClient.kt:100`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:100), [`ProductRepository.kt:283-305`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:283), [`SessionViewModel.kt:2516-2522`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2516), [`SessionViewModel.kt:4104-4122`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:4104), and the backend policy/schema at [`clubs.policy.ts:12-22`](/Users/lgfrota/Projects/Personal/bookclub-app/bookclub-api/src/modules/v1/clubs/clubs.policy.ts:12) and [`clubs.schemas.ts:8-29`](/Users/lgfrota/Projects/Personal/bookclub-app/bookclub-api/src/modules/v1/clubs/clubs.schemas.ts:8).

These are follow-up findings from the user's report, not fresh UI reproductions; the disposable QA accounts were already deleted. The prior matrix remains **51 PASS / 1 FAIL / 1 BLOCKED**. A9 remains the existing stale account-switching failure; the reported logout request defect is an additional authentication finding. The installed APK checksum recorded on Sep 8 was a verification of the **pre-fix** local Debug build at `c4ca7bd` (same SHA-256, version `0.1.0-debug`, code `3`; built Sep 8 16:03 BRT and installed 16:07 BRT), so it does not establish the corrected sign-out or Club-limit behavior. The follow-up fixes were validated afterward by 103 Android unit tests, 58 screenshot tests, 5 connected Android tests, focused iOS coverage, and platform builds, with 0 test failures. No new staging UI reproduction was run after the disposable accounts were deleted, and no validation rerun was needed for this documentation-only clarification.

The final post-fix local Debug APK was also installed with `adb install -r`
successfully and launched to the signed-out `Read together.` landing screen.
Its SHA-256 matched the new local APK:
`9bda392ce662d1d8f8c1162249f04440d35475e9eb2ea96a9f4f0c805398dc80`.
