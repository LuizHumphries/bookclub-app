# Android visible-path audit — 2026-09-07

Scope: Android authentication-bound product paths, including Home, Library,
Search, personal-book detail, Account, Badges, Clubs, club-book management,
Shared Reading, invitations, and Android App Links. This is an evidence-only
audit. No production or test source was changed. The current OpenAPI authority
is the pinned snapshot
[`0aecccb83814d320ccd9031ef8013b81ddd888db`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json).
The search-gating change is pre-existing baseline commit
[`d9fabc0`](https://github.com/LuizHumphries/bookclub-app/commit/d9fabc0ad0bf90e1689f6801d1de658e098e945c),
and is not attributed to this audit.

## Findings

### P1 — Password reset bypasses the full signed-out cleanup

Evidence: `resetPassword` calls the repository and, on success, changes only
`session` to `SignedOut` while leaving the existing `ProductUiState` in place
([`SessionViewModel.kt:2743-2777`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2743)). The repository deletes the device credential after the reset succeeds
([`AuthRepository.kt:209-225`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/auth/AuthRepository.kt:209)). The normal `applyAuthResult(SignedOut)` path instead increments the session generation, sets `productHasLoaded = false`, resets the product projection, clears generation maps and mutation intents, and cancels jobs ([`SessionViewModel.kt:2895-2963`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2895)).

Static reproduction trace: start with an authenticated user whose product has
loaded, open a reset link while still signed in, and complete the reset. The
state becomes signed out, but `productHasLoaded` remains true and the previous
library/clubs/badges projection remains in memory. Sign in as another user;
`applyAuthResult(Authenticated)` calls `loadProduct()` without `force`, and
`loadProduct` returns immediately when `productHasLoaded` is true
([`SessionViewModel.kt:648-656`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:648)). The second user can therefore see the first user's projection and the expected reload is skipped.

Impact: password reset is an account boundary that can expose stale private
library, club, reading, and badge state across users on the same process.

Fix: route successful reset through the same complete session-boundary cleanup
as `applyAuthResult(SignedOut)`, including clearing product state, generation
state, intents, and jobs before the next login.

Acceptance: reset while signed in, sign in as a second user, and verify that
no first-user rows, routes, errors, mutations, or cached projections remain;
the second session performs the expected product and badge loads.

### P2 — Auth submissions can be duplicated through keyboard actions while a request is in flight

Evidence: `signIn` and `createAccount` both call `submit`, which sets
`isSubmitting` but has no early-return guard before launching another
operation ([`SessionViewModel.kt:2667-2713`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2667), [`2890-2893`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2890)). The visible buttons disable while submitting ([`BookclubApp.kt:404-412`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:404), [`492-500`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:492)), but the password-field IME Go handlers invoke the same actions without checking that state ([`394-397`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:394), [`485-488`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:485)). The forgot-password request and reset-confirm actions have the same ViewModel-side gap ([`SessionViewModel.kt:2716-2740`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2716), [`2743-2777`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2743)); their IME and button handlers also remain callable while loading ([`BookclubApp.kt:527-547`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:527), [`645-674`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:645)).

Scenario: submit with keyboard Go and press Go again, or press Go while the
first request is still pending. The client can issue duplicate sign-in,
signup, password-reset-request, or password-reset-confirm calls. Signup and
account endpoints may rate-limit or reject the second call, while reset and
sign-in retries can produce competing state updates.

Fix: make every auth command idempotent at the ViewModel boundary with an
immediate `isSubmitting` guard, and disable or ignore every equivalent IME
action while pending. Clear the guard exactly once when the matching operation
completes or fails.

Acceptance: repeated button and IME events during one pending auth operation
produce exactly one request; a new attempt after the result is allowed.

### P1 — Personal mutation intents are not retained through ambiguous recovery

Evidence: the repository creates a new UUID by default for each unsafe call
([`ProductRepository.kt:64-137`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:64)). Personal ViewModel commands call those defaults without a retained intent ID: page save creates a record and then posts progress ([`SessionViewModel.kt:1025-1077`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1025)), completion correction deletes and then creates a new record ([`1134-1150`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1134)), and rating, notes, user-book deletion, and reading deletion do the same ([`1154-1244`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1154)). The repository contract requires a `clientMutationId` for create, update, delete, and progress ([`bookclub-api-v1.openapi.json:6479-6511`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json:6479), [`8241-8283`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json:8241), [`9024-9045`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json:9024), [`9542-9575`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json:9542)).

Scenario: on the first page save, `createReadingRecord` commits but the
following progress request loses its response. The success callback that would
install the new record is never reached, so the local entry still appears to
have no active record. A retry creates another record request with a new ID.
`correctCompletion` has a second failure mode: delete can commit before the
replacement create fails, leaving the local and server histories split with no
retained recovery intent.

Impact: response-less connectivity failures can duplicate a start, repeat a
destructive operation, or strand progress/history. The existing
`MutationIntentStore` covers selected Club actions, but not these personal
commands ([`MutationIntentStore.kt:15-38`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/MutationIntentStore.kt:15)). The same gap remains in several Shared Reading commands and membership/settings/delete-Club paths that call repository defaults without passing a retained ID ([`SessionViewModel.kt:1571-1840`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1571), [`2231-2400`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2231)).

Fix: make the coordinator own each semantic intent and persist its exact
payload and mutation ID until the outcome is known. First-start page save must
retain the created record and use separate retained IDs for create and progress;
retrying either transport failure must reuse its ID and payload.

Acceptance: a response-less retry sends the same ID and payload, never a second
create for the same start, and converges after each step. A changed edit or
explicit new tap receives a new ID. Cover start, page, completion correction,
rating, notes, reading deletion, and user-book deletion.

### P2 — Club-book add can overlap after dismissal and let an old completion clobber a reopened picker

Evidence: `addClubBook` blocks only while `bookPickerAddingId` is non-null and
does not retain a mutation intent ([`SessionViewModel.kt:2403-2447`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2403)). The picker’s Cancel action remains enabled during this operation ([`ClubSheets.kt:814-863`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/ClubSheets.kt:814)), while `dismissSheet` and `closeAllSheets` reset `bookPickerAddingId` and the rest of the picker state ([`SessionViewModel.kt:423-437`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:423), [`585-603`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:585)). The original coroutine continues and its success handler closes all sheets again ([`SessionViewModel.kt:2426-2435`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2426)).

Scenario: tap Add on result A, dismiss the picker while the POST is in flight,
reopen it, and tap Add on result B. The cleared guard permits overlapping
distinct `createClubBook` POSTs. The server reuses an existing ClubBook for the
same provider book, so this is not evidence of duplicate same-book rows. The
observable defect is that whichever response completes later can close the
newly reopened picker and overwrite the current flow’s visible projection.

Impact: overlapping writes create stale presentation and can apply an older
completion to a newer picker intent. The committed search gate reduces
duplicate search GETs, but it does not guard the add POST.

Fix: keep the add intent alive across presentation changes, disable or
serialize dismissal while it is pending, and reconcile a response-less retry
with the same mutation ID. Do not let an old completion close a newer picker
instance.

Acceptance: dismissal/reopen during an add produces at most one POST per
intent; a retry reuses the same ID; a late completion cannot clear or close a
new picker; the accepted ClubBook is installed exactly once.

### P2 — Successful ClubBook deletion leaves capacity permanently full in local state

Evidence: the successful delete path removes the book from the snapshot but
does not update `bookPolicy` or request a detail refresh
([`SessionViewModel.kt:2546-2587`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2546)). Capacity is derived solely from `availableClubBooks >= maxAvailableClubBooks` ([`ProductModels.kt:290-300`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductModels.kt:290)), and the Club detail and picker suppress Add Book while that flag is true ([`ClubScreens.kt:2475`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt:2475), [`ClubSheets.kt:821-830`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/ClubSheets.kt:821)).

Scenario: a full Club has `availableClubBooks == maxAvailableClubBooks`; delete
one eligible ClubBook successfully. The row disappears, but the policy remains
full, so Add Book remains hidden or the picker opens with the full notice until
some unrelated refresh.

Fix: install a server-returned policy/projection, or refresh the affected Club
after accepted deletion. If doing an immediate local update, decrement
`availableClubBooks` when the deleted book was in the `available` state, then
reconcile with the server.

Acceptance: full -> delete -> Club detail immediately permits Add Book and the
next add succeeds; a later refresh cannot reverse a correct server policy.

### P2 — Session-bound loaders turn discarded late requests into visible errors

The API client does fence authenticated late responses before status handling and
decoding ([`ApiClient.kt:156-168`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:156)); this audit does not claim that an old-bearer 2xx directly repaints a new session. The narrower defect is that the client raises `CancellationException` for a request whose bearer changed ([`ApiClient.kt:274-280`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:274)), while several ViewModel jobs wrap the call in `runCatching` and handle that cancellation as an ordinary failure. Sign-out cancels product, badges, normal search, and club-book-search jobs, but not the shared-reading and shared-club-book jobs ([`SessionViewModel.kt:1533-1568`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1533), [`2139-2167`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2139), [`2949-2963`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2949)).

Scenario: sign out while a shared-reading or shared-vault request is in flight.
The API client discards the old-bearer result by cancellation, but `onFailure`
writes `sharedReadingErrors` or `sharedErrors` into the now-signed-out state.

Fix: rethrow `CancellationException` before generic failure handling and fence
every authenticated completion with session generation. Cancel or invalidate
all detail loaders at the same session boundary.

Acceptance: sign out/re-sign in while each detail request is gated; the old
completion produces neither an error nor data in the new session.

### P2 — Reading-record pagination silently stops after 1,000 records

Evidence: `allPages` requests `limit=100` but stops at its default `pageLimit=10`
even when `hasNextPage` remains true ([`ProductRepository.kt:21-47`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:21)). The contract permits page numbers up to `9007199254740991`, limits up to 100, and makes `hasNextPage` required ([`bookclub-api-v1.openapi.json:10488-10535`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json:10488), [`10886-10904`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json:10886)). Current backend limits make more than 1,000 user books unreachable, so this finding is about reading-record history; the report does not assign a user-book severity from an impossible current dataset. Club list loops also have a 1,000-page guard ([`ProductRepository.kt:333-346`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt:333)), but the current Club maximum is not defined in this app repository, so it remains a verification item rather than a ranked defect.

Impact: older reading history disappears without a recoverable load error,
changing the visible chronological history and derived personal state.

Fix: continue until `hasNextPage` is false with forward-progress validation;
surface a bounded failure instead of returning a partial success when a safety
guard trips.

Acceptance: a fixture with 1,001 reading records returns all records; a page
that never clears `hasNextPage` becomes a recoverable error. Request count is
the number of returned pages.

### P2 — Registration instructions describe a password setup link that the current flow does not use

Evidence: the Android post-signup screen says “Open the link we sent to set your
password, then sign in” ([`BookclubApp.kt:557-566`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:557), [`copy-catalog.json:346-362`](/Users/lgfrota/Projects/Personal/bookclub-app/fixtures/product/copy-catalog.json:346)). The pinned contract says sign-up accepts the password in the request, sends an email-verification link, and instructs the user to sign in with the submitted password ([`bookclub-api-v1.openapi.json:198-205`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json:198), [`238-240`](/Users/lgfrota/Projects/Personal/bookclub-app/contracts/snapshots/0aecccb83814d320ccd9031ef8013b81ddd888db/bookclub-api-v1.openapi.json:238)). Android’s deep-link handler confirms email rather than setting a password ([`SessionViewModel.kt:2847-2877`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:2847)).

Fix: align the copy and verification screen with the deployed signup and
verification operation. This is a client flow/copy correction; the historical
Resend/provider delivery issue remains a separate deployment concern.

Acceptance: the signup screen, verification link, and next sign-in instruction
describe one operation end to end, including the failed/expired-link state.

### Release note — Android App Links still require deployment configuration

The manifest declares HTTPS verification for verification, reset, and invite
paths ([`AndroidManifest.xml:40-51`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/AndroidManifest.xml:40)), but the staging release guide records a current 404 for `/.well-known/assetlinks.json` until the Play app-signing fingerprint is published ([`staging-distribution.md:301-310`](/Users/lgfrota/Projects/Personal/bookclub-app/docs/release/staging-distribution.md:301)). This is a release/deployment gate rather than an Android source defect; HTTPS links fall back to the browser or manual continuation until the association file is live.

## Path and request coverage

Counts are successful logical requests from the current Android code; `N` and
`M` are the number of pages actually fetched, subject to the current guards.
No live API requests were made.

| Path | Current request count |
| --- | --- |
| Session restore | One `GET /v1/auth/me` when a stored session exists; otherwise the public auth path remains local. |
| Signed-in Home/Library load | `listUserBooks`: `N` pages; `listReadingRecords`: `M` pages; one `listClubs`; three requests per returned Club summary (`listClubMemberships`, `listClubBooks`, `listClubReadings`), launched per Club; one coalesced `getBadges`. |
| Personal book detail | Usually no extra request after the product projection; one `getUserBook` when notes are not loaded. Rating or notes: one `PATCH`; existing-record page save: one progress `POST`; first save: create-record `POST` plus progress `POST`; finish adds one transition `POST`; status action: one transition `POST`; history delete: one `DELETE`; user-book removal: one `DELETE`. |
| Search | One `searchBooks` request per submitted query; one additional request per explicit page load; one `createUserBook` `POST` per add intent. Club-book search is one request for the first/new query; the baseline gate in `d9fabc0` makes a repeated in-flight query zero extra requests and a repeated successful exact query a cache hit. |
| Club detail | One `getClub`, one membership list, `listClubBooks` pages, and one club-reading list, launched as the detail fan-out. Shared Reading adds one rounds list and one polls list, each paginated; ClubBook vault adds one shared-entry list. |
| Club-book add/delete | One `createClubBook` `POST` per add intent; one `DELETE` per accepted deletion. Current add serialization does not retain a mutation ID across ambiguous retry. |
| Invitations and membership actions | One list request for invitations; one `revokeInvitation`, membership action, leave, or transfer command per explicit confirmation, with a refresh where the current ViewModel requests one. |
| Account and badges | Name/image: one account `PATCH`; badges: one `GET` while the shared load is not already loaded/in flight. Password reset, email verification, sign-in, and sign-out each make one auth command request and remain subject to the reset/flow findings above. |

## Coverage and limits

Existing Android tests cover repository paging for invitations, ClubBooks,
polls, and rounds, request payload/status handling, capability derivation, auth
repository signup behavior, and the committed club-book search gate
([`ProductRepositoryTest.kt:38-104`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/test/java/com/bookclub/app/core/product/ProductRepositoryTest.kt:38), [`ClubCapabilitiesTest.kt:1-40`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/test/java/com/bookclub/app/ui/ClubCapabilitiesTest.kt:1), [`ClubBookSearchRequestGateTest.kt:9-45`](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/test/java/com/bookclub/app/app/ClubBookSearchRequestGateTest.kt:9)). They do not cover reset-while-signed-in state reuse, duplicate auth submissions through IME, create-success/progress-failure recovery, retained mutation IDs for personal commands, dismiss/reopen during ClubBook add, stale capacity after deletion, swallowed cancellation after sign-out, or ten-page reading-history truncation.

The focused unit tests passed using the existing Android Studio bundled JDK and
cached Gradle/AGP artifacts:
`JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' GRADLE_USER_HOME='/Users/lgfrota/.gradle' gradle-9.4.1/bin/gradle --no-daemon --offline testDebugUnitTest --tests com.bookclub.app.core.product.ProductRepositoryTest --tests com.bookclub.app.app.ClubBookSearchRequestGateTest`
(`BUILD SUCCESSFUL`, 13s). The normal wrapper lock path is sandbox-protected,
so the already-extracted local Gradle distribution was invoked directly; no
tools were installed or downloaded. Static validation used line-numbered
source, the pinned contract, product matrix/context rules, and git status. The
separate iOS audit file was left untouched; this audit added only this Android
report.
