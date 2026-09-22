# Android runtime tour — 2026-09-22

This is the Android portion of the pre-membership-payment audit. It records
what was reached on a Pixel 8 emulator, what was checked in source or existing
tests, and which routes remained blocked. No Android product source was
changed.

## Scope and build

- Device: Pixel 8 emulator, API 37, 1,080 × 2,400; package
  com.bookclub.app.debug.
- Build: debug versionName=0.8.0-debug, versionCode=8; endpoint was
  temporarily overridden to a loopback fixture with Gradle init script
  /private/tmp/bookclub-android-fixture.init.gradle and adb reverse.
- The fixture account and data were synthetic and isolated. No production
  account, payment, distribution, signing, or destructive operation was used.
- Notification permission was denied during first launch. No screenshot or
  report contains a bearer, invitation, auth-link, FCM, or other secret token.
- Earlier reread/undo evidence is scoped to the promoted stateful-v2 fixture;
  earlier role evidence is scoped to stateful-v3-current. The current Android
  checkpoint promoted v4 on port 4320 from
  `/private/tmp/bookclub-qa-20260922/standby-v4/server.py`, SHA256
  `83a1f7536232f4edff737ab56d5c53a057d4685c2d5e010764dcf422ac444d91`, with
  active copy `/private/tmp/bookclub-qa-20260922/android/server.py` and
  `pendingPastReview=true`. The process restarted and the app was
  re-authenticated before the v4 actions below.

The base build checks were run from app-android:

    ./gradlew testDebugUnitTest
    ./gradlew lintDebug
    ./gradlew assembleDebug

All three completed successfully (testDebugUnitTest: 27 actionable tasks;
lint and assemble also BUILD SUCCESSFUL). The runtime APK was assembled with:

    ./gradlew assembleDebug \
      -I /private/tmp/bookclub-android-fixture-valid-link.init.gradle \
      -PfixtureApiBaseUrl=http://127.0.0.1:4320 \
      --rerun-tasks --no-configuration-cache
    adb reverse tcp:4320 tcp:4320
    adb install -r app/build/outputs/apk/debug/app-debug.apk

After the temporary decoder probe was removed, the standard
`./gradlew testDebugUnitTest` was rerun and completed successfully. The current
JUnit XML totals are 212 tests, 0 skipped, 0 failures, and 0 errors.

## Coverage ledger

The status is deliberately conservative: “runtime verified” means an Android
screen or state was reached and observed; “static” means source/contract
evidence only; “blocked” means an upstream failure prevented the route; “gap”
means the route was not reached in this pass.

| Screen/flow ID | Runtime | Test/static evidence | Notes |
| --- | --- | --- | --- |
| auth.launch | Partial | UI hierarchy + fixture | Signed-out landing, synthetic sign-in, and later session-expiry recovery were observed; same-server v3-current cold restore is not claimed. |
| auth.landing | Runtime verified | UI hierarchy | Hero, Create account, Log in, Privacy Policy, Terms/Community Standards, Contact support, and scroll behavior were visible. Empty legal configuration produced the intended unavailable feedback. |
| auth.sign-in | Partial | UI hierarchy + sanitized log | Empty validation, password visibility, editing, back, successful synthetic sign-in, and a contract-valid 403 route were exercised. The 403 path exits through the confirmed `NetworkOnMainThreadException` defect, so the intended EmailNotVerified UI remains unverified. |
| auth.create-account | Runtime verified | UI hierarchy + fixture | Empty name validation, independent password visibility controls, legal copy, back, and 202 verification-email handoff were observed. API failure variants remain a gap. |
| auth.reset-request | Runtime verified | UI hierarchy | Empty email validation and a contract-valid 202 request were verified; the non-enumerating success copy rendered. Deterministic failure injection remains unverified. |
| tab.home | Runtime verified | UI hierarchy | Authenticated shell showed the QA reader, stats, current reading, progress, and Club card. |
| tab.library | Runtime verified | UI hierarchy + fixture logs | Populated synthetic data showed The Quiet Atlas and The Last Lighthouse, status filters, Sort/Filter, grid/list controls, and v4 Glass Orchard add/readback/removal. |
| tab.clubs | Runtime verified for list and owner detail | UI hierarchy + fixture inspection | Three synthetic Clubs loaded from contract-valid v3/v4 fixtures. Owner's Reading Room loaded with books, readings, members, and owner controls; role/lifecycle coverage remains partial. |
| tab.search | Runtime verified for query/results and catalog mutation | UI hierarchy + fixture logs | Glass Orchard was found, added, persisted into Want to read after relaunch, opened in detail, and removed with confirmation. |
| tab.account | Runtime verified | UI hierarchy | Profile, photo/name/email rows, security, notification preferences, badge entry, legal/support, and account-danger rows were reached. Legal actions were unavailable because the debug URL configuration is empty. |
| tab.badges | Runtime verified for catalogue | UI hierarchy | Badge-award modal and the pushed catalogue were reached; individual badge detail and empty/error states remain a gap. |
| club.create | Gap | Static route present | The owner action menu was reached, but no create mutation was attempted against the isolated fixture. |
| club.detail | Runtime verified for owner projection; role/lifecycle partial | UI hierarchy + redacted fixture access log | v3-current owner detail loaded after strict fan-out and roster/invitation/transfer/leave actions were exercised. v4 restart is current for catalog/past-read work; close/reopen/delete and shared mutations remain unexecuted. |
| club.shared-reading | Runtime verified in settings | UI hierarchy | Shared Reading expansion, duration controls, late-join choices, and bottom controls were reached. Shared-reading live session and mutation states remain a gap. |
| club.invitations | Runtime verified; mutation partial | UI hierarchy + redacted fixture log | v3 owner Invite created a synthetic seven-day one-time invite, list showed two Open rows, and revoke returned Revoked. Accept/expired/revoked deep-link branches remain unexecuted. |
| sheet.club-settings | Runtime verified; reported lock not reproduced | UI hierarchy + screenshots/XML | Repeated up/down gestures reached the bottom and kept the sheet open. A large downward drag from blank/outside-form space dismissed the sheet; the same drag from the form scrolled it. This is recorded as sheet-drag behavior to diagnose, not as a confirmed fix or defect. |
| sheet.club-rules-info | Gap | Static route present | Settings was reached, but the rules-info affordance was not opened. |
| sheet.club-book-picker | Runtime verified; cancelled | UI hierarchy + screenshots/XML | Add a club book opened with To read/Read tabs, search, empty-result state, and Cancel. Search was exercised with a synthetic query; no book was selected. |
| sheet.club-invite | Runtime verified; cancelled | UI hierarchy + screenshot/XML | Invite sheet opened with the seven-day one-time-invite explanation, Create invite, and Cancel. Creation/share was intentionally not invoked. |
| book.personal | Runtime verified | UI hierarchy + screenshot/XML | The Quiet Atlas detail showed status/progress, page entry, rating, notes/privacy/delete/add-note controls, and Reactions. |
| reading.live | Runtime verified for page controls | UI hierarchy + screenshot/XML | The page-progress sheet exposed page number, completion, seekbar, +/- controls, and Save; mutation success was not attempted. |
| sheet.page | Runtime verified; dismissed | UI hierarchy + screenshot/XML | Page-progress sheet opened and was dismissed with Back. |
| sheet.safety-report | Gap | Static route present | Not reached. |
| session.access-loss | Runtime verified | UI hierarchy + fixture | A protected current-bearer 401 during restore returned to signed-out recovery with localized session-ended copy; dedicated stale/late-response variants remain unexecuted. |

The launch notification prompt, badge-award modal, and What’s new modal were
also exercised. The first What’s new save attempt displayed a recoverable
fixture error and a retry then dismissed it; this is fixture behavior and is
not classified as an Android product defect.

The promoted stateful-v2 fixture produced authoritative personal-reading
evidence. Finishing The Quiet Atlas showed `Reading complete`, then the detail
showed `Finished`, `Reread book`, and `Undo completion`. Reread returned the
detail to `Reading`, `Page 0 of 320`, while preserving a `Finished · Read in 12
days · Page 320 of 320` history row. Undo confirmation displayed the page-zero
explanation and a `Completion corrected` snackbar; the history row then read
`Reading · Page 0 of 320`. The detail header and Library filter projection
still showed Finished after the undo, so that result is recorded as a partial
mutation readback with a possible fixture projection limitation rather than a
confirmed product defect.

Additional runtime evidence includes [populated Clubs](./android-clubs-populated.png),
[owner Club detail](./android-club-detail-owner.png), [Search results](./android-search-results.png),
the [Badges catalogue](./android-badges-catalogue.png), [populated Library](./android-library-populated.png),
[personal book detail](./android-personal-book-detail.png), [page controls](./android-reading-page-sheet.png),
[Reactions](./android-reactions-personal.png), [Invite](./android-club-invite.png), and the
[Add book picker](./android-club-book-picker.png). The Account tab was
also scrolled through profile, security, notification preferences, legal and
support, and account-danger rows; its legal buttons correctly followed the
empty-URL unavailable path. The older v2/v3 statement that Search Add remained
unverified is superseded for Search Add by the v4 Glass Orchard lifecycle
checkpoint below; Club Book add mutation success remains unverified.

## Findings

### Fixture mismatch — an earlier Club run used nulls for required fields

The first temporary control response used explicit nulls for
sharedReadingDurationDays and lateJoinPolicy. Android declares both fields as
non-null in the list wire shape
app-android/app/src/main/java/com/bookclub/app/core/product/ProductModels.kt:432-448
and the hydrated Club model at :376-392. The OpenAPI contract is authoritative
for transport and requires an integer duration and policy enum for this
response; the fixture control was therefore invalid and has been corrected to
30/wait_for_next for free-choice Clubs.

The previous emulator run rendered “Your clubs didn't load. Try again.”,
“We couldn't load this club. Try again.”, and a retry action. It did not show a
process crash. The decoder probe and screenshot are retained as evidence of
the fixture mismatch only:
[android-clubs-null-decode.png](./android-clubs-null-decode.png) and
[android-clubs-null-decode.xml](./android-clubs-null-decode.xml).
They must not be used as a product defect or a release blocker.

### Club settings scroll — controlled runtime result

After the fixture was corrected, the owner settings sheet opened on the same
Pixel 8/API 37 emulator. Four controlled upward swipes from the initial form
reached the true bottom, where Club rules, Save changes, Delete club, and
Cancel were visible. Repeated upward swipes at that bottom left the controls
stable. Small downward and upward gestures from the central form and both
edges moved the content while keeping the sheet open. The expanded Shared
Reading variant also reached its bottom with duration, late-join, past-import,
Save, Delete, and Cancel controls visible.

A large downward drag beginning in blank space/outside the form dismissed the
sheet to Club detail. The same size drag beginning within the form scrolled the
form and kept the sheet open. This pass therefore did not reproduce a general
“up/down locks at the bottom” failure on this device; it did observe a
gesture-boundary distinction that merits diagnosis before calling the reported
issue fixed. The settings form uses the intended scroll container in
app-android/app/src/main/java/com/bookclub/app/ui/ClubSheets.kt:1136-1298,
and ClubSheetColumn applies rememberScrollState() plus verticalScroll at
app-android/app/src/main/java/com/bookclub/app/ui/ClubSheets.kt:2331-2352.

With the Club name field focused, the IME appeared and the focused field stayed
visible. The Reading mode label was partly behind the keyboard top edge. This
is a keyboard/viewport observation for a follow-up matrix check, not a claimed
data-loss or crash defect. Back dismissed the keyboard without closing the
sheet. The localized large-text pass used Portuguese plus enlarged font; after
the pass the emulator was explicitly restored to `system_locales=en-US`,
`persist.sys.locale=en-US`, and `font_scale=1.0` (verified through `adb shell
settings get`/`getprop`).

Evidence: [initial settings](./android-club-settings-initial.png), [bottom
before](./android-club-settings-bottom-before.png), [controlled bottom
hierarchy](./android-club-settings-bottom-controlled.xml), [small down](./android-club-settings-after-small-down.xml), [small up](./android-club-settings-after-small-up.xml), [repeated up](./android-club-settings-repeated-up.xml), [keyboard](./android-club-settings-keyboard.png), [expanded Shared Reading](./android-club-settings-shared.png), [expanded bottom](./android-club-settings-shared-expanded-bottom.png), [post-gesture detail](./android-club-settings-shared-swipe-return-dismissed.png), [central/edge gesture hierarchies](./android-settings-shared-central-down.xml).

### Nested settings draft and dirty vault-note dismissal

The owner settings form loses an unsaved name draft when the Club rules info
sheet is opened and then dismissed with Back. The field returned to the server
name `Owner's Reading Room`, and the fixture recorded no PATCH during the edit
through the rules return. This is separate from the bottom-scroll result and
matches the Android sheet identity/local-state lifetime in
`SignedInApp.kt`/`ClubSheets.kt`; current iOS keeps the parent sheet state.
Evidence: [draft-loss screenshot](./android-club-settings-draft-lost-after-rules.png)
and [hierarchy](./android-club-settings-draft-lost-after-rules.xml).

The dirty note editor has a stronger dismissal failure. In Club detail → View
books → The Quiet Atlas → Notes → Add note, typing `Dirty note`, hiding the
keyboard, and pressing Back removed the editor content but left a full-screen
clickable `Close sheet` node with no children. The vault remained visible behind
the overlay, but a second Back and scrim tap did not restore interaction; an
explicit debug activity relaunch was required. No Save request occurred and no
note persisted. Evidence: [dirty keyboard](./android-club-vault-note-dirty-keyboard.png),
[dirty hidden](./android-club-vault-note-dirty-hidden.png), [blank blocker](./android-club-vault-note-dirty-back-blank.png),
and [blank hierarchy](./android-club-vault-note-dirty-back-blank.xml). This is
the reproducible modal-blocker case for the late `blocksDismissal` check; it
should be fixed with a discard decision or a dismissal guard that runs before
the sheet is hidden.

### Reactions empty-feed validation — Android product bug

The populated Library pass reached The Quiet Atlas and its Reactions screen.
The validated fixture returned the contract-valid first page
`{"page":1,"limit":100,"hasNextPage":false,"items":[]}` for
`GET /v1/user-books/{userBookId}/reactions`; the response is retained in
[android-reactions-empty-response.json](./android-reactions-empty-response.json).
The app nevertheless rendered “We couldn't load reactions. Try again.”

The cause is in
`app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:463`:
`!seenIDs.addAll(identities)` treats the empty list as a failed insertion,
so every valid empty first page throws `PageReactionValidationException`.
The same expression also does not reliably reject duplicates within one page
or a mixed duplicate/new page. This is a first-use P1 because a user with no
reactions cannot open the empty feed and is shown an error state. It is a
recoverable UI error with no process crash.

Diagnose-first Luna fix prompt: replace the aggregate identity check with an
explicit per-page uniqueness check plus cross-page `seenIDs` membership. Add
unit cases for a valid empty first page (`hasNextPage=false`), duplicate IDs
within one page, a duplicate-only second page, a mixed duplicate/new second
page, and a valid final page after a non-empty first page. Preserve the
contract page/limit/hasNextPage checks and the empty-page-with-`hasNextPage=true`
guard. Re-run the page-reaction unit suite and the populated Library/Reactions
runtime path after the change.

### Superseded stateful-v3 checkpoint — blocked at strict detail hydration

After the v3 promotion, the app was re-authenticated and the Clubs list showed
the three synthetic role projections (Owner's Reading Room, Admin's Book
Circle, and Member's Quiet Shelf). Tapping the owner club and pressing `Try
again` twice left the screen at `This club didn't load` / `We couldn't load
this club. Try again`. The redacted fixture access log shows the strict fan-out
requests for `GET /v1/clubs/{clubId}`, `/memberships`, `/club-books`, and
`/readings`, plus the separate `/past-read-reviews` request; the fixture error
log is empty. No role-management, invitation, lifecycle, shared-round, or
poll readback is claimed from this retired checkpoint. It is superseded by the
contract-valid v3-current run below.

The retired fixture's `club-books` response omitted the OpenAPI-required
`pastReadMembers` and `readOn` keys because the Android DTO supplies defaults;
that was a fixture transport mismatch, not evidence of a product defect. The
current fixture preserves those keys and adds `confirmationPending`; its owner
fan-out now loads successfully.

### Current v3-current owner checkpoint — detail and promotion

The repaired fixture is `/private/tmp/bookclub-qa-20260922/stateful-v3-current/server.py`
(SHA256 `9e4610a9abb06ef55660447adefa8bc341f4b865ab500e13443ce9e45269cdc5`),
active on port 4320 in PTY session 60893. After `pm clear`, notification denial,
and synthetic sign-in, tapping Owner's Reading Room loaded the owner detail.
The visible projection showed `Open`, four members, two books, 64 pages, 22
days, To read, Reading history, the leaderboard/filter row, and owner actions.

Opening QA Member's owner action sheet exposed `Promote to admin`, `Block
member`, `Remove member`, and `Cancel`. Selecting `Promote to admin` completed
the synthetic mutation, showed a badge-earned modal, and after `Done` the
member list read QA Member as `Admin`; evidence is
[owner promotion readback](./android-owner-promote-readback.png). This is the
only v3-current roster mutation executed so far. Demote/block/unblock/remove,
admin/member projections, invitations, transfer/leave, club lifecycle, and
shared-round/poll paths remain explicit gaps.

### Core extra fixture pass

With the contract-valid 4317 fixture, Library status filters (Reading, Paused,
Want to read, Finished), Sort/Filter, grid/list, personal-book notes/rating,
page-progress controls, and the owner Club action menu were observed. The
Invite sheet was opened and cancelled without creating an invitation. The Add
book picker was opened, searched with a synthetic query, observed in its empty
result state, and cancelled without selecting a book. No mutation was sent.

### Diagnose-first Luna follow-up prompt

Reproduce the Club settings form on at least the Pixel/API matrix with the
Shared Reading section collapsed and expanded, at the exact bottom, with the
IME shown and hidden. Instrument central-form, edge, blank-area, and drag-handle
gestures separately. Confirm whether the bottom sheet is receiving downward
drags that begin outside the scrollable content while the content itself is at
max offset. Preserve the native dismiss affordance, but ensure a gesture over
the form is consumed by the vertical scroll container at max offset. Add a
focused-field/IME check and a bottom-reachability test before changing product
behavior; this audit did not establish a universal lock or a fix.

### P1 release prerequisite — Android public legal links are unconfigured

The debug/staging defaults for PRIVACY_POLICY_URL and TERMS_URL are empty unless
operator build properties provide them
(app-android/app/build.gradle.kts:130-139). The fail-closed
LegalAccessConfiguration intentionally maps empty or invalid values to no URI
(app-android/app/src/main/java/com/bookclub/app/core/legal/LegalAccessConfiguration.kt:7-36).
The runtime landing buttons consequently showed the localized unavailable
feedback. This is an operator/release configuration gate, already mirrored in
the root audit; no invented URL was added here.

### v3-current continuation — role, Account, progress, and restore

The live v3-current session on 4320 completed the following native paths after
the owner detail fanout became contract-valid:

- Owner member actions were executed with readback: promote QA Member to
  Admin, demote back to Member, Block with confirmation, Unblock, and Remove
  with confirmation. The row badges/snackbars and subsequent owner fanout
  reflected each result. Evidence: [roster mutations](./android-owner-roster-mutations.png)
  and [promotion readback](./android-owner-promote-readback.png).
- Owner Invite created a synthetic one-time seven-day invitation and displayed
  the redacted share sheet. Invitations reopened with two Open rows; one row
  was revoked through the confirmation flow and read back as Revoked with
  `This invite no longer works.` No share action or token was transmitted.
- Transfer selected QA Admin from the preview sheet, showed the candidate
  ownership policy and confirmation copy, and returned a role projection with
  QA Admin as Owner and the previous viewer as Admin. The previous viewer's
  menu then exposed Leave without owner-only controls. Leave confirmation
  preserved the personal-library/history copy and returned to Clubs with
  `You left the club.` Attempting owner Leave before transfer remains
  unexecuted.
- Account Delete was exercised without destructive success: empty password
  showed `Enter your password.`; a flat contract-valid 400
  `INVALID_PASSWORD` showed `That password isn't right.`; a flat 409
  `OWNERSHIP_TRANSFER_REQUIRED` showed the localized ownership recovery copy.
  The temporary fixture fault was cleared and the account remained intact.
- Personal progress wrote 138/320, repeated +10 until the control clamped at
  320/320, and saved completion. The app showed `Reading complete` and then
  `Finished`; evidence: [progress clamp](./android-progress-clamp-complete.png).
- A v3-current cold force-stop/relaunch without clearing app data restored the
  authenticated Home shell after dismissing What’s New. Home read back QA
  Reader, the Last Lighthouse active card at page 64/288, and populated
  counts; evidence: [cold restore](./android-v3-cold-restore.png).

The v3 Search checkpoint opened The Last Lighthouse (`Noah Reed`, 288 pages),
but that fixture seeded it as a club-origin `USER_BOOKS` row. Search therefore
rendered `In your library` with its detail action disabled. This historical
fixture precondition gap is superseded for the Add/remove path by the v4 Glass
Orchard run below; it remains relevant only to the retired Lighthouse fixture.

## Verification and remaining work

### Reopened auth checkpoint (corrected APK, 11:22–11:30)

The runtime APK used for this checkpoint was rebuilt with the fixture API at
`http://127.0.0.1:4320` while keeping the repository's configured HTTPS
app-link origin (`https://bookclub-api-staging.vercel.app`). The earlier
attempt that set both values to the loopback HTTP URL is invalid for
`AppLinkParser`: it failed the parser's HTTPS requirement before rendering.
That earlier RuntimeException is retained as a harness/build-configuration
finding only and is excluded from product defect counts.

With the corrected build and the synthetic 4320 fixture:

- Cold `bookclub://auth/verify-email?...` reached the expired-link screen with
  the expected recoverable copy. Evidence: [expired verification link](./android-auth-verify-expired.png)
  and [hierarchy](./android-auth-verify-expired.xml).
- Cold `bookclub://auth/password-reset?...` opened the reset form. Empty and
  mismatched passwords were validated; a contract-valid 400 `TOKEN_EXPIRED`
  response showed the expired-link state. Evidence: [reset mismatch](./android-auth-reset-mismatch.png)
  and [hierarchy](./android-auth-reset-mismatch.xml).
- A contract-valid 204 reset confirmation showed `Email verified` followed by
  `Your password was changed. Log in with your new one.` and `Back to log in`.
  This is a shared copy issue to compare with iOS's reset-success title; it is
  not an Android transport failure.
- Password-reset request 202 rendered the non-enumerating
  `If an account exists for this address, a reset link is on its way.`
  Evidence: [reset request](./android-auth-reset-request-success.png) and
  [hierarchy](./android-auth-reset-request-success.xml).
- An injected 403 `EMAIL_NOT_VERIFIED` response was confirmed independently
  against the repaired stateful fixture. Android exited to the launcher with a
  `NetworkOnMainThreadException` while `ApiClient.consume` read the 403 body
  (`ApiClient.kt:344`). This is a product defect: the dedicated
  EmailNotVerified route and resend UI are unreachable on this error path.
  Sanitized evidence: [403 crash stack](./android-auth-403-crash.log).
- A repaired-fixture 202 signup followed by resend was exercised through both
  rate-limit states: 429 with `Retry-After: 17` showed a localized too-many-
  requests message and countdown; after cooldown, 202 showed `Request sent.
  Check your inbox and spam folder.` Evidence: [resend 429](./android-auth-resend-429.png)
  and [resend 202](./android-auth-resend-202.png).
- Cold force-stop/relaunch with the persisted synthetic session restored the
  authenticated Home shell after dismissing the badge and changelog overlays.
  Evidence: [cold restore](./android-auth-valid-cold-restore.png).
- Injecting a protected `GET /v1/user-books` 401 during session restore returned
  to signed-out landing with `Your session ended. Sign in again to continue.`
  Evidence: [current-bearer expiry](./android-session-current-bearer-401.png).

The cold-link crash screenshot captured before the rebuild is not an ANR or a
product crash: logcat showed `AppLinkParser.kt:31` rejecting the invalid
HTTP build field. The sanitized source/log diagnosis is recorded here so the
evidence is not mistaken for an app failure.

After the runtime pass, these Android checks were run from app-android:

    ./gradlew connectedDebugAndroidTest
    ./gradlew validateDebugScreenshotTest

`connectedDebugAndroidTest` built and ran 12 tests on Pixel_8 API 37; 10
passed and 2 failed in
`ReadingMutationRefreshAndroidRuntimeTest` after 20-second waits for Club
detail/shared-vault state. Diagnosis from the test-owned in-process interceptor:
its route table handles Club summaries, snapshots, memberships, books,
readings, shared entries, annotations, rounds, and polls, but omits the
contract route `GET /v1/clubs/{clubId}/past-read-reviews`. The ViewModel's
startup review load receives the fixture's 404, calls its intended not-found
removal path, and places `club-1` in `departedClubIds`; the first test then
cannot open Club detail, and the second cannot observe its intentional 503
refresh failure. This is a stale test fixture route gap, not evidence of a
production API or UI failure. The report is at
`app/build/reports/androidTests/connected/debug/index.html`.

`validateDebugScreenshotTest` completed 8 previews; 5 failed image comparison
(`LibraryAllPortugueseLargeTextPreview`, `HomeMultiCardEnglishLightPreview`,
`HomeMultiCardPortugueseLargeTextDarkPreview`, `ClubsPopulatedEnglishDarkPreview`,
and `LibraryAllEnglishLightPreview`). The report is at
`app/build/reports/screenshotTest/preview/debug/index.html`; no product source
was changed to adjust these baselines.

Evidence types used were emulator UI hierarchy/screenshot, a deterministic
temporary decoder probe, source/contract comparison, and the standard Android
unit/lint/assemble checks. The probe was intentionally temporary and its
product source/test file was removed after capture; the failure text above and
the rendered XML/screenshot remain as evidence.

The queue paragraph that previously appeared here was a pre-v4 snapshot. Its
existing-invitations list, admin/member actions, transfer/leave, successful
Search Add, and same-server cold restore items were subsequently exercised in
the v3/v4 checkpoints and are recorded in the current status list above. The
remaining work is the finite set marked `PARTIAL`, `UNREACHED`,
`AUTOMATED_ONLY`, `NON_UI_UNEXECUTED`, or `EXTERNAL_BOUNDARY` in
`android-paths.md`; those rows are the authoritative queue.

The current evidence supports the legal configuration gate and documents the
earlier fixture mismatch plus the test-owned missing-route diagnosis. It does
not support a claim that all Android screens or failure paths have been
verified.

### v4 current checkpoint — catalog lifecycle and status report

The v4 fixture was promoted on the existing Android port after the v3 evidence
checkpoint. Source hash: `83a1f7536232f4edff737ab56d5c53a057d4685c2d5e010764dcf422ac444d91`.
The app was force-stopped, explicitly launched through `MainActivity`, signed
in with the synthetic QA account, and the badge/changelog overlays were
dismissed. The following is the exact native sequence completed:

1. Open Search, enter `Glass Orchard`, submit, and scroll to the third result.
   `The Glass Orchard` / `Elena North` / `256 pages` rendered with `Add`.
2. Tap `Add`. The row immediately changed to `In your library`, and the v4
   access log recorded `POST /v1/user-books`.
3. In a first exploratory tap, opening the result before the Add request had
   settled briefly showed the detail action as `Add`; no duplicate tap was
   sent. A controlled repeat waited two seconds after the 201 response and
   showed the detail More menu with `Remove` immediately. The controlled
   repeat did not reproduce a persistent stale projection, so this timing
   observation is retained as a diagnostic note rather than a confirmed bug.
4. Force-stop and explicitly relaunch `MainActivity`. Open Library → Want to
   read. `The Glass Orchard` rendered, proving server-backed readback after a
   process restart.
5. Open its detail, choose More → Remove, confirm `Remove`, and wait for the
   refresh. The v4 log recorded `GET /v1/user-books/{id}/annotations`,
   `DELETE /v1/user-books/{id}`, and subsequent UserBooks/ReadingRecords/Clubs
   reads. The Want to read view returned to the empty state. Evidence:
   [post-delete screenshot](./android-v4-library-after-glass-delete.png) and
   [hierarchy](./android-v4-library-after-glass-delete.xml).

The controlled v4 lifecycle returned the expected statuses: Search Add
returned 201, the detail's user-book projection returned 200, and Remove
returned 204. The fixture source implements those responses at
`standby-v4/server.py:760-779`; the request log records the corresponding
paths without bearer values. Keep a focused UI test for Search Add → settled
detail expecting `Remove`, because the initial exploratory tap exposed a
possible timing window, but do not classify the v4 POST/DELETE lifecycle as a
transport failure or a confirmed Android defect.

The current Android status lists are:

- Tested: signed-out landing and synthetic sign-in; email/reset validation and
  handoff/error routes; current-bearer expiry; cold authenticated restore;
  Home, Library filters/grid/list, Search query/detail/author drawer; Glass Orchard
  add/readback/delete; populated owner Club detail; roster promote/demote,
  block/unblock/remove; invitation issue/list/revoke; transfer and previous
  owner leave; account delete empty/400/409 handling; progress write/clamp and
  completion; reread/history; settings bottom and keyboard/large-text gesture
  matrix; unsaved settings draft loss through Rules; dirty Vault note hidden
  modal blocker; empty Reactions contract-valid response failure; badge and
  changelog entry surfaces; Club book picker and Invite cancellation.
- Failures and diagnose-first prompts: contract-valid EmailNotVerified 403
  handling exits through `NetworkOnMainThreadException` before the dedicated
  route (P1; prompt 12 and sanitized stack above); PageReactionService rejects
  a valid empty first page (P1; prompt and source evidence are above); dirty
  Vault note dismissal leaves a full-screen `Close sheet` interceptor (P1
  modal-blocker prompt above); settings draft is lost after nested Rules info
  (P2); the first exploratory Search Add tap briefly exposed a possible
  unsettled detail projection, but the controlled two-second repeat showed
  `Remove` without a restart; reset success uses `Email verified` copy; Library
  failure combines the empty title with the load-error state (P2 copy).
  The earlier invalid-null fixture and test-owned missing-route failures are
  fixture/test-harness findings only.
- Missing locally executable routes queued after this checkpoint: v4 pending
  Past Read resolve/readback; catalog-only Past Read add and duplicate conflict;
  ClubReading start/withdraw/readback; owner close/reopen/delete/create and
  zero-book behavior; restricted-name Save; Rules/settings mutation failures;
  shared-reading manual/random/scheduled round and poll flows; Vault book,
  notes, reactions, rating/audience/delete; Club Book add/archive/grace/delete
  and personal-preservation; note deletion failures/success; Search Add
  failure; safety-report validation/retry; authenticated invitation
  accept/expired/revoked and signed-out auth handoff; offline/timeout/retry
  interruption; media and TalkBack/reduce-motion checks. Server-only push and
  external app-link verification remain outside the Android UI boundary.

The emulator was left with `system_locales=en-US`, `persist.sys.locale=en-US`,
and `font_scale=1.0` as read-only verified state. Those values are recorded as
the final state, not as a claim about the user's original preferences.
