# Phase 1 validation and sign-off (Prompt 12)

- App: `origin/dev` be3dc6d (prompts 1-11 merged). API: `origin/dev` 69902a7, run from a clean detached worktree (API repo untouched).
- Date: 2026-10-06. Host: macOS, Xcode iOS 26.5 simulator, Android Pixel_8 emulator (headless, swiftshader), Maestro 2.10.0, Node 24.21.0, JDK 17.
- Data: **no staging access.** All scenario evidence is the Maestro fixture server (`scripts/maestro/fixture_server.py`, 127.0.0.1:38765) or the API's Docker `test_db` (5433, `.env.test`). Nothing here was observed on staging data.
- Owner's uncommitted files in the app working tree (CONTEXT.md, READMEs, `app-android/app/build.gradle.kts`, `Debug.xcconfig`) were present during builds and were not touched or staged. The Android debug default API URL in that dirty `build.gradle.kts` differs from dev; fixture builds used `-PbookclubApiBaseUrl`.
- Legend: PASSED = I ran it and it passed. FAILED = ran, failed. NOT RUN = not executed (reason + method). NOT VERIFIED = no direct evidence.

## 1. Checks run

| # | Check | Result |
|---|---|---|
| 1 | API `pnpm check` (Node 24, test_db 5433), run 1 | FAILED: lint/format/typecheck/`openapi:check` passed; vitest 477 passed, 1 failed (`tests/infra/seed-staging-club.test.ts` "replaces the fixture on rerun...", 60 s timeout). Run right after cold `pnpm install`/Docker start. |
| 2 | API `pnpm check`, run 2 (same commit) | PASSED: exit 0, 53 files, 478 tests (55 s). The seed test also passed 2/2 in isolation at 69902a7 and at 3 earlier commits (~27 s each); one isolated rerun immediately after run 1 timed out too. Classified as a flaky timeout (cold start or stale state), not a regression. See D1. |
| 3 | `scripts/contracts/check-bookclub-api.sh` | PASSED. Snapshot `contracts/current/` is at API 130d29f; API head 69902a7 is docs-only on top. |
| 4 | `scripts/parity/check-product-parity.sh` | PASSED ("fixtures, iOS evidence, Android mirrors, and OpenAPI registry agree"). |
| 5 | iOS functional unit tests (CI set, Staging, all 6 classes, no skips) | 422 tests, 1 failed: `testPasswordResetIgnoresResultAfterTheResetScreenIsReplaced` (known baseline; CI skips it on PRs). `testChosenLanguageSurvivesTheRegionRefresh` passed here. Everything else passed. |
| 6 | iOS `ParityGoldenTests` (Debug) | FAILED: 20 tests, 3 failed (HomeClubState, Product, ReactionsComposer), 28 unique golden mismatches. Matches the known ~28 stale baseline; not re-compared to main in this run. Not a prompt 1-11 signal either way (goldens are PT/EN light/dark of older screens). |
| 7 | Android `lintDebug testDebugUnitTest assembleDebug` | PASSED (BUILD SUCCESSFUL, 4m22s). Test counts not captured. |
| 8 | Android `validateDebugScreenshotTest` | FAILED: 8 tests, 5 failed (library-all-pt-large-text, home-multi-card-en-light, home-multi-card-pt-large-text-dark, clubs-populated-en-dark, library-all-en-light). Baseline said up to 9 stale goldens; not compared to main. |
| 9 | Android `lintStaging bundleStaging` | NOT RUN: time budget. Method: `./gradlew --no-daemon lintStaging bundleStaging`. |
| 10 | iOS Maestro, full `regression` run in one invocation (script copy, fresh simulator, host locale en-BR/pt-BR so the app rendered PT) | FAILED: 1/29 passed. Cause: after the first deep-link flow a system "Open in Bookclub?" dialog persisted and every later flow failed at `auth.landing` (see D3). Invalid as evidence for individual flows. |
| 11 | iOS Maestro, each flow isolated (simulator reboot between flows, fresh fixture server, en-US language/locale), tag `regression` | 13 of 29 PASSED, 16 FAILED (below). Rerun of the 16 failed identically (16/16). |
| 12 | Maestro smoke subset (23 flows tagged `smoke`, from the isolated run) | 10 PASSED, 13 FAILED. Smoke failures: auth.email-verification-resend-retry, auth.reset-link-retry-success, auth.reset-link-terminal-states, auth.sign-in-validation-and-signup-202, auth.signup-validation-and-retry, auth.verify-link-expired-and-invalid, auth.verify-link-replacement, auth.verify-link-retry, club.create-owner-boundary, library.retry-preserves-state, reactions.composer-privacy, reading.progress-projection, search.serialized-add-handoff. |
| 13 | Maestro on Android, all flows | NOT VERIFIED / FAILED to execute (see D4). No flow produced a pass. |
| 14 | Same 10 failing flows on clean `origin/main`, en-US | All 10 FAILED on main too: club.create-owner-boundary, club.past-read-date, home.stat-navigation, library.retry-preserves-state, reactions.composer-privacy, reading.progress-projection, search.serialized-add-handoff, auth.verify-link-retry, auth.email-verification-resend-retry, auth.reset-link-retry-success. Run before the instruction to stop baseline reruns; no further main runs were made. |

iOS Maestro passed (isolated, en-US): auth.account-email-verification, auth.account-password-reset, auth.current-bearer-401, auth.delete-account, auth.email-not-verified, auth.password-reset-request, auth.password-reset-request-retry, auth.restore-and-shell, auth.sign-in-invalid-then-success, auth.sign-out-expired-session, **club.stat-navigation, community.absent, community.rating-and-notes**.

iOS Maestro failed (16): the 13 smoke flows above plus **club.past-read-date, home.stat-navigation, reading.partial-dates**. Not compared to main: auth.reset-link-terminal-states, auth.sign-in-validation-and-signup-202, auth.signup-validation-and-retry, auth.verify-link-expired-and-invalid, auth.verify-link-replacement, reading.partial-dates (6, no main run).

### Baseline noise, as observed
- ~28 stale iOS ParityGolden tests: reproduced (28 unique).
- `testPasswordResetIgnoresResultAfterTheResetScreenIsReplaced`: reproduced on dev (main not re-run).
- `club.past-read-date` fails: reproduced on dev and on main (`A Field Guide to Wonder` not found after add).
- `search.serialized-add-handoff`: **fails on an en-US simulator too** ("In your library" not visible), and fails on main. So it is not PT-BR-specific; it is a broader add-handoff failure. Same family as club.past-read-date, reading.progress-projection (`tab.home` not found on main), reading.partial-dates (`reading.progress.open` not found on dev): flows that add a book via search then navigate. Likely one shared cause, not diagnosed.
- Android goldens: 5 stale in this run.

## 2. Screen-matrix walk (rows touched by prompts 1-11)

Evidence key: M = Maestro flow passed (iOS, fixture); T = unit/API test run in section 1; C = code/screens read only (not verified); F = Maestro flow that failed.

| Row | iOS | Android | Evidence / notes |
|---|---|---|---|
| tab.home (stat tiles) | NOT VERIFIED | NOT VERIFIED | `home.stat-navigation` FAILED on iOS (and on main): after adding one book the want-to-read tile opens a populated list (screenshot shows the book) while the flow asserts the empty state "Make room for a maybe". Flow-vs-app mismatch or add-step failure; not triaged. |
| tab.library (filter from stat tile, empty state) | verified in part | NOT VERIFIED | `club.stat-navigation` passed on iOS. Library via tile checked visually only in the failing home run. |
| tab.search (search detail / add) | NOT VERIFIED | NOT VERIFIED | `search.serialized-add-handoff` FAILED (also on main). |
| book.personal (read date, precision) | NOT VERIFIED | NOT VERIFIED | `reading.partial-dates` FAILED on iOS (`reading.progress.open` not found). API side covered by T (section 3). |
| club.detail (stat tiles, Members entry) | verified (M) | NOT VERIFIED | `club.stat-navigation` passed on iOS. |
| club.members (new; restricted profiles) | NOT VERIFIED | NOT VERIFIED | Covered only if `club.stat-navigation` exercises it; restricted-profile rendering not asserted by a passing flow. API side: restricted members masked (T, `authorization-consistency`, `community.endpoint`). |
| search.detail (community rating/notes) | verified in part (M) | NOT VERIFIED | `community.rating-and-notes` and `community.absent` passed on iOS. |
| sheet.author-books | NOT VERIFIED | NOT VERIFIED | No flow reached it. |
| sheet.page (page report) | NOT VERIFIED | NOT VERIFIED | No passing flow. |
| sheet.past-read-setup | NOT VERIFIED | NOT VERIFIED | `club.past-read-date` FAILED (baseline). |
| reading.history (new; order filter, precision) | NOT VERIFIED | NOT VERIFIED | `reading.partial-dates` FAILED on iOS. API order/precision covered by T. |
| sheet.club-book-picker | NOT VERIFIED | NOT VERIFIED | No passing flow. |
| sheet.safety-report (community_note) | NOT VERIFIED | NOT VERIFIED | API report path covered by T (`community.endpoint` "reports a Community Note"); no UI evidence. |
| sheet.club-limit (2 clubs) | NOT VERIFIED | NOT VERIFIED | `club.create-owner-boundary` FAILED (`club.create.submit` not found; also on main). |

## 3. Scenario matrix

API evidence = vitest on the Docker test_db at 69902a7 (run 2 passed). UI evidence = iOS Maestro on the fixture server. Android UI: none.

| Scenario | API (test_db) | iOS UI (fixture) | Android UI |
|---|---|---|---|
| Date precision year/month/day through past read, page report, history | PASSED: `partial-dates.endpoint` (normalizes month/year to period start, echoes precision, round-trips `readAt`), `past-read-club-books.endpoint` ("stores month and year at period start and propagates precision to member records"), `partial-read-dates-migration` (backfill, user TZ vs UTC) | NOT VERIFIED (`reading.partial-dates` FAILED; `club.past-read-date` FAILED) | NOT VERIFIED |
| Both sort orders | PASSED: "orders by recordedAt by default and by effective read date for order=read"; unknown order rejected | NOT VERIFIED | NOT VERIFIED |
| Streak unchanged after backdated entry | PASSED: "readAt never leaks into derived computations" (startedAt/completedAt/Badge duration, default order, engagement buckets, Club tracking, never expands month/year to a day) | NOT VERIFIED | NOT VERIFIED |
| Future dates rejected | PASSED: "rejects ... a future day but accepts the current month"; "judges a day against the user's timezone, not UTC" | NOT VERIFIED | NOT VERIFIED |
| Stat tile to list agreement, incl. zero counts | n/a | PASSED for `club.stat-navigation`; `home.stat-navigation` FAILED (mismatch above) | NOT VERIFIED |
| Members screen with restricted profiles | PASSED (masking of restricted/suspended authors in `community.endpoint`; Club authorization tests) | NOT VERIFIED | NOT VERIFIED |
| Community rating 0/1/many voters | PASSED: "absent at zero voters and present from one voter up", rating 0 rejected, 0.5-5 averaged, restricted/banned excluded, recompute on delete, page aggregation in one query | `community.absent` PASSED; `community.rating-and-notes` PASSED (fixture, not 0/1/many exhaustively) | NOT VERIFIED |
| Community note create/share/revert/report/masked | PASSED: default not shared, revert with explicit false, private cannot be shared, opt-in kept across audience change, DB invariant, opaque note id, restricted authors masked, report with author visible only to operators | `community.rating-and-notes` PASSED (extent per flow; UI report path not confirmed) | NOT VERIFIED |
| Dynamic Type / font scale extremes | n/a | NOT RUN: method `xcrun simctl ui <id> content_size accessibility-extra-extra-extra-large` then rerun fixed flows | NOT RUN: `adb shell settings put system font_scale 2.0`; Compose large-text goldens exist but 2 of them are stale/failing |
| PT-BR | n/a | PARTIAL: the first (cascading) run rendered PT on an en-BR/pt-BR simulator; flow selectors accept EN and PT. No PT assertions made | NOT RUN |
| Dark mode | n/a | NOT RUN: `xcrun simctl ui <id> appearance dark` | NOT RUN: `adb shell cmd uimode night yes` |
| Offline and retry | n/a | PARTIAL: `library.retry-preserves-state` FAILED (also on main) | NOT RUN |
| Old app build vs new API | PARTIAL: additive contract; idempotency test "treats omitted like null and day" for omitted `precision`; `openapi:check` passed | NOT RUN: install the last released iOS build against the fixture/test API | NOT RUN: same on Android |

## 4. Gaps, defects, unverified items

Defects and findings
- D1 (API): `seed-staging-club.test.ts` timed out on run 1 and one isolated rerun, passed otherwise. Follow-up: raise the test timeout or cut fixture cost; confirm on CI.
- D2 (App, iOS): 16 of 29 Maestro flows fail in isolated en-US runs; 10 checked ones fail identically on main. 7 of the 8 stat/community/past-read/partial-date target flows have no passing UI evidence (club.stat-navigation, community.absent, community.rating-and-notes pass). Follow-up: diagnose the shared search-add / navigation failure (suspects: simulator performance, fixture state, a regression older than prompts 1-11).
- D3 (App test harness): a full-suite iOS Maestro run cascades once an "Open in Bookclub?" system dialog appears (deep-link flows), failing every later flow at `auth.landing`. Repro with `scripts/maestro/run-ios.sh`. Follow-up: dismiss/avoid the dialog, or run flows with a simulator reboot between them as I did.
- D4 (Android harness): Maestro against the emulator was unusable here. Full run: 29 failed (first flow reached login; the rest failed in <1 s). Isolated flow: alternating sub-100 ms failures with no message, or login rejected ("email and password don't match") with no request visible in the fixture log, even though `adb reverse` was set and `nc` from the device reached the fixture. Not diagnosed (suspects: emulator Android 17 loopback/local-network behavior, Maestro driver after force-stop). Follow-up: retry on a GPU-accelerated emulator or the owner's device, with `adb reverse tcp:38765 tcp:38765` and an APK built with `-PbookclubApiBaseUrl=http://127.0.0.1:38765`; do not add `ACCESS_LOCAL_NETWORK`.
- D5 (App, iOS): `home.stat-navigation` assertion disagrees with observed UI (want-to-read list shows the added book while the flow expects empty). Needs a human decision on which is wrong.
- D6: iOS `search.serialized-add-handoff` is not locale-related (fails on en-US).
- D7: stale goldens: iOS 28, Android 5. Regenerate deliberately; not in scope here.
- D8: disk filled during the run (derived data); one golden run aborted and was rerun. No product impact.

Unverified / NOT RUN
- All Android UI scenarios; Android `lintStaging bundleStaging`; Dynamic Type, dark mode, offline and old-client runs on both platforms; iOS `reading.partial-dates`, `club.past-read-date`; Members restricted-profile UI; Safety Report UI for notes; 0/1/many rating UI.
- Not compared to main: Android golden count, iOS golden count, 6 isolated iOS failures listed above.

## 5. Owner questions still open
1. Terms/deletion pages community-notes clause.
2. pt-BR privacy text needs a legal read.
3. perClub composer switch is hidden, so new notes are private only.
4. Safety Report evidence retention undefined.
5. CONTEXT.md drift: five Open Clubs / ten Memberships vs server 2 and 2.
6. Store-form category mapping unverified.
7. Staging data check for pre-existing rating-0 rows (migration 0041 nulls them) never run; needs staging access.
8. Android 17 Maestro networking needs `adb reverse`.

## 6. Proposed follow-ups
1. Diagnose D2/D5 (shared add-to-library failure) before trusting iOS Maestro as a Phase 1 gate; add a per-flow simulator reset (D3).
2. Resolve D4 and run all flows on Android.
3. Run section 3's NOT RUN scenarios (dark, font scale, PT-BR assertions, offline, old client) once D2/D4 are fixed.
4. Fix or raise the timeout on the seed test (D1).
5. Run the migration 0041 rating-0 query on staging.
6. Regenerate or retire stale goldens (D7).

## 7. Owner sign-off checklist
- [ ] API `pnpm check` accepted (passed on rerun; D1 understood).
- [ ] iOS unit tests accepted (only the known-red test fails).
- [ ] Android unit/lint/assemble accepted.
- [ ] Accept or reject the Maestro gap: iOS 13/29 pass, Android none, key Phase 1 flows (partial dates, past read, home stats) unverified.
- [ ] Dark mode, font scale, PT-BR, offline and old-client scenarios run or explicitly waived.
- [ ] Staging rating-0 check done.
- [ ] Open questions in section 5 answered.
- [ ] Phase 2 (billing) unfrozen: yes / no. Owner: ____  Date: ____

Artifacts (Maestro screenshots, logs) were kept in the session scratchpad and not committed.
