# Path audit — prioritized fix list

Date: 2026-09-07. This is the consolidated assessment of the iOS and Android
client paths, with a targeted review of the authentication, email, and book
provider dependencies. It is an audit artifact only: no product source, test,
backend, deployment, or live data was changed.

The audited baseline is app `0fbc76e` plus the pre-existing search-gating change
`d9fabc0`; the current documentation checkout is `0282c56`. The active API
revision is `0aecccb`, the recorded staging deployment is
`dpl_4FWepYT3LtiyFNXqMpPmsgfRr9GP`, and the contract contains 88 operations.
The detailed evidence remains in [auth and delivery](</Users/lgfrota/Projects/Personal/bookclub-app/docs/audits/2026-09-07-path-audit/auth-and-delivery.md>), [iOS general](</Users/lgfrota/Projects/Personal/bookclub-app/docs/audits/2026-09-07-path-audit/ios-general.md>), [Android](</Users/lgfrota/Projects/Personal/bookclub-app/docs/audits/2026-09-07-path-audit/android.md>), and [iOS Clubs](</Users/lgfrota/Projects/Personal/bookclub-app/docs/audits/2026-09-07-path-audit/ios-clubs.md>).

The consolidated active queue is **6 P1 fixes and 14 P2 fixes**. Cross-platform
duplicates are counted once; the code links show each affected implementation.
Cookie policy and future-enum handling are separate hardening items and are not
included in that defect count. The 20 rows are prioritized fixes and
improvements; the CI gate and Club summary fan-out are quality/cost work rather
than claims of current runtime failure.

## Executive answer to the two reported failures

**Email failure.** The historical incident is confirmed: Resend returned HTTP
403 at 02:58:54, 03:00:23, and 03:21:32 UTC on September 7 because the testing
sender was restricted to the owner's address. Later deliveries at 03:40,
03:55, and 04:16 succeeded after the verified sender was in use. The current
auth path still acknowledges signup/reset/verification before its asynchronous
email delivery has a durable retry or resend state, and the app copy describes
a password-setup link while the active contract sends an email-verification
link. The friend's failure cannot be tied to the current deployment without
the affected build and timestamp.

**ClubBook add failure.** The iOS client sends the required `source`,
`externalId`, and `clientMutationId` in the add POST. A selected search result
can nevertheless fail when the backend performs its second exact-provider
lookup, for example because the volume is unavailable or has invalid page
metadata; iOS collapses those cases into generic “add failed” copy. This is a
credible candidate for the reported error, not a confirmed correlation. The
provider lookup should remain server-authoritative while the client exposes an
actionable reason. The search service also has a separate page-prefix request
cost described below.

## Ordered fixes

| ID | Priority / platform | Trigger and impact | Evidence | Fix and acceptance |
| --- | --- | --- | --- | --- |
| FIX-01 | P1 · Android | Resetting a password while signed in sets `SignedOut` but leaves the prior product projection and `productHasLoaded` flag. A later login can skip loading and show the first user's private library, clubs, or badges. | [`SessionViewModel.kt:2743-2777`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2743), [`SessionViewModel.kt:2895-2963`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2895) | Route successful reset through the complete signed-out cleanup: invalidate the session generation, clear product state, routes, errors, intents, and jobs. Acceptance: reset user A, sign in user B, and observe no A data or skipped B load. |
| FIX-02 | P1 · iOS | A transient launch `/auth/me` failure marks restore finished while retaining the token. Foreground refresh is gated by `currentUser`, so the valid saved session can remain stranded until relaunch. | [`ContentView.swift:694-698`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ContentView.swift:694), [`AuthService.swift:275-306`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AuthService.swift:275) | Distinguish recoverable restore failure from invalid credentials and retry on foreground or through an explicit retry. Acceptance: failure then recovery enters the shell; `401` clears the token; repeated transient failures preserve it. |
| FIX-03 | P2 · iOS | Verification token A can publish a late error or loading flag into token B, and reopening the same token resets the screen without restarting its `.task(id:)`. | [`ContentView.swift:740-750`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ContentView.swift:740), [`ContentView.swift:806-809`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ContentView.swift:806), [`AccountViewModel.swift:206-235`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AccountViewModel.swift:206) | Fence every success, error, and defer write by token and generation; deliberately restart or preserve a terminal result for equal-token reopen. Acceptance: A→B, cancellation, late A completion, and A→A after success/failure leave only the active token's state. |
| FIX-04 | P1 · Backend/auth flow | Auth returns `202` while `waitUntil` delivery can lose a Resend timeout, `403`, `429`, or recoverable `5xx`. There is no durable outbox, retry schedule, delivery state, or user-visible resend recovery. | [`better-auth.ts:63-82`](/Users/lgfrota/Projects/Personal/bookclub-api/src/plugins/auth/better-auth.ts:63), [`auth-email.ts:151`](/Users/lgfrota/Projects/Personal/bookclub-api/src/plugins/email/auth-email.ts:151) | Persist a delivery job before acknowledgement, retry recoverable failures with bounded backoff, classify permanent sender/configuration failures, and provide non-enumerating resend recovery. Acceptance: a simulated provider failure eventually delivers without a second signup/reset command. |
| FIX-05 | P1 · iOS + Android | Personal, Club, and Shared Reading commands often create a fresh UUID inside the service or ViewModel for every retry. A committed command with a lost response can be repeated as a new create, delete, transition, vote, or update. | iOS [`UserBookService.swift:249-324`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:249), [`ClubsView.swift:1600-1942`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1600); Android [`ProductRepository.kt:64-137`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:64), [`SessionViewModel.kt:1025-1244`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1025) | Let the intent owner create and retain the ID and exact payload until the outcome is known. Use separate retained IDs for each step of a two-phase operation. Acceptance: response-less retry sends identical JSON and ID, converges to one server outcome, and gives a new ID only to a changed or new intent. Newer lifecycle, leave, ownership, invitation-revoke, and ClubBook-management coordinators already follow this model. |
| FIX-06 | P1 · iOS + Android | iOS first-page save creates a reading record and then posts progress, but the local record is installed only after progress succeeds. Android has the same two-step start; its completion correction can delete the old record and then fail before the replacement create. A response-less retry can orphan or duplicate history. | iOS [`LibraryModels.swift:600-612`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:600), [`UserBookService.swift:297-312`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:297); Android [`SessionViewModel.kt:1025-1077`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1025), [`SessionViewModel.kt:1134-1150`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1134) | Install and retain the created record before the second step; persist each step ID and exact payload, and reconcile deletion-before-failed-create before allowing another correction. Acceptance: create-success/progress-failure and delete-success/replacement-create-failure preserve a recoverable intent, retry with the same IDs, and produce no duplicate history. |
| FIX-07 | P1 · iOS Clubs | The Clubs list turns membership, ClubBook, and reading failures into empty/nil values. Detail seeds from that partial snapshot and currently skips authoritative refresh whenever any snapshot exists, so roster, capacity, and reading capabilities can be wrong. | [`ClubsView.swift:1147-1215`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1147), [`ClubsView.swift:3073-3074`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:3073), [`ClubsView.swift:3721-3725`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:3721) | Preserve the last coherent snapshot, mark partial loads recoverable, and reconcile detail when the cache is partial or stale. Acceptance: any one failed fan-out request cannot appear as authoritative emptiness, and capabilities derive only from coherent data. |
| FIX-08 | P2 · Android Clubs | Dismissing a ClubBook picker clears `bookPickerAddingId` while the add coroutine continues. Reopening permits overlapping POSTs, and the old completion can close or overwrite the new picker. The backend reuses the existing ClubBook for the same provider book, so this is a presentation/state race rather than evidence of duplicate same-book rows. | [`SessionViewModel.kt:2403-2447`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2403), [`SessionViewModel.kt:423-437`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:423), [`SessionViewModel.kt:2426-2435`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2426) | Keep the add intent alive across presentation changes, serialize dismissal, and fence completion by picker generation. Acceptance: dismiss/reopen cannot apply an old completion to a newer picker; retry uses its retained ID and the accepted ClubBook is installed once. |
| FIX-09 | P2 · iOS + Android | iOS sign-in and signup lack an immediate single-flight guard; its password-reset request already guards submission, while reset confirmation remains a smaller optional gap. Android sign-in, signup, reset request, and reset confirmation can all be duplicated through keyboard/IME actions while pending, causing competing state or rate-limit consumption. | iOS [`AccountViewModel.swift:237-277`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AccountViewModel.swift:237), [`AccountViews.swift:114-127`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AccountViews.swift:114); Android [`SessionViewModel.kt:2667-2713`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2667), [`BookclubApp.kt:394-397`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:394) | Guard each unguarded model operation before the first suspension and ignore equivalent IME events until terminal completion. Acceptance: button and keyboard repeats issue one request, while a new post-result attempt remains possible. |
| FIX-10 | P2 · CI | The iOS contract workflow builds for testing but does not run functional tests; native parity CI runs only `ParityGoldenTests`. Auth, mutation, networking, and contract regressions can pass CI. | [`api-contract.yml:30-36`](/Users/lgfrota/Projects/Personal/bookclub-app/.github/workflows/api-contract.yml:30), [`native-parity.yml:21-29`](/Users/lgfrota/Projects/Personal/bookclub-app/.github/workflows/native-parity.yml:21) | Add a bounded simulator step for `BookclubTests` and `BookclubContractTests`, while keeping screenshot/parity tests as a separate visual check. Acceptance: CI logs prove both functional suites execute and fail the PR on a regression. |
| FIX-11 | P2 · iOS + Android | Personal reading-history pagination requests 100 rows but stops after ten pages even when `hasNextPage` is true. UserBook truncation is not a current normal-account issue because the backend caps UserBooks at 500; reading records have no equivalent cap. | iOS [`UserBookService.swift:199-243`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift:199); Android [`ProductRepository.kt:21-47`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:21); backend cap [`user-books.repository.ts:30,114-120`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/user-books/user-books.repository.ts:30) | Follow `hasNextPage` with forward-progress and safety validation; surface a recoverable failure when the guard trips instead of partial success. Acceptance: 1,001 reading records load completely and a never-ending page chain fails visibly. |
| FIX-12 | P2 · iOS | Reading deletion captures an array index before awaiting DELETE. Reload/reorder during the await can make the index stale, causing a crash or leaving the target row visible. | [`LibraryModels.swift:931-947`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift:931) | Re-find by stable record or UserBook ID after the await. Acceptance: a gated delete plus reload cannot mutate another book or trap, and removes the target when still present. |
| FIX-13 | P2 · iOS | An old Search page-2 failure writes `errorMessage`, and an old first-page completion can clear the current `isSearching` flag through an unconditional defer. Existing cancellation and success guards protect the current result array and submitted term. | [`BookSearch.swift:389-417`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:389), [`BookSearch.swift:454-493`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:454) | Fence only error and loading-phase writes with the request generation. Acceptance: releasing old page-2 failure or first-page completion after a replacement query cannot change the current error or loading state, while current-generation errors remain retryable. |
| FIX-14 | P2 · iOS | Page-save presenters turn failures into an inline message but the sheet receives only `Void` and dismisses after completion. The page/finish target is lost and retry requires re-entry. | [`UserBookView.swift:787-802`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift:787), [`UserBookView.swift:915-1009`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift:915) | Return a save outcome and keep the sheet open with the target and a Retry action for recoverable failures; dismiss only after success, or preserve an equivalent presenter-level retry. Acceptance: failed existing and first-start saves retain input and successful save dismisses once. |
| FIX-15 | P2 · iOS Clubs | A search result with `google_books` and an external ID is shown as addable, but the add can fail on a second provider lookup or invalid page count. Only capacity has specific copy; the reader gets generic failure and no corrective action. This is a candidate explanation for the reported ClubBook failure, not a confirmed root cause. | [`BookSearch.swift:120-124`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:120), [`ClubsView.swift:7320-7343`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:7320), backend [`books.services.ts:90-112`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/books/books.services.ts:90) | Share a stable resolved snapshot or expose addability reasons while keeping server validation. Acceptance: unavailable, invalid metadata, provider unavailable, and capacity cases are distinguishable; retry is one retained command. |
| FIX-16 | P2 · Backend book search | For provider-only results, each API page rebuilds the provider prefix from offset zero. With native 20-result pages, API pages 1–5 can issue `1+2+2+3+3 = 11` provider GETs for 101 candidates, consuming budget and adding latency. | [`books.services.ts:47-61`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/books/books.services.ts:47), [`books.adapter.ts:90-119`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/books/books.adapter.ts:90), [`books.adapter.ts:186-190`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/books/books.adapter.ts:186) | Cache/coalesce normalized provider ranges or implement stable incremental paging while preserving local-first ordering, dedupe, expiry, and user budgets. Acceptance: page 2 does not re-fetch page 1, and a provider-spy test verifies request and budget counts. |
| FIX-17 | P2 · Android Clubs | After deleting a ClubBook, Android removes the row but leaves a full `bookPolicy`, so Add Book remains disabled until an unrelated refresh. | [`SessionViewModel.kt:2546-2587`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2546), [`ProductModels.kt:290-300`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductModels.kt:290) | Apply the server-returned policy or refresh the Club; if updating locally, decrement `availableClubBooks` when the deleted row was in the `available` state, then reconcile with the server. Acceptance: full → delete → Add Book is immediately enabled and later refresh agrees. |
| FIX-18 | P2 · Android | API cancellation for an old bearer becomes an ordinary failure in shared-reading and shared-vault loaders. Sign-out does not cancel those jobs, so a discarded request can publish a visible error into signed-out or new-session state. | [`ApiClient.kt:156-168`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:156), [`ApiClient.kt:274-280`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:274), [`SessionViewModel.kt:1533-1568`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1533) | Rethrow `CancellationException`, fence all authenticated completions by session generation, and invalidate every detail loader at the boundary. Acceptance: sign out/re-sign in during each request produces no old data or error. |
| FIX-19 | P2 · iOS + Android product flow | Both clients tell a new reader to use a password-setup link, while the active contract retains the submitted password and sends a verification link. The recovery screen has no clear resend path. | iOS [`AppSettings.swift:407-413`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AppSettings.swift:407), [`AccountViews.swift:370-408`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AccountViews.swift:370); Android [`BookclubApp.kt:557-566`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:557), contract [`bookclub-api-v1.openapi.json:198-205`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json:198) | Align copy and verification state with the active contract, then provide or document a deliberate non-enumerating resend route. Acceptance: signup, delivered link, success/failure state, and next sign-in instruction describe one operation in both locales. |
| FIX-20 | P2 · iOS + Android Clubs | Each Club summary fans out into one Clubs GET plus three collection reads per Club, even when the list only needs aggregate fields. The exact shape is `1 + 2N + ΣPᵢ` and becomes `1 + 3N` with one ClubBook page, increasing latency and the chance of partial snapshots. | iOS [`ClubsView.swift:1147-1215`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift:1147); Android [`ProductRepository.kt:208-225`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:208) | Add a coherent aggregate summary payload or lazy-load collection details while preserving complete detail reads and freshness rules. Acceptance: list rendering uses one summary per Club, detail reconciliation remains authoritative, and a failed lazy collection cannot masquerade as an empty complete snapshot. |

## Request cost and avoidable work

These are code-derived logical counts, not traffic measurements. `N` is the
number of Clubs; `P`, `R`, and `Q` are the pages fetched for ClubBooks, Shared
Reading rounds, and polls. A fresh read needed to make a screen authoritative
is counted as actual work even when it is expensive.

| Path | Actual current shape | Avoidable or repeated work |
| --- | --- | --- |
| Home/Library collections | iOS/Android fetch `Nᵤ` UserBook pages and `Nᵣ` reading-record pages; at limit 100, current backend UserBooks are at most 5 pages, while reading history is client-capped at 10. | The ten-page reading cap silently drops data. A malformed `hasNextPage` chain must fail rather than loop indefinitely. |
| Club list | One Clubs GET plus three request families per Club: exact shape `1 + 2N + ΣPᵢ`; with one ClubBook page this is `1 + 3N`. Requests launch concurrently. | The fan-out is mostly required for a complete aggregate. Avoidable waste is treating failed calls as empty and then suppressing the detail reconciliation; optimize only with a coherent snapshot/cache contract. |
| Direct Club detail | `3 + P` requests: Club, memberships, ClubBooks pages, and readings. Shared Reading adds `R + Q`; ClubBook vault adds its list request. | Cached partial snapshots suppress this fresh read, creating correctness risk. The fix is a freshness/coherence decision, not simply fewer GETs. |
| Search and add | One search GET per qualifying uncached query and one more per explicit page; one add POST. Personal add is one `createUserBook` POST. | Club add performs a second exact-provider lookup when the Book is not local. Current backend pages 1–5 can repeat provider prefixes: `1+2+2+3+3 = 11` provider GETs for 101 candidates under the stated 20-row assumption. |
| Personal page save | Existing record: one progress POST. First start: create-record POST plus progress POST; finish can add one transition POST. Rating/notes are one PATCH; deletes are one DELETE each. | Two-phase first save has no durable step recovery, and generic mutation retries use new IDs. |
| Auth and profile | One logical request per sign-in, signup, reset request/confirm, verification, profile PATCH, or sign-out. Auth email dispatch is asynchronous after the accepted response. | Duplicate IME submissions add repeated auth commands. Email delivery failures are currently lost after acknowledgement without durable retry. |

## Recommended execution order

1. Fix durable email delivery, Android session isolation, iOS restore and
   verification, and auth single-flight behavior (FIX-04, FIX-01–FIX-03, and
   FIX-09); align the verification copy/recovery path alongside them (FIX-19).
2. Make mutation IDs durable, repair both phases of first-save/completion
   correction, and restore coherent Club snapshots (FIX-05–FIX-08).
3. Address pagination, stale completion/error handling, page-save recovery,
   Club capacity, provider error detail, provider-prefix reuse, and loader
   cancellation (FIX-11–FIX-18 and FIX-20).
4. Add the functional CI gate (FIX-10). It can start immediately in parallel
   with the earlier fixes; it should run before those fixes are considered
   complete. Keep screenshot/parity CI as a separate visual gate.

## Checks and safeguards that passed

- `scripts/contracts/check-bookclub-api.sh` passed, product parity passed, and
  `scripts/contracts/test-bookclub-api.sh` passed its 22 negative probes.
- The iOS Staging `build-for-testing` passed. The two XCTest result summaries at
  `/private/tmp/bookclub-ios-derived/Logs/Test/Test-Bookclub-2026.09.07_17-31-04--0300.xcresult`
  and `/private/tmp/bookclub-ios-derived/Logs/Test/Test-Bookclub-2026.09.07_17-31-35--0300.xcresult`
  contain 7 + 2 = 9
  passed tests, with zero failures or skips. The Android XML results contain
  12 `ProductRepositoryTest` plus 2 `ClubBookSearchRequestGateTest` cases = 14
  passed, with zero failures, errors, or skips (`BUILD SUCCESSFUL`, Android
  Studio bundled JDK and cached Gradle/AGP). These are 23 focused tests total.
- The temporary source-shaped auth probes were simplified-model simulations,
  not calls through production methods; they are illustrative only and are not
  reproduction evidence. Auth findings remain static until production-method
  tests are added.
- No old-bearer data crossover is claimed. Android's authenticated response
  check is present before status handling; the remaining static concern is
  cancellation being handled as a visible loader error. iOS route tombstones,
  returned-member replacement, Shared Reading poll validation, and newer
  lifecycle/leave/ownership/invitation/ClubBook-management intent retention
  were checked as safeguards and were not ranked as defects.
- The backend review confirmed the current 500 UserBook cap, ClubBook
  authorization/capacity/provider tests, and the required ClubBook add payload.
- AASA returned 200 with matching app IDs for `/auth/*` and `/invite`; missing
  verification token returned a safe 400. The delivered verification path is
  `/auth/verify-email`; the root `/verify-email` 404 is not a finding.

## Historical, remediated, and deferred items

- **Historical deployment incident:** Resend HTTP 403 was verified for the
  testing sender at the timestamps above. Current sender verification and the
  latest three deliveries succeeded; no claim is made that the sender remains
  broken or that those logs identify the friend's build.
- **Release gate, outside the runtime defect count:** the fresh live check of
  `https://bookclub-api-staging.vercel.app/.well-known/assetlinks.json`
  returned `404 NOT_FOUND`. Android browsers and the custom-scheme/manual
  fallback remain implemented. Publish the Play signing fingerprint before
  treating verified App Links as ready; see
  [`staging-distribution.md:301-310`](/Users/lgfrota/Projects/Personal/bookclub-app/docs/release/staging-distribution.md:301).
- **Separate hardening:** `BookSearchItem.Source` is a closed enum. The
  active schema currently has only `google_books` and `manual`, but a future
  source would fail the whole Search response. Preserve unknown raw values and
  fail closed for mutation when the source is expanded ([`BookSearch.swift:79-82`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookSearch.swift:79)).
- **Separate hardening:** the backend forwards `Set-Cookie`; app-runtime cookie
  behavior and persistence remain unverified. No memory-only guarantee
  violation is claimed. Define and test
  one bearer/cookie policy before relying on either session transport
  ([`auth.controller.ts:23-37`](/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/auth/auth.controller.ts:23), [`AuthService.swift:118-131`](/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AuthService.swift:118)).
- **Coverage gap:** screenshot/parity CI is a visual regression check and is
  passing; it does not substitute for the missing iOS functional and contract
  test execution in FIX-10. No live signup, mutation, provider call, or email
  send was performed, and the available Vercel logs were too sparse to provide
  traffic totals or incident correlation.

The reports do not claim that this static audit found every runtime defect.
