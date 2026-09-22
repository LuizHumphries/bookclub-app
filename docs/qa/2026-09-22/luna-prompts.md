# Scoped Luna prompts — 2026-09-22

These prompts are limited to findings backed by source or native evidence in
[`flow-audit.md`](flow-audit.md). They intentionally exclude the large
pre-existing Maestro plan and unverified feature ideas. Each prompt should be
run with the current working tree and should preserve unrelated user changes.

> This is a 2026-09-22 audit snapshot. Before applying a prompt, inspect the
> current `HEAD`, `git status`, and active fixes in the affected source. A
> prompt may already be landed or in progress; avoid duplicating work. Prompt
> 9's source implementation landed in `b4c9c4a`, and Prompt 15's landed in
> `bc61504d`; native verification retakes remain pending.

Shared worker preamble: run these with **Luna (`gpt-5.6-luna`) at `xhigh`**.
Before any behavior change, read the root and affected platform `AGENTS.md`,
the relevant `CONTEXT.md` sections, `docs/product/README.md`, and the matching
screen-matrix row. Treat current iOS behavior as the product authority and
`contracts/bookclub-api-v1.openapi.json` as the transport authority; historical
`contracts/snapshots/` files are reference material only. Keep tokens and
private credentials out of source, fixtures, logs, and screenshots. Each prompt owns
only the named implementation area and its focused tests, must preserve
unrelated working-tree changes, and must report changed files, focused checks,
and any environment blocker. Run the repository parity check after
cross-platform copy or workflow changes.

Suggested execution grouping, without coupling unrelated fixes: native-confirmed
client P1s **2, 10, 12, 18**, static-only invitation busy finding **1**;
test-owned fixture repair **8**; state/copy
convergence **9, 15, 16, 17**; focused product surfaces **4, 6, 7, 13**; and
evidence/release work **3, 5, 11, 14, 19**. Prompt 14 is a rights/review gate for
future billing, while reminders, insights/export, and Club recap remain
separate later-feature proposals. Keep the existing Maestro plan separate.

## 1. Android expired invitation busy state

> In `app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt`,
> fix the ordering in `acceptInvitation`, `issueInvitation`, and
> `revokeInvitation`. Each command currently writes its busy flag before
> `mutationIdOrNull`; an expired `MutationIntentStore` record then returns null
> and leaves the invitation action permanently busy (`SessionViewModel.kt`
> around 3693–3695, 3783–3785, and 3871–3873). Obtain or validate the
> mutation ID before setting busy, or clear the exact busy state on the null
> path. Add focused tests that seed an expired invitation intent and assert
> reconciliation is requested, no network request is sent, and every relevant
> busy flag is false. Keep invitation-token memory-only handling and existing
> idempotency behavior unchanged. Run the focused Android unit tests.

## 2. iOS password-reset request failure projection

> In `app-ios/Bookclub/AccountViewModel.swift` and
> `app-ios/Bookclub/AccountViews.swift`, make a non-field password-reset
> request failure visible after the request finishes. The view model currently
> stores the error in `validationMessage` and clears `invalidField`, while the
> view only renders that message through the email field when the field is
> marked invalid (`AccountViewModel.swift:108–129`, `AccountViews.swift:341–356`).
> Use the existing generic notice surface or consistently map the error to the
> email field, preserve non-enumerating copy for both success and failure, and
> leave the button usable for retry. Add a `MockURLProtocol` failure test that
> proves the rendered projection contains an actionable localized error and
> `isSubmitting` returns to false. Run the focused iOS account tests.

## 3. Native CI coverage

> Update `.github/workflows/native-parity.yml` so the existing iOS workflow
> runs `LibraryClubRefreshTests`, `PageReactionTransportTests`,
> `PushPayloadTests`, and `PushNotificationsTests` alongside the current
> `BookclubTests` and `BookclubContractTests` selections. Add a supported
> connected Android instrumentation job that runs the existing
> `ReadingMutationRefreshAndroidRuntimeTest`. Preserve staging configuration,
> screenshot/parity gates, and failure propagation; do not use
> `continue-on-error` or silently skip device setup. Keep the workflow change
> narrow and report any environment blocker explicitly. Validate the workflow
> selection locally if the repository provides a non-network check.

## 4. Club confirmation copy and medium-sheet presentation

> In the iOS club-reading confirmation copy, replace internal model names such
> as `ReadingRecord` and `ClubBook` with user-facing language in English and
> Portuguese. Keep one concise explanation of what changes and what remains;
> preserve the existing rule that the personal book, pages, notes, rating, and
> personal status remain unchanged. The current copy repeats the preservation
> point in the body and facts (`app-ios/Bookclub/AppSettings.swift:2477–2492`
> and `1714–1717`); the member Leave confirmation also exposes the internal
> phrase `ClubReading participation`. Also adjust the medium confirmation
> sheet's content/insets
> so title, body, Cancel, and the destructive action have a clear initial
> viewport. The parent runtime tour saw the title partially above the initial
> viewport and Cancel below it until an upward swipe; Cancel became reachable
> after scrolling. The fresh synthetic capture
> [`ios-reading-withdrawal-initial.jpg`](ios-reading-withdrawal-initial.jpg)
> shows the clipped initial title/action and offscreen Cancel. Add an iOS presentation test for the medium detent and
> update the Android generated/catalog copy mirror in the same change. During
> the same tour, an empty under-limit Create Club form focused the name field
> with the profile-oriented `BookclubCopy.enterName` string (“Enter your name.”,
> `app-ios/Bookclub/AppSettings.swift:3543`). Add a Club-specific validation
> string for that context and a focused copy test, then export/check the parity
> catalog. Do not change mutation semantics or claim that cancellation is
> impossible.

## 5. Golden baseline drift triage

> Diagnose the six failing `ParityGoldenTests` cases using the Debug xcresult
> attachments and the committed PNGs. Representative actual/expected pairs
> are `club-vault-pending-en-light`,
> `reactions-composer-candidate-compose-media`, and
> `home-closed-owner-en-light`; the current actuals show coherent current
> layouts while the references show older content, a different scroll window,
> or an older composer step. Compare the fixtures and current iOS product
> behavior, identify which references are intentionally stale, and fix a
> source/fixture mismatch if one is found. Do not regenerate all baselines or
> accept the current images blindly. If the product behavior is intentional,
> update only the reviewed references with a recorded reason and rerun the
> complete golden selection. If a current actual has a real clipping or
> alignment defect, fix that defect first and then rerun the affected tests.

> After the iOS triage, separately inspect the five failed Android screenshot
> previews (`LibraryAllPortugueseLargeTextPreview`,
> `HomeMultiCardEnglishLightPreview`,
> `HomeMultiCardPortugueseLargeTextDarkPreview`,
> `ClubsPopulatedEnglishDarkPreview`, and `LibraryAllEnglishLightPreview`).
> Compare current Compose output, fixture data, and approved references one
> case at a time; do not regenerate either platform's complete baseline set or
> classify a coherent fixture/reference mismatch as a layout bug.

## 6. iOS Reactions section header hit target

> Fix the confirmed iOS Reactions interaction gap in
> `app-ios/Bookclub/ReactionsFeature.swift:2298–2328`: a collapsed section
> header toggles when its visible title is tapped or its accessibility/AX
> element is activated, but a repeated tap in the blank center of the same
> 84-point header
> does nothing. Make the full header rectangle, including blank center and
> chevron, one hit target while preserving the section label, count, expanded
> state, and accessibility value/action. Add a native regression check for
> left, center, and right touch coordinates in both expanded and collapsed
> states and a real VoiceOver focus/activation check. The audit observed AX
> activation in the hierarchy, but did not establish VoiceOver focus or spoken
> value behavior. Run the equivalent Android interaction test
> for its full-width semantic row (`ReactionsScreen.kt:1350–1364`) so parity is
> verified rather than assumed. Do not alter reaction data or expansion-state
> semantics.

## 7. Diagnose Android Club settings scroll before proposing a fix

> Diagnose the reported Android Club Settings bottom-scroll behavior before
> changing product code. The corrected-fixture tour reached the sheet and
> captured initial, bottom, keyboard, shared-reading, and repeated gesture
> states, but the final disposition is still pending; static
> `app-android/app/src/main/java/com/bookclub/app/ui/ClubSheets.kt:1136–1298`
> and `:2331–2352` is not proof that the behavior is fixed. Reproduce or
> explain the current result with device/API, text scale, keyboard visibility,
> sheet mode/detent, selected section, focused field, and exact gesture
> sequence. Isolate nested scroll versus draggable-modal behavior and record
> whether Back, Save, Cancel, and repeated up/down gestures remain operable.
> If the emulator no longer reproduces a lock, document that as an unresolved
> verification gap and add a deterministic regression check before proposing a
> rewrite. If it reproduces, make the smallest fix in the owning scroll or
> sheet layer and add a focused test. Do not claim a verified fix from static
> inspection or a single screenshot.

## 8. Android ReadingFixture missing past-review route

> In the test-owned Android fixture used by
> `ReadingMutationRefreshAndroidRuntimeTest`, add the contract-valid paginated
> `GET /v1/clubs/{clubId}/past-read-reviews` response shaped exactly like the
> current contract: `{page, limit, hasNextPage, reviews: []}` when no review
> rows exist. `pendingReview` is derived UI state, not a wire property. Do not add a
> broad unknown-route 200 fallback. Add a focused fixture/route assertion so a
> missing endpoint fails explicitly, rerun the two failing refresh cases, then
> rerun the full 12-test connected suite. This is a test-harness fix only: the
> current 404 causes the ViewModel's intended NOT_FOUND handling to tombstone
> `club-1`, masking the later Club detail/shared-vault refresh assertions; it
> is not evidence of an Android production API defect. Keep the existing
> 503-refresh behavior assertion intact.

## 9. Auth-link terminal recovery and context copy

**Status at snapshot review:** source implementation landed in `b4c9c4a`;
native verification remains pending. Recheck the current auth-link views and
tests before making any further change.

> Diagnose and fix the expired/used verification-link recovery state in both
> clients. The installed **Staging** iOS app (not the Debug localhost fixture)
> showed the outbound “link sent to:” header with no destination, then a
> terminal expired/used notice whose Account instruction returned the reader to
> signed-out landing where Account is unavailable. iOS renders the generic
> header for every non-success state in
> `app-ios/Bookclub/ContentView.swift:867–876`, with terminal copy at
> `app-ios/Bookclub/AppSettings.swift:467–490`. Android mirrors the header and
> currently only renders notice plus Back in
> `app-android/app/src/main/java/com/bookclub/app/ui/BookclubApp.kt:695–718`.
> Use a context-correct terminal header with no guessed email from the token,
> an actionable signed-out recovery path that does not require Account, and a
> separate retryable network-error state. Preserve the token-only transport
> contract and non-enumerating behavior in both locales. Add iOS and Android
> tests for cold/warm valid, expired/used, malformed, and offline links;
> assert Retry only for retryable transport failures, Back/recovery routes, and
> parity-catalog output. Reproduce the terminal case in installed Staging
> before claiming the fix. Also separate verification-success copy from
> password-reset success: Android currently shows `Email verified` over
> `Your password was changed` after a reset 204, while iOS routes the reset
> view through `verificationConfirmedTitle`. Define the context-correct reset
> success title in English and Portuguese on both platforms and test that
> verification and reset confirmations cannot reuse the wrong title.

## 10. Android Reactions empty-page validation

> In `app-android/app/src/main/java/com/bookclub/app/core/product/PageReactionService.kt:442–477`,
> fix pagination validation so a contract-valid `200` response with
> `{"items":[],"page":1,"limit":100,"hasNextPage":false}` is accepted as an
> empty terminal page. The current
> `identities.any(String::isBlank) || !seenIDs.addAll(identities)` expression
> treats `Set.addAll(emptyList()) == false` as duplicate IDs; it also lets a
> mixed page containing one new and one duplicate ID pass. This P1 was
> confirmed by the Android native Reactions load-error projection with a live
> schema-valid body, so it is separate from the earlier Club fixture mismatch.
> Validate blanks, within-page duplicates, and cross-page duplicates explicitly;
> reject an empty page only when `hasNextPage=true`, and preserve the
> page-bound generation fence. Add focused tests for empty first page, valid
> empty terminal page, within-page duplicate plus mixed-new IDs, cross-page
> duplicate, and normal pagination in the existing actual-service `MockWebServer`
> tests at
> `app-android/app/src/test/java/com/bookclub/app/core/product/PageReactionServiceTest.kt`
> (the current chain test covers only non-empty pages and pure duplicates).
> Exercise at least the owner and Club feed entry points; the shared paginator
> serves all four owner/Club/book/page feeds. Run focused service tests and the
> full Android unit suite; do not broaden unknown-route fixtures.

## 11. Reconcile behavior metadata with executed test nodes

> Update only the behavior-scenario evidence metadata and its validation tooling
> after comparing each reference against the recorded iOS xcresult and Android
> XML result nodes. Validate the full class and method, not only the first
> identifier accepted by `scripts/parity/check_product_parity.py:1537`. Preserve
> exact distinctions between executed passing methods, failed goldens, missing
> methods, related classes, and no evidence. Reconcile the five stale examples:
> password reset renamed at `BookclubTests.swift:2693`, club-create failures
> now use localized code copy at `:1742`, shared-reading update errors use
> localized code copy at `:252` and `:270`, club-origin Want to Read has no tape
> at `:3884`, and changelog metadata is five steps/80% with Dismiss and Done.
> Do not change product behavior to satisfy stale metadata. Keep the complete
> 122-row mapping and report exact executed totals separately from native UI
> runtime ledgers.

## 12. Android forbidden-response body reads off Main

> In `app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt:186-198,
> 239,343-344`, move response-body reads and any blocking cleanup off the Main
> thread. Preserve cancellation and current-session checks before and after the
> body read, map body-read I/O failures into the existing transport result, and
> guarantee response closure. Add an Android Main-thread regression using
> delayed/chunked success, error, and binary bodies that proves no
> `NetworkOnMainThreadException`, correct `403 EMAIL_NOT_VERIFIED` and 429
> handling, and no stale session publication after account change. JVM tests
> alone cannot catch this crash; do not disable StrictMode. Retest the native
> auth-failure path after the fix.

## 13. Android restricted Club name Save gate

> Reconcile `app-android/app/src/main/java/com/bookclub/app/ui/ClubSheets.kt:1283-1285`
> with current iOS behavior at `app-ios/Bookclub/ClubsView.swift:8757-8765`.
> Android currently disables Save whenever a restricted Club name was edited,
> even though its submitted payload accepts the edited name. Use the OpenAPI
> update contract and current iOS behavior to decide the intended gate. Add
> focused tests for unchanged restricted names, blank edited names, and
> nonblank edited names, then run the native settings path. Keep this separate
> from the reported scroll behavior and do not change server authorization.

## 14. Google Books commercial-rights and attribution review

> Before implementing any paid access or billing, obtain a product/backend
> decision and a reviewed rights/attribution disposition for Google Books.
> Check the current [Fees terms](https://developers.google.com/books/terms)
> requirement for a separate agreement or written permission before charging,
> and the [branding guidance](https://developers.google.com/books/branding)
> requirement for attribution and prominent links. Inspect the native Search
> source/assets and record the required UI/configuration work if approved.
> Do not claim that permission is absent, declare a legal violation, switch
> providers, invent attribution, or implement billing in this prompt. Keep the
> future paid-capacity direction owner-scoped and server-authoritative; plan and
> entitlement details remain undecided.

## 15. iOS AuthService operation-specific success statuses

**Status at snapshot review:** the source implementation is landed in
`bc61504d`; native wrong-2xx verification remains pending. Recheck the current
`AuthService` and tests before making any further change.

> In `app-ios/Bookclub/AuthService.swift`, add operation-specific success-status
> checks before publishing success or changing local session state. The relevant
> call sites are sign-in (`:159`), delete account (`:231`), reset request
> (`:244`), request verification (`:266`), confirmation (`:271`), reset
> (`:279`), profile/account update (`:298`), and session restore (`:368`), with
> sign-out in the adjacent auth flow. `APIClient.perform` accepts any 2xx, while
> the contract requires 200 for sign-in, session restore, account/profile update,
> and sign-out; 202 for request-email-verification and password-reset; and 204
> for confirmation, reset, and account deletion. Sign-up and resend already
> guard 202; preserve those guards and the strict checks in
> `ClubContractTransport` and Reactions. Add focused `MockURLProtocol` tests for
> each correct status, wrong 2xx status, empty-body response, error mapping, and
> reset/sign-out session convergence. Keep this scoped to the unguarded
> `AuthService` call sites; do not claim that every OpenAPI operation has this
> defect or that every listed status has failed in native runtime.

## 16. Distinguish Library load failure from an empty Library

> In `app-ios/Bookclub/LibraryView.swift:76-83`, give a failed load with no
> entries its own localized title, starting iOS-first. Add the key to the iOS
> copy catalog, regenerate/check the generated catalog, run required parity
> checks, and do native English and Portuguese spot-checks for empty, error,
> and retry states. Then mirror the catalog entry and projection on Android
> (`app-android/app/src/main/java/com/bookclub/app/ui/ReadingScreens.kt:1043-1050`)
> and repeat parity plus native spot-checks. Both clients currently reuse
> `libraryEmptyTitle` (“Your library is empty”) while showing the retryable
> `libraryLoadFailed` message; the native evidence is
> [`android-library-error.png`](android-library-error.png). Preserve true
> empty-library, empty-filter, populated, and retry states, accessibility
> labels, and loading semantics. Keep this copy-only; do not change the API
> contract or turn a transport failure into empty data.

## 17. Preserve Android Club Settings drafts across nested Rules

> Fix the Android Club Settings draft lifetime after the native reproduction
> recorded in `android-club-settings-draft-lost-after-rules.png/xml`. The
> `SignedInApp` `key(sheet)` boundary (`app-android/app/src/main/java/com/bookclub/app/ui/SignedInApp.kt:153`)
> recreates the `ClubSettingsSheet` subtree, while
> `SessionViewModel.kt:1195-1230` stores only the `ProductSheet` identity and
> `ClubSheets.kt:1146-1160` keeps the edited name, description, reading mode,
> shared duration, late-join policy, and import setting in that recreated
> subtree. The selected image is already staged in the ViewModel's
> `settingsImageReferences`; preserve that state through the same draft owner.
> The iOS nested sheet retains its parent draft at
> `app-ios/Bookclub/ClubsView.swift:8676`. Use a parent-owned draft or another
> scoped lifetime that survives opening “How club rules work”, Back, and the
> nested delete-cancel path. Do not remove `key(sheet)` blindly; it prevents
> wrong modal state inheritance. Discard the draft only on explicit Cancel,
> successful Save, session change, or a different Club identity. Add a native
> regression that edits every field/flag, opens Rules, returns with Back,
> asserts the draft is unchanged and no PATCH occurred, cancels nested delete,
> and verifies explicit Cancel/reopen resets only the intended draft. Run the
> focused Android test and the required iOS parity check; do not alter server
> authorization or unrelated sheet navigation.

## 18. Keep dirty Android Club Vault notes dismissible and recoverable

> Fix the confirmed Android Club Vault dismissal trap reproduced as follows:
> open Club detail → Quiet Atlas → Add note, type a dirty note, press Back to
> hide the keyboard, press Back again to dismiss the sheet, then try another
> Back, the scrim, tabs, and actions. The sheet hides visually but a full-screen
> “Close sheet” node remains and intercepts the UI; another Back/scrim tap does
> not recover it. Evidence is in
> `android-club-vault-note-dirty-keyboard.png`,
> `android-club-vault-note-dirty-hidden.png/xml`, and
> `android-club-vault-note-dirty-back-blank.png/xml`. The source path is
> `app-android/app/src/main/java/com/bookclub/app/ui/SignedInApp.kt:155-184`,
> where dismissal blocking is checked after the Material hide transition and
> does not establish a durable dirty-draft policy. iOS preserves the intended
> behavior with `interactiveDismissDisabled` in `app-ios/Bookclub/ClubVaultView.swift:1416`.
> Reproduce the delayed/in-flight Save case requested by the audit, then make
> the smallest Android host transition fix that prevents a dirty sheet from
> entering a hidden-but-intercepting state. Preserve the existing explicit
> discard flow, sheet identity, keyboard Back behavior, and successful Save.
> Do not blanket-disable drag or Back gestures. Add native checks for dirty
> scrim/Back/drag, explicit discard, delayed Save, Save failure, clean dismiss,
> and recovery after an interrupted transition; verify that the underlying
> Club controls remain reachable and no note is silently persisted.

## 19. Configure and verify HTTPS App Links before release

> Treat Android HTTPS App Links as a deployment prerequisite. The audited
> staging host returned 404 for `/.well-known/assetlinks.json`, while the iOS
> association file was reachable; the installed debug package remained
> unverified and a token-free HTTPS invitation resolved to the Android
> resolver. Configure an approved package name and the Play App Signing
> SHA-256 certificate fingerprints in the intended environment, and keep
> local debug fingerprints out of release configuration. Verify a valid
> 200 JSON Digital Asset Links response, then install the signed build and
> confirm verification with `adb` and real auth/verification/password-reset/
> invitation taps. Keep the custom-scheme route as a separate fallback test;
> do not weaken token parsing or claim a release link is verified from a
> local debug package.

## 20. Supply reviewed public legal and support destinations

> Treat the blank Privacy Policy and Terms destinations as an operator/release
> gate. Support is already configured in `app-ios/Config/Legal.xcconfig`;
> verify its reviewed destination rather than treating it as blank. Obtain the
> reviewed HTTPS Privacy and Terms URLs and configure them in the iOS legal
> configuration and Android release properties for the intended environment.
> Validate each destination from signed-out landing in English and Portuguese,
> verify the configured support action, and confirm unavailable/malformed legal
> configuration still fails closed. Do not invent URLs, commit private
> endpoints, or treat current unavailable feedback as a product navigation
> failure.

## Execution order and dependencies

| Group | Prompts | Dependency |
| --- | --- | --- |
| Current P1 correctness | 1, 2, 10, 12, 18 | Fix or explicitly disposition the confirmed client transport, mutation, Main-thread, and dismissal failures before using those paths as release evidence. |
| Fixture repair | 8 | Repair the test-owned missing route; it is harness evidence, not a production P1. |
| State and copy convergence | 9, 15, 16, 17 | Preserve session, draft, and localized-state semantics while the platform workers finish the relevant native checks. |
| Focused product surfaces | 4, 6, 7, 13 | Each prompt owns its surface and regression evidence; do not couple unrelated UI rewrites. |
| Evidence and release | 3, 5, 11, 14, 19, 20 | Complete CI/evidence, rights review, public legal configuration, and HTTPS App Link verification before claiming release readiness or paid access. |

Prompt 14 is a rights/review gate for future billing; it does not block
reminders, insights/export, or Club recap proposals. The existing local file
`docs/plans/maestro-luna-implementation-prompt.md` remains the separate future
native-tour plan outside this pack.

## Release prerequisites that are not implementation prompts

- **Android Club settings scroll — exact-reproduction follow-up:** the
  corrected fixture reached Settings and found no general bottom lock, but the
  user's exact device/gesture/keyboard case remains unresolved. Preserve the
  diagnose-first prompt above; static `verticalScroll` and this single pass do
  not establish a universal fix or defect.

- Populate reviewed public HTTPS Privacy and Terms destinations in iOS
  `Config/Legal.xcconfig` and the Android release configuration. This is an
  operator/release action; do not invent URLs in a code patch.
- Preserve the staging release boundary recorded in `app-ios/AGENTS.md`:
  Release still uses staging, and the Staging archive/profile must not be
  distributed until production origin, signing, and release Firebase
  configuration are explicitly decided. Keep credentials and signing
  material out of this QA work.
- Decide the future paid-capacity policy and obtain a versioned backend
  entitlement contract before writing purchase code. The current OpenAPI has
  no purchase or entitlement operations. The adjacent API policy already
  defines two owned open Clubs, two total memberships, five seats, and
  four available books (`src/modules/v1/clubs/clubs.policy.ts:14-22`); the
  app's five/ten figures are documentation drift. Keep the future paid-capacity
  direction owner-scoped, with plan and entitlement details undecided. Define
  server-authoritative capabilities, tester grants, account linking, restore
  across devices/platforms, duplicate-purchase prevention, and
  grace/downgrade behavior that preserves clubs and reading history. Then
  create separate StoreKit 2 and Play Billing implementation work with receipt
  validation and lifecycle tests only after the contract is approved.
- Build the deterministic cross-platform tour harness described in the
  existing local file `docs/plans/maestro-luna-implementation-prompt.md` after
  the product fixes above. That untracked planning file is outside this pack;
  the harness is a coverage prerequisite, not a claim that the current
  binaries support a complete launch-controlled tour.

The rating accessibility snapshot does not yet warrant a fix prompt: source
already supplies one localized adjustable accessibility element and hides the
child star buttons when the label is present. Rebuild and inspect the shipped
hierarchy before changing that control.
