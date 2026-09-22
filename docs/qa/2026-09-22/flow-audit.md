# Bookclub flow audit — 2026-09-22

This is a read-only product-flow audit of the current iOS and Android clients,
their contracts, product fixtures, and existing tests. I read the root and
platform `AGENTS.md` files, the task-scoped `CONTEXT.md` sections, product
documentation and screen matrix, `fixtures/product/behavior-scenarios.json`,
the push fixtures, the versioned OpenAPI document, the route/state sources, and
the relevant auth, transport, club, reading, reaction, safety, account, and
settings implementations. This file remains the static/source audit; the
subsequent native observations and exact test-node extraction are linked below.
No app source was edited for this QA pack.

The report separates evidence types and disposition labels:

- **Static:** a source or contract inspection with a file and line reference.
- **Unit/fixture:** an existing test or deterministic in-process fixture.
- **Native runtime:** recorded simulator or instrumented execution.
- **Fixture invalidation:** a malformed or incomplete temporary response that
  cannot support a client finding.
- **Confirmed app failure:** a native reproduction with supporting source or
  contract evidence.
- **Environment/external blocker:** mailbox, OS, configuration, rights, or
  release infrastructure outside the client path.
- **Gap:** an unverified journey or missing product capability, not a defect
  claim.

The contract-side inventory is kept separately in
[`operation-accounting.md`](operation-accounting.md). It accounts for all 113
OpenAPI operation IDs and traces Android `OperationId` constants to concrete
repository/helper call sites; dynamic iOS paths are traced to their transport
methods. That inventory is source evidence only and does not upgrade a native
scenario to passed. The historical stateful-v2 probe passed 23 readback checks, and the focused
stateful-v3 probe recorded 20 focused checks: 18 successful JSON readbacks and
2 expected status negatives. Their embedded custom validator is
not the current schema-validation authority, so those mutation/readback counts
are not OpenAPI schema certification. The trustworthy current-contract evidence
is a separate AJV 2020 check against
`contracts/bookclub-api-v1.openapi.json`: 16 read-only GET fanout responses
validated on the promoted local fixture, and four deliberately malformed
samples were rejected. These are fixture checks, not native runtime evidence;
blocked/inactive transfer handling and poll-manager authorization remain
unproven. The final standby-v4 source hash was separately checked with AJV
2020 plus `ajv-formats`: 12 body-bearing operation responses and two strict
empty-204 responses passed; one deliberate unsupported route returned 404
without an OpenAPI operation and is reported separately. A
catalog/UserBook/pending-review probe passed 10/10 (nine body responses and
one empty 204). V4 adds stateful pending-review resolve/readback, current and archived
Past Read conflict responses, a distinct catalog-only Past Read/UserBook path,
ClubReading withdraw/readback, empty collection fanout, and explicit 404s for
unsupported mutations. Its temporary ReadingRecord reset still has same-ID
semantics, whereas the real API uses a replacement ID, so reset/undo is not
certified by this fixture. These checks remain transport-fixture evidence.

## Findings requiring action

### P1 — Android expired invitation mutations can leave the UI permanently busy (static)

`MutationIntentStore.idFor` rejects a pending idempotency record after its
three-day lifetime and `SessionViewModel.mutationIdOrNull` turns that into a
reconciliation request plus `null` (`app-android/app/src/main/java/com/bookclub/app/app/MutationIntentStore.kt:105-123`, `app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:395-414`). Most Android commands obtain the ID before setting a busy flag, but three invitation commands do the reverse:

- `acceptInvitation` sets `isAcceptingInvitation = true` at
  `SessionViewModel.kt:3693`, then returns at `mutationIdOrNull` on `:3695`.
- `issueInvitation` calls `setClubMutation(active = true)` at `:3783`, then
  returns at `:3785`.
- `revokeInvitation` calls `setClubMutation(active = true)` at `:3871`, then
  returns at `:3873`.

There is no request continuation to clear those flags when the ID is expired;
the reconciliation sheet is shown, but the invitation action remains blocked.
This remains a static finding; the Android tour did not runtime-reproduce the
expired-intent path.

**Scoped Luna fix prompt:** move `mutationIdOrNull` before the busy-state write
for these three methods, or explicitly clear the corresponding busy state on a
`null` result. Add focused `SessionViewModel` tests that seed an expired
invitation intent, invoke each command, and assert reconciliation is requested,
no network command is sent, and all invitation busy flags are false. Keep the
existing sensitive-token behavior unchanged.

### P1 — Android Reactions rejects a valid empty page (native runtime + static)

The corrected-fixture Android tour reached the Reactions flow with a valid
`200` response containing an empty `items` page and rendered the load-error
projection. This makes first-use reactions unusable when the API returns an
empty terminal page; the response itself was contract-valid and is not a
fixture mismatch.

`PageReactionService` validates IDs with
`identities.any(String::isBlank) || !seenIDs.addAll(identities)`
(`app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:442-477`).
Kotlin `Set.addAll(emptyList())` returns `false`, so a valid empty page is
misclassified as duplicate IDs. The same expression also permits a mixed page
containing one new ID and one duplicate because `addAll` returns true when the
set changes at least once. This is a product validation bug confirmed by native
error projection and source review.

**Scoped Luna fix prompt:** validate reaction IDs explicitly per item: reject
blank IDs, detect duplicates within a page and across pages, and allow an empty
terminal page while rejecting an empty page with `hasNext=true`. Preserve the
page-bound generation fence. Add focused tests for empty first page, valid empty
terminal page, within-page duplicate plus mixed-new IDs, cross-page duplicate,
and normal pagination in the actual-service `MockWebServer` tests at
`app-android/app/src/test/java/com/bookclub/app/core/product/PageReactionServiceTest.kt`;
exercise at least owner and Club feed entry points because the shared paginator
serves four feeds. Run the focused service tests and the Android unit suite; do
not broaden unknown-route fixtures or classify this as the earlier Club payload
mismatch.

### P1 — Android forbidden responses read the body on Main (native runtime + static)

The isolated fixture returned a contract-valid `403 EMAIL_NOT_VERIFIED`, and
the Android app crashed with `NetworkOnMainThreadException`. `ApiClient`
resumes the caller before `response.body.bytes` is consumed
(`app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:186-198`,
`:239`, `:343-344`), so a Main-thread caller performs blocking response-body
I/O. This is distinct from the temporary HTTP fixture's unread-request-body
contamination, which was repaired by forcing `Connection: close` and then
verified with `204 → 200`, `403 → 200`, and `429 Retry-After: 17 → 200` on a
reused connection. The old native 204/403/429 observations need retesting after
that repair. The safe native crash log is
[`android-auth-403-crash.log`](android-auth-403-crash.log).

**Scoped Luna fix prompt:** move body reads and blocking response cleanup off
Main while preserving cancellation and session checks before and after the body
read. Map body-read I/O failures into the existing transport result and keep
response closing guaranteed. Add an Android Main-thread regression using
delayed/chunked success, error, and binary bodies that proves no crash, correct
403/429 mapping, and no stale session publication after account change. JVM
tests alone cannot catch `NetworkOnMainThreadException`; do not disable
StrictMode.

### P1 — iOS password-reset request failures are silently hidden (runtime + static)

`AccountViewModel.requestPasswordReset` stores a request failure in
`validationMessage` and then sets `invalidField = nil`
(`app-ios/Bookclub/AccountViewModel.swift:108-129`). `PasswordResetView` only
renders `validationMessage` through the email field when `invalidField == .email`
and otherwise renders only `infoMessage` (`app-ios/Bookclub/AccountViews.swift:341-356`). A transport/API failure therefore re-enables “Send link” without an
error or success notice. Existing tests cover the success/non-enumerating path
(`app-ios/BookclubTests/BookclubTests.swift:2693-2720`) but not the failure
projection.

The Debug app reproduced this with the API origin overridden
to `http://localhost:4317` while no listener was present: after submitting
`tour@example.invalid`, the button was enabled again and neither an error nor
success message appeared in the UI snapshot. The inspected capture is retained
at [`ios-reset-failure.jpg`](ios-reset-failure.jpg); it contains no
credentials.

**Scoped Luna fix prompt:** make non-field password-reset request failures
visible in the existing generic notice surface (or map them to the email field
consistently), preserve non-enumerating copy on successful and failed server
responses, and add a `MockURLProtocol` failure test that asserts the rendered
projection has an actionable error while `isSubmitting` returns to `false`.

### P2 — Expired verification links lose the recovery destination (Staging runtime + static)

The installed Staging app opened a custom synthetic invalid verification URL in the
installed **Staging** app (not the Debug localhost fixture). The Portuguese
screen showed “Confira seu e-mail” and the generic outbound-email subtitle
“Enviamos um link de confirmação para:” with no destination. The terminal
notice correctly said the link expired or was already used and offered Retry
and Back, but Back returned to the signed-out landing screen, where the
Account tab is unavailable; the message directs the reader to Account, so the
stated recovery route cannot be reached. The safe capture is
[`ios-auth-link-expired.jpg`](ios-auth-link-expired.jpg).

`AuthLinkView.verificationView` always uses `copy.verificationSubtitle` for the
non-success header (`app-ios/Bookclub/ContentView.swift:867-876`), while the
terminal copy directs users to Account (`app-ios/Bookclub/AppSettings.swift:467-490`).
Android mirrors the same generic header in
`app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:702-705` and
its verification screen currently exposes notice plus Back without an
equivalent retryable-network action (`BookclubApp.kt:695-718`).
This is a grounded recovery/copy defect; it is separate from the closed-port
password-reset reproduction.

**Scoped Luna fix prompt:** distinguish pending, retryable network failure, and
terminal expired/already-used verification states. For terminal links, use a
context-correct header without an empty email destination and provide an
actionable signed-out recovery path (request a new verification email or return
to sign-in/create-account as appropriate) in English and Portuguese. Preserve
the token-only transport contract, non-enumerating behavior, and safe retry
generation. Add iOS and Android state tests for cold and warm deep links,
Retry, Back, signed-out recovery, and terminal versus network errors; update
the generated copy catalog and parity checks. Reproduce the reported case in
the installed Staging configuration before claiming the fix.

### P2 — iOS auth operations accept an incorrect 2xx status (static + contract-test gap)

`APIClient.perform` treats every `200...299` response as transport success
(`app-ios/Bookclub/APIClient.swift:464-501`). The OpenAPI contract is narrower:
sign-in, session restore, account/profile update, and sign-out require `200`;
request email verification and password reset require `202`; email
verification confirmation, password reset confirmation, and account deletion
require `204`. `AuthService` explicitly checks `202` for sign-up and resend,
but the remaining operation-specific status checks are not consistently present
at the call sites: sign-in (`AuthService.swift:159`), delete account (`:231`),
reset request (`:244`), request verification (`:266`), confirmation (`:271`),
reset (`:279`), profile/account update (`:298`), and session restore (`:368`).
A wrong 2xx can therefore publish success or perform a side effect such as
clearing the session after a response that is not the contract success. This
is a static contract gap scoped to these unguarded `AuthService` call sites;
it does not claim that every listed status has failed in a native runtime.
The already strict `ClubContractTransport` and Reactions paths are not evidence
that all API operations are affected. Existing coverage proves the accepted
202 behavior and sign-up/resend rejection of 204
(`app-ios/BookclubTests/BookclubTests.swift:6295-6320, 11573-11635`), but does
not exercise the remaining wrong-success-status cases.

**Scoped Luna fix prompt:** add explicit expected-status checks at the narrow
`AuthService` call sites before publishing success or invalidating local session
state. Preserve the existing 202 guards for sign-up/resend and strict transport
guards elsewhere. Add focused `MockURLProtocol` tests for the correct status,
each wrong 2xx status, empty-body handling, error mapping, and reset/sign-out
session convergence. Do not broaden the claim to every OpenAPI operation or
claim native failure where only static coverage is missing.

### P2 — Library load failures reuse the empty-state title (static + Android runtime)

When a library request fails with no entries, iOS renders
`copy.libraryEmptyTitle` (“Your library is empty”) together with the failure
message and retry action (`app-ios/Bookclub/LibraryView.swift:76-83`). Android
does the same in `ReadingScreens.kt:1043-1050`; the native capture
[`android-library-error.png`](android-library-error.png) shows the empty title
for a failed load. The empty state, query-empty state, and retryable load
failure are distinct product states, so the current title can make a transport
failure look like successful empty data. Preserve the retry action and query
empty behavior while giving the failed-load projection its own localized title.

**Scoped Luna fix prompt:** make this a copy-only fix, starting iOS-first: add
the failure-specific title to the iOS copy catalog, regenerate/check the
generated catalog, run the required parity checks, and do a native English and
Portuguese spot-check of empty, error, and retry states. Then mirror the same
catalog entry and projection on Android and repeat the parity and native
spot-check checks. Use it only for a failed initial/refresh load
with no entries. Keep the true empty-library and empty-filter states unchanged,
including their accessibility labels and retry behavior. Add focused tests for
failed load, true empty library, empty search/filter, populated retry, and both
locales. Do not change the API or loading semantics.

### P1 release prerequisite — public legal destinations are unconfigured on both platforms (runtime + static)

`LegalAccessConfiguration` intentionally fails closed for missing or invalid
HTTPS values (`app-ios/Bookclub/AppConfiguration.swift:44-88`), and
`LegalAccessLinks` correctly displays an unavailable state instead of inventing
a URL (`app-ios/Bookclub/AccountViews.swift:541-585`). However,
`app-ios/Config/Legal.xcconfig:4-5` leaves both `BOOKCLUB_PRIVACY_POLICY_URL`
and `BOOKCLUB_TERMS_URL` blank. All iOS Debug/Staging/Release configs include
this file, so the actual iOS app has unavailable Privacy and Terms links. The
iOS tour verified both links on Create Account. Android's
`app-android/app/build.gradle.kts:120-145` also defaults the same public values
to empty strings; its fail-closed `LegalAccessConfiguration` maps those values
to unavailable links (`app-android/app/src/main/java/com/bookclub/app/core/legal/LegalAccessConfiguration.kt:7-36`).

This is a configuration/release gate, not a safe code fix: the reviewed public
HTTPS destinations must be supplied before distribution. Existing legal tests
inject `bookclub.example` values and therefore do not verify a configured build
(`app-ios/BookclubTests/BookclubTests.swift:282-337`). Do not replace these
values with invented URLs.

### P1 CI verification gap — native parity workflow omits existing tests (static)

`.github/workflows/native-parity.yml:19-28` selects only
`BookclubTests/BookclubTests` and `BookclubTests/BookclubContractTests`. The
target also contains `LibraryClubRefreshTests`, `PageReactionTransportTests`,
`PushPayloadTests`, and `PushNotificationsTests` (class declarations are in
`app-ios/BookclubTests/`). The full local simulator run exercised all 461 tests
and these omitted suites passed, but pull requests do not run them through this
workflow.

The Android job runs lint, unit tests, assemble, and screenshot validation
(`.github/workflows/native-parity.yml:62-129`) but has no
`connectedDebugAndroidTest` step, so the existing fixture-backed
`ReadingMutationRefreshAndroidRuntimeTest` is not a CI gate.

**Scoped Luna fix prompt:** extend the existing workflow with the four omitted
iOS test classes and a connected Android instrumentation job using the
repository's supported emulator setup. Preserve the staging configuration and
existing screenshot/parity gates; report device setup blockers explicitly rather
than converting instrumentation to an ignored or `continue-on-error` step.

### P2 — Club-reading confirmation exposes internal terms and needs an initial-sheet layout review (runtime + static)

The iOS runtime tour reached the Club “Remove reading”
confirmation. A fresh synthetic capture, [`ios-reading-withdrawal-initial.jpg`](ios-reading-withdrawal-initial.jpg),
visually confirms the first title line clipped below the sheet handle,
“Remove Reading” partly below the bottom edge, and Cancel initially offscreen.
An upward content swipe made Cancel reachable, so this is a discoverability/
layout issue rather than an impossible action. The body also exposes
`ReadingRecord` in the English and Portuguese copy and repeats the same
personal-data-preservation statement across the body and fact rows
(`app-ios/Bookclub/AppSettings.swift:2477-2492`). The ClubBook delete
confirmation exposes `ClubBook` in both locales
(`AppSettings.swift:1714-1717`).

**Scoped Luna fix prompt:** rewrite these confirmation strings in user language
for both locales, remove internal model names, keep one concise explanation of
what changes and what remains, and adjust the medium-sheet content/insets so
the title, body, Cancel, and destructive action have a clear initial viewport.
Add an iOS presentation test at the medium detent and update the Android
catalog/mirror in the same change. Preserve the existing personal-reading
semantics and verify that Cancel remains reachable without relying on a
specific swipe distance.

### Android restricted-name Save gate differs from iOS (static; native verification pending)

Android's Club Settings Save button is disabled for every restricted Club after
an explicit name edit because `enabled` requires `club.isRestricted &&
!nameWasEdited` (`app-android/app/src/main/java/com/bookclub/app/ui/ClubSheets.kt:1283-1285`).
The submitted payload already treats an edited restricted name as valid at
`ClubSheets.kt:1271-1278`. Current iOS allows a nonblank explicit restricted
name edit (`app-ios/Bookclub/ClubsView.swift:8757-8765`). This is a source-level
parity finding; it is separate from the Android settings scroll report and
still needs native confirmation against the intended contract.

**Scoped Luna fix prompt:** reconcile the Android restricted-name Save gate with
the current iOS behavior and the OpenAPI update contract. Add focused tests for
unchanged restricted names, blank edited names, and nonblank edited names, then
run the native settings path. Do not infer a scroll defect from this gate or
change server authorization semantics.

### P2 — Android Club Settings loses the draft across Rules (native runtime + static)

The owner Settings sheet lost an unsaved name edit after opening “How club
rules work” and returning with Back. The field returned to the server value and
the fixture recorded no PATCH, so this is a local draft-lifetime defect rather
than a persistence failure. Evidence: [`android-club-settings-draft-lost-after-rules.png`](android-club-settings-draft-lost-after-rules.png)
and [`android-club-settings-draft-lost-after-rules.xml`](android-club-settings-draft-lost-after-rules.xml).
The source boundary is `app-android/app/src/main/java/com/bookclub/app/ui/SignedInApp.kt:153`;
the settings fields are local to `ClubSheets.kt:1146-1160` while the ViewModel
stores the sheet identity. The selected image is already staged in the
ViewModel's `settingsImageReferences` and must remain part of the same draft
lifetime. Current iOS retains the parent draft at
`app-ios/Bookclub/ClubsView.swift:8676`.

**Scoped Luna fix prompt:** Prompt 17 in [`luna-prompts.md`](luna-prompts.md)
owns this fix. Keep the `key(sheet)` boundary unless a scoped identity solution
replaces it; preserve every text/flag/image draft through Rules and nested
delete-cancel, and discard only on explicit Cancel, successful Save, session
change, or Club identity change. Add native checks proving no PATCH on Rules
return and correct reset on explicit Cancel/reopen.

### P1 — Android dirty Club Vault notes leave an invisible modal blocker (native runtime + static)

In Club detail → Quiet Atlas → Add note, typing a dirty note, hiding the IME,
and pressing Back again hid the editor but left a full-screen clickable
`Close sheet` node over the Vault. A further Back and scrim tap did not restore
interaction; relaunch was required. No Save request occurred and no note
persisted. Evidence: [`android-club-vault-note-dirty-keyboard.png`](android-club-vault-note-dirty-keyboard.png),
[`android-club-vault-note-dirty-hidden.png`](android-club-vault-note-dirty-hidden.png),
[`android-club-vault-note-dirty-back-blank.png`](android-club-vault-note-dirty-back-blank.png),
and [`android-club-vault-note-dirty-back-blank.xml`](android-club-vault-note-dirty-back-blank.xml).
The host dismissal path is `app-android/app/src/main/java/com/bookclub/app/ui/SignedInApp.kt:155-184`;
the late `blocksDismissal` check runs after the hide transition. iOS preserves
the intended dirty-sheet guard at `app-ios/Bookclub/ClubVaultView.swift:1416`.

**Scoped Luna fix prompt:** Prompt 18 in [`luna-prompts.md`](luna-prompts.md)
owns this confirmed P1. Prevent the hidden-but-intercepting transition while
preserving keyboard Back, explicit discard, clean dismiss, delayed Save, Save
failure, and sheet identity. Do not blanket-disable drag or Back; verify that
the underlying Club controls remain reachable and no dirty note is silently
persisted.

### P2 — iOS Reactions section header has a confirmed center hit dead zone (runtime + static)

The iOS runtime tour confirmed that a collapsed Reactions section header
(`Page 128`, two reactions) does not toggle when the user taps its blank center
area repeatedly. A tap on the visible title collapses/expands it, and native
accessibility activation expands it, so the content and state callback work but
the ordinary touch target is incomplete. The source uses a Button whose label
is an HStack with a full-width text-column frame but no explicit rectangular
content shape (`app-ios/Bookclub/ReactionsFeature.swift:2298-2328`). The section
is wired to `onToggleSection` and publishes a collapsed/expanded accessibility
value (`ReactionsFeature.swift:1462-1467`, `AppSettings.swift:3978-3980`).
Android's equivalent row uses `fillMaxWidth` and a semantic button modifier
(`app-android/app/src/main/java/com/bookclub/app/ui/ReactionsScreen.kt:1350-1364`),
so it should be covered by parity verification rather than presumed broken.
The safe synthetic capture is [`ios-reactions-header.jpg`](ios-reactions-header.jpg).

**Scoped Luna fix prompt:** make the iOS Reactions section header's full 84pt
header rectangle a hit target, including blank center space and chevron, while
preserving its label, count, expanded state, and accessibility action. Add a
native regression check for left, center, and right touch coordinates in both
expanded and collapsed states, plus a real VoiceOver focus/activation check.
The audit observed AX activation in the hierarchy but did not establish
VoiceOver focus or spoken value behavior. Run the equivalent
Android interaction test to confirm its full-width semantic row remains
operable. Do not alter section data or expansion state semantics.

## Native test results

The full iOS Staging simulator run discovered 461 tests. 455 test cases passed;
6 `ParityGoldenTests` cases failed with 43 golden assertions. No non-golden
behavior suite failed. The failures were repeated view/golden mismatches, not
transport or product-state assertions:

| Failing test | Representative changed goldens |
| --- | --- |
| `testIOSClubVaultPendingGoldenMatchesCurrentView` | `club-vault-pending-en-light` (45.574% changed pixels) |
| `testIOSClubVaultReactionsGoldenMatchesCurrentView` | `club-vault-reactions-en-light` (49.310%) |
| `testIOSHomeClubStateGoldensMatchCurrentViews` | home and club vault states, including `home-multi-card-en-light` (32.376%) |
| `testIOSProductGoldensMatchCurrentViews` | product, account, club, library, and reaction composer fixtures |
| `testIOSReactionsComposerGoldensMatchCurrentView` | eight reaction-composer candidates, up to 48.465% changed pixels |
| `testIOSReactionsGoldensMatchCurrentViews` | the same eight reaction-composer candidates |

The Debug-only golden rerun reproduced the same 28-test/43-assertion result, so
the mismatch is not explained by Staging configuration. No golden was
regenerated during this audit. Evidence bundles:

- Staging: `/Users/lgfrota/Library/Developer/XcodeBuildMCP/workspaces/bookclub-app-09cd727663cc/result-bundles/test_sim_2026-09-22T05-07-09-915Z_pid93268_eb3f370e.xcresult`
- Debug rerun: `/Users/lgfrota/Library/Developer/XcodeBuildMCP/workspaces/bookclub-app-09cd727663cc/result-bundles/test_sim_2026-09-22T05-11-15-568Z_pid93268_5a6e0243.xcresult`

These are visual-baseline failures. They should be triaged against the intended
current iOS views before any baseline update; they are not evidence of a
behavioral failure in auth, club, reading, or transport.

The complete result-node mapping for all 122 behavior IDs is in
[`behavior-test-evidence.md`](behavior-test-evidence.md). It records 80 iOS
scenario rows and 13 Android rows with at least one exact executed method,
separates five stale iOS method references and related-class references, and
lists all six failed golden test cases. It does not convert unit evidence into
native UI coverage.

### Golden attachment review (Debug rerun)

I exported the expected/actual attachments from the Debug result bundle above
with `xcrun xcresulttool export attachments`. Three representative pairs were
reviewed visually against the committed baselines under
`docs/product/visual-baselines/ios/`:

| Pair | What the current actual shows | Assessment |
| --- | --- | --- |
| `club-vault-pending-en-light` | The current vault starts with the book header and the “Link your reading to track progress” action, then the club verdict and notes. | The expected image starts at an older “Start shared reading” action and has a different vertical content window. No current-view clipping or overlap is visible; this is a stale layout/state reference until the intended pending flow is confirmed. |
| `reactions-composer-candidate-compose-media` | The current step has the fixed “Capture the moment” header, `3 / 4`, full text/media/alt-text form, and the bottom Continue action. | The expected image begins with an older emotion-chip strip and cuts off earlier in the form. The actual form is internally aligned and fully readable in the exported viewport; this is a baseline drift, not a confirmed layout regression. |
| `home-closed-owner-en-light` | The current Home has the resume-reading hero, 74-page progress, and the current reading card. | The expected image has the time-of-day greeting, no page count, and an empty reading card. This is fixture/approved-reference content drift, not clipping. The current source deliberately creates a personal reading in `makeHomeStore` (`app-ios/BookclubTests/ParityGoldenTests.swift:2480-2496`). |

The exported actual images were three UUID-named attachments in the Debug
bundle's local attachment export. Those machine-local files are not included
in this pack; the expected images remain in that local export and match the
committed baseline dimensions. No image was regenerated or copied into the
repository.

The source currently gives the editable rating control one combined VoiceOver
element with the localized section label, numeric value, and half-step
adjustable action (`app-ios/Bookclub/BookclubTheme.swift:3644-3658`); its five
child buttons are hidden from accessibility when that label is supplied
(`BookclubTheme.swift:3664-3682`). `UserBookView` and `ClubVaultView` both pass
that label (`UserBookView.swift:716-722`, `ClubVaultView.swift:426-435`). A
runtime snapshot reported repeated “Favorite” children, which conflicts with
this source. The recorded `rs/1` hierarchy did not establish actual VoiceOver
focus or adjustable-value behavior. Treat this as a runtime accessibility
verification gap until a fresh build exercises focus and adjustment; it is not
a grounded source bug yet.

### Fresh Android runtime result

The Android tour reran the corrected fixture on Pixel 8/API 37. The owner route
loaded three contract-valid Clubs, reached Club detail/settings, Search
query/results, Account settings, and the Badges catalogue. The latest auth
checkpoint also reached authenticated cold restore, expired verification/reset
links, and a protected 401 session-loss projection. Search Add success,
invitations, member routes, live shared reading, successful reaction
mutations, and safety remain gaps because the bounded fixture did not provide
those projections. A valid empty Reactions page did reach the native load-error
projection and is recorded as the Android P1 validator bug below. The same
native pass confirmed the Settings nested-draft loss and dirty Vault-note
modal blocker described above.

Club Settings bottom scrolling was reached and repeated up/down gestures kept
the sheet open. A large drag from outside the form dismissed the sheet while
the same drag from the form scrolled it; the IME kept the focused field
visible, although the Reading mode label was partly behind the keyboard edge.
No general lock was reproduced, so the correct next step is the diagnose-first
prompt in [`luna-prompts.md`](luna-prompts.md), not a speculative rewrite.

`connectedDebugAndroidTest` ran 12 tests: 10 passed and 2 failed after 20-second
waits because the test-owned `ReadingFixture` omitted
`GET /v1/clubs/{clubId}/past-read-reviews`. Its 404 triggered the ViewModel's
intended NOT_FOUND removal/tombstone path and masked the later Club detail and
shared-vault refresh assertions. This is a fixture route gap, not a production
API defect. `validateDebugScreenshotTest` ran 8 previews and 5 failed image
comparisons; those references need separate fixture/baseline triage.
The independent Android unit-test rerun parsed 212 tests with 0 failures,
errors, or skips.

The temporary HTTP harness used for these tours is isolated under
`/private/tmp/bookclub-qa-20260922/ios` on `127.0.0.1:4317` and
`/private/tmp/bookclub-qa-20260922/android` on `127.0.0.1:4320`. Its repaired
responses force connection close, and a single-connection probe verified
`204 → 200`, `403 → 200`, and `429 Retry-After: 17 → 200`. The historical stateful-v2 probe passed 23 readback checks, and the focused
stateful-v3 probe recorded 20 focused checks: 18 successful JSON readbacks and
2 expected status negatives. Their embedded custom validator is
not the current schema-validation authority, so those mutation/readback counts
are not OpenAPI schema certification. The trustworthy current-contract evidence
is a separate AJV 2020 check against
`contracts/bookclub-api-v1.openapi.json`: 16 read-only GET fanout responses
validated on the promoted local fixture, and four deliberately malformed
samples were rejected. These are fixture checks, not native runtime evidence;
blocked/inactive transfer handling and poll-manager authorization remain
unproven. The pre-repair
native observations must be retested; they do not establish client failures.

### Latest native iOS additions

The corrected-fixture tour also reached the membership and book
picker boundaries that are easy to overstate in a route checklist:

- A synthetic Create Account 202 reached Check Your Email with a read-only
  destination; resend succeeded with visible “Request sent. Check your inbox
  and spam.” copy and a 48-second disabled Try again cooldown, then Back
  returned to Log in. No delivered email was claimed. The installed **Staging**
  app also
  opened a synthetic expired verification link and exposed the P2 recovery
  problem described above; this was not the Debug localhost fixture.

- An account already at three Clubs opened the “Coming soon” two-Club cap and
  tester-promise sheet; Got it closed it. This confirms the current UI policy
  copy, not a paid entitlement implementation or final limit policy.
- Owner Add Book opened To Read search. `QuietAtlas` returned three results;
  an existing item showed Already in Club, Read exposed Add Past Read, and a
  new item opened Past Read setup. Everyone was the default audience; choosing
  Not Everyone disabled Add until QA Reader was selected. Cancel unwound
  setup → picker → Club without importing in the earlier cancellation pass.
  The latest current-contract pass selected Last Lighthouse, increased Club
  Books from two to three, and showed the Book added toast. Failure/retry and
  durable backend persistence remain open.
- The corrected role tour confirmed owner-only settings/invite/add/close/delete
  surfaces and member-only reading details/report/leave surfaces. The current
  contract role batch also committed Promote, Block → Unblock, Demote, and
  Remove with refreshed roster readback. These are fixture-backed UI and
  readback observations; backend authorization, durability, and error paths
  remain open.
- Personal Pause showed Paused and the owner Club card reflected that state
  after navigation; this was a synthetic UI mutation and did not prove
  backend persistence. Account privacy changed from All Clubs to Per Club and
  exposed an individual control; persistence was not claimed.
- Club Vault actions also exposed Finish Club Book, Give 7 more days, Archive,
  and Delete. Finish opened a native Move Book to Past Reads popover with
  consequences and dismissed safely outside; no finish/archive/delete/grace
  commit was claimed.
- The single-owner shared-reading pass reached manager Choose Manually,
  14/30/60/custom timing, Schedule's native date/time picker, and safe Close.
  Start Poll installed the ballot and Voting Is Open. The latest fixture pass
  replaced a vote and read back counts (Quiet Atlas 0→1, then replacement
  Quiet Atlas 1→0 and Field Guide 0→1, with the total remaining one) with Vote
  Saved. After poll cancellation, Manual → Field Guide
  → 14 days → Schedule created an upcoming round; Start now reached Reading
  now, and Finalize returned No Round scheduled with both books in history.
  Conflict, offline, and durable backend effects remain open.
- Review Past Readings opened one pending imported book with I’ve Read and
  Haven’t Read actions; Cancel was safe with no resolution. Transfer Ownership
  previewed QA Candidate and eligibility/policy counts, then the current
  contract fixture committed transfer to the active member: the former owner
  became Admin, the candidate became Owner, and post-transfer Leave removed the
  Club from the current bearer’s list. Transfer and Leave failure/retry,
  authorization, and durable backend effects remain open.
- Roster QA Candidate actions exposed Promote, Block, Remove, Report, and
  Cancel. The current-contract role batch committed Promote, Block → Unblock,
  Demote, and Remove with refreshed roster readback; cancellation remained
  safe. Under-limit Create Club showed defaults and empty-name focus; the
  shared `enterName` copy says “Enter your name.” in this Club context
  (`app-ios/Bookclub/AppSettings.swift:3543`), which is a grounded copy-context
  issue. Enter Club with `invalid` showed the invalid-invite/ask-for-new-invite
  error and disabled submit. A separate signed-out Debug handoff accepted a
  valid synthetic invitation after login and reloaded club data.
- Library verification went beyond the empty state: with one populated book,
  Genre and Date remained peer filters, Date → Custom Range opened a native
  date sheet, Cancel/Apply and first-level Clear Filters worked, Reading was
  retained, Grid/List switched, and Latest/Date/Title A–Z/Z–A sort choices
  were visible. Controlled 503 failure and Try again restored the populated
  library; multiple-book ordering remains unverified.

The Android tour used a Pixel 8 against an isolated loopback fixture;
its route ledger is the authority for Android runtime evidence. The first Club
payload used nulls for contract-required fields and is retained as fixture
evidence only. The corrected fixture reached authenticated Club settings and
captured bottom, keyboard, and repeated gesture states. No general lock was
reproduced; the user's exact gesture/keyboard case remains a diagnose-first
follow-up. Static `verticalScroll` is not a fix confirmation.

## Route and state inventory

### iOS signed-out/authenticated navigation

`AccountRoute` contains `signIn`, `createAccount`, `forgotPassword`,
`verifyEmail`, and `emailNotVerified`
(`app-ios/Bookclub/AccountViewModel.swift:13-19`). `AppTab` contains Home,
Library, Clubs, Search, and Account; `AppRoute` contains:

```text
book(id), searchBook(id), createClub, club(id), clubBook(club, book),
reactions(route), clubInvitations(id), sharedReading(id), badges
```

(`app-ios/Bookclub/AppShellView.swift:4-25`). Auth-link destinations are
verify-email, password-reset, and club invitation, parsed from approved custom
or HTTPS origins (`app-ios/Bookclub/ContentView.swift:38-120`). The shell has
launch/restoring, authenticated, signed-out, and recoverable restore-failure
states (`app-ios/Bookclub/AuthService.swift:93-125`; `ContentView.swift:643-675`).

### Android signed-out/authenticated navigation

`app-android/app/src/main/java/com/bookclub/app/app/AppRoute.kt:4-40` includes:

```text
Launch, AccountLanding, SignIn, CreateAccount, PasswordResetRequest,
EmailVerificationInstructions, EmailNotVerified, VerifyEmail(token),
ResetPassword(token), Home, Library, Clubs, Search, Account,
Badges(selectedId, expanded), PersonalBook(id), Reactions(route),
SearchBookDetail(id), CreateClub, Club(id), SharedReading(id),
ClubBook(clubId, clubBookId), ClubInvitations(id),
ClubOwnershipTransfer(id), EnterClub(invitationToken)
```

Android product sheets add the transient surfaces for note editing, profile
name/password/delete-account, club limits/rules/books/settings/delete/leave,
member actions and confirmation, lifecycle, invite/revoke/ownership transfer,
shared-reading setup/withdrawal, past-read review, book picker/management,
safety report, reading deletion, and book removal (`ProductSheet` in
`app-android/app/src/main/java/com/bookclub/app/app/ProductUiState.kt`). These
are stateful sheets rather than independent app routes; iOS presents the same
surfaces through its club/library coordinators and SwiftUI sheets.

Android session state is `Restoring`, `SignedOut`, or `Authenticated(user)`;
the signed-out auth route and authenticated tab/detail route live in the same
`BookclubUiState` (`app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:117-135`).

### Feature/state coverage status

The product fixture contains 122 scenarios. All 122 declare iOS evidence; 61
declare no Android evidence. The absence means the scenario is not mapped to an
Android evidence artifact, not that Android source is missing. Exact execution
mapping is a separate result-node comparison in
[`behavior-test-evidence.md`](behavior-test-evidence.md): 80 iOS rows and 13
Android rows have at least one exact executed method. Counts by area:

| Area | Scenarios | iOS evidence | Android evidence |
| --- | ---: | ---: | ---: |
| authentication | 9 | 9 | 3 |
| account/settings | 6 | 6 | 2 |
| library/search/personal reading | 23 | 23 | 13 |
| club list/detail/membership/invitations/lifecycle | 23 | 23 | 7 |
| club book/create/media | 7 | 7 | 3 |
| club reading/shared reading/vault | 16 | 16 | 8 |
| reactions/safety | 8 | 8 | 8 |
| home/navigation/loading/forms/accessibility/visual | 12 | 12 | 4 |
| badges/push/engagement | 11 | 11 | 11 |
| deep-link/ownership/transport/security | 7 | 7 | 2 |
| **Total** | **122** | **122** | **61** |

The latest Android checkpoint covers authenticated restore, expired
verification/reset links, and a protected 401 session-loss projection. The
largest unverified Android areas are invitation handoffs/management, role and
lifecycle safeguards, shared reading, offline/retry, and accessibility. Unit
tests exist in several of these areas, but there is no full Android app tour
proving every route and state projection.

## Failure-path audit by product area

| Area | Current implementation/evidence | Verification status and remaining gap |
| --- | --- | --- |
| Auth/session expiry | iOS `APIClient` fences late bearer responses and invalidates only the current token; Android `ApiClient` has the same current-session fence and `SessionViewModel.invalidateSession`. iOS and Android unit tests cover 401, late responses, restore, sign-out, and memory-only token behavior. | The Android checkpoint covered authenticated cold restore and a protected 401 signed-out projection; iOS covered the synthetic expiry gate and relogin. Launch-restore failure, late response, and invitation preservation remain unexecuted across the two clients. |
| Offline/retry/idempotency | Both clients carry mutation IDs and retain ambiguous transport attempts for explicit retry. Android `MutationIntentStore` tests sensitive invitation-token memory-only storage. Android's `ReadingMutationRefreshAndroidRuntimeTest` uses a stateful in-process HTTP fixture to prove accepted progress refresh and completion failure behavior. | No app-level airplane-mode or relaunch tour. The Android expired invitation busy bug above needs a focused regression test. |
| Deep links | iOS and Android parsers accept only approved custom/HTTPS paths, one `token` query item, and valid invitation-token grammar; tokens are held in memory and not logged. iOS handles `onOpenURL`; Android handles initial and new intents. | iOS reached valid verification/reset confirmations and an expired verification recovery defect; Android reached cold expired verification/reset links. Repeated-link, network-retry, mailbox delivery, and signed-out invitation acceptance remain unexecuted as a complete cross-platform matrix. |
| Member/admin roles | iOS `ClubDetailSurfaceCapabilities` and Android `clubCapabilities` reconcile the viewer with the roster and fail closed on mismatched role/state; mutations are gated by server `availableActions`. Ownership transfer and leave flows have dedicated models/services. | iOS completed the current-contract roster/transfer/leave readback batch. Android now reached owner Promote and read back QA Member as Admin; other role-specific visual/mutation paths and live server authorization remain unproven. |
| Shared reading | Both clients implement round/poll creation, selection/vote, cancellation, scheduling, activation, withdrawal, and projection refresh. iOS has broad unit/golden coverage; Android has selection/model/repository tests and the reading refresh fixture. | No end-to-end tour proves member versus manager affordances, poll conflict/retry, refresh after accepted command, or offline state on Android. |
| Reactions/content safety | Both clients have page reaction create/delete/audience flows and safety-report targets for notes, reactions, members, and club details. iOS transport tests and Android service/model tests cover request shape, privacy, and failure mapping. Android native runtime now confirms the valid empty terminal-page load error (P1). | No cross-platform native tour covers the complete compose, cancel, delete, audience-change, and safety-report retry matrix against stateful responses; the Android empty-page validator needs focused service tests. |
| Account/settings | Sign-in, sign-up 202, password reset, verification, delete-account password requirement, name/password/image, language/theme/icon/settings are represented in current sources. | iOS exercised synthetic account name/delete status branches and local preferences; Android reached account/settings rows. Durable persistence, successful password/media flows, and cross-session convergence remain incomplete; iOS reset-request failure is a confirmed projection bug. |
| Membership/billing | OpenAPI exposes club membership administration only. The adjacent API policy at commit `465e362` defines two owned open Clubs, two total memberships, five seats, and four available books (`src/modules/v1/clubs/clubs.policy.ts:14-22`). | Paid membership is a product/backend prerequisite, not an existing client feature. The app context's five/ten figures are documentation drift; future paid capacity points to the Club owner, while plan and entitlement details remain undecided. A server-authoritative capability contract is required before implementation. |

Any future paid access to Google Books also needs a prepayment commercial-rights
and attribution review. Google's [Fees terms](https://developers.google.com/books/terms)
require a separate agreement or written permission before charging for access,
and its [branding guidance](https://developers.google.com/books/branding)
requires attribution and prominent links. No verified attribution was found in
the native SearchView/SearchScreens source or assets. This is a release review
prerequisite, not a finding that permission is absent or that a legal violation
has occurred; no provider, permission, or billing change is proposed here.

The release environment is also not a production boundary: `app-ios/AGENTS.md`
records that the checked-in scheme/configurations use staging, Release still
uses the staging API, and the intentional Staging archive/profile must remain
until production origin, signing, and release Firebase configuration are
explicitly decided. No production distribution or signing change was made.

## Deterministic fixture and tour entrypoints

There is no general launch-controlled product fixture in either app binary.

- iOS production launch is `BookclubApp` -> `ContentView` -> staging API by
  default (`app-ios/Bookclub/BookclubApp.swift:3-35`). The only app-shell
  debug entrypoint is `BOOKCLUB_SAMPLE_DATA=1`, a static sample `LibraryStore`
  override used inside the authenticated shell (`app-ios/Bookclub/LibraryModels.swift:2738-2747`,
  `app-ios/Bookclub/AppShellView.swift:174-185`). `BOOKCLUB_BADGE_AWARD=1`
  presents a synthetic badge modal/collection (`BookclubApp.swift:22-35`), not
  a complete product fixture. Neither bypasses authentication or provides a
  stateful API.
- Android `BookclubApplication` constructs a normal `ApiClient` from
  `BuildConfig.API_BASE_URL` before `MainActivity` (`app-android/app/src/main/java/com/bookclub/app/BookclubApplication.kt:35-43`).
  No general debug launch argument or fixture server was found. The useful
  deterministic seam is test-only: `ReadingMutationRefreshAndroidRuntimeTest`
  supplies an in-process HTTP interceptor/fixture and a directly constructed
  `SessionViewModel` (`app-android/app/src/androidTest/java/com/bookclub/app/app/ReadingMutationRefreshAndroidRuntimeTest.kt:50-66`).
  Compose screenshot previews are deterministic rendering inputs, not app
  launch tours.
- The pre-existing `docs/plans/maestro-luna-implementation-prompt.md` already
  scopes a future shared debug fixture, selectors, flows, runners, and CI work.
  This audit does not duplicate or claim that plan is implemented.

For a comprehensive deterministic tour today, use the Android test fixture
directly or inject iOS `MockURLProtocol` in tests. A real native tour requires
the fixture seam described in the existing plan; neither current app has a
production-screen launch argument that can exercise all auth, error, and
stateful write paths.

## Existing checks and exact gaps

The repository parity check passed:

```text
scripts/parity/check-product-parity.sh
Product parity fixtures, iOS evidence, Android mirrors, and OpenAPI registry agree.
```

The simulator and connected-test commands and artifacts are recorded above.
This audit added no separate product builds or live staging account flows; no
live credentials were available or authorized.

## Grounded work prompts and release prerequisites

The scoped prompts in [`luna-prompts.md`](luna-prompts.md) cover the five P1
client bugs (Android invitation busy state, Android Reactions empty-page
validation, Android Main-thread response-body I/O, and iOS password-reset
projection, and the Android dirty Vault-note modal blocker), the auth-link recovery P2,
the new iOS auth-status and Library load-error-title P2 findings, Club
test-owned Android past-review route, Android Settings draft lifetime, visual-
baseline triage, and native CI selection. They also include the required
copy-context, parity, focused-test, environment, and paid-membership
prerequisites. Prompt 8 is fixture repair, Prompt 17 is the Settings draft
finding, and Prompt 18 is the confirmed modal blocker; 18 prompts are listed,
but their presence does not imply execution or release readiness.

The legal URLs require an operator-provided, reviewed configuration value and
should be handled as a release prerequisite. Paid membership requires a product
decision and backend contract before a client implementation prompt is safe.
The current UI cap and API membership policy should be reconciled through an
explicit server capability source; this audit does not change either value.
