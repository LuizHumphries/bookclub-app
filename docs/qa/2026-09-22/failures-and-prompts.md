# Failures, harness findings, and fix prompts — 2026-09-22

This index separates reproduced native failures from static findings, fixture
and evidence problems, release gates, and a diagnosis-only gap. The copy-ready
implementation text is in [`luna-prompts.md`](luna-prompts.md); every finding
below links to its owning prompt. A path with no complete execution belongs in
[`missing.md`](missing.md), not in this failure index. No product fixes were
implemented as part of this report.

> This is a 2026-09-22 audit snapshot. Before applying any prompt, inspect the
> current `HEAD`, `git status`, and active source changes. Prompts may already
> be landed or in progress; avoid duplicate fixes. Prompt 9's source
> implementation landed in `b4c9c4a`, and Prompt 15's landed in `bc61504d`;
> native verification remains pending for both.

## Confirmed native failures

These ten groups were observed in a native simulator/emulator run or in a
native response projection. The four P1 groups are the iOS reset failure and
the Android Reactions, forbidden-response, and dirty-note failures.

| Prompt | Finding | Evidence and scope | Disposition |
| --- | --- | --- | --- |
| [2](luna-prompts.md#2-ios-password-reset-request-failure-projection) | iOS password-reset request failure is hidden | A closed-port request re-enabled the button without a visible error or success notice; [`ios-reset-failure.jpg`](ios-reset-failure.jpg). | **P1 client bug.** Project the non-field failure into a visible, retryable notice. |
| [10](luna-prompts.md#10-android-reactions-empty-page-validation) | Android Reactions rejects an empty terminal page | A contract-valid `200` response with `items: []`, `page: 1`, `limit: 100`, and `hasNextPage: false` rendered the native load error. The source validator treats `Set.addAll(emptyList()) == false` as duplicate IDs. | **P1 client bug.** Accept an empty terminal page and validate within-page and cross-page duplicates explicitly. |
| [12](luna-prompts.md#12-android-forbidden-response-body-reads-off-main) | Android forbidden response reads its body on Main | Contract-valid `403 EMAIL_NOT_VERIFIED` caused `NetworkOnMainThreadException` in `ApiClient.consume`; [`android-auth-403-crash.log`](android-auth-403-crash.log). | **P1 client bug.** Move body reads and blocking cleanup off Main while preserving cancellation and session fences. |
| [18](luna-prompts.md#18-keep-dirty-android-club-vault-notes-dismissible-and-recoverable) | Android dirty Club Vault note leaves an invisible modal | After a dirty note, keyboard Back and sheet Back hid the content but left a full-screen Close node; Back and scrim did not recover the Vault. [`android-club-vault-note-dirty-back-blank.png`](android-club-vault-note-dirty-back-blank.png). | **P1 client bug.** Make dismissal transition-safe and keep the explicit discard/Save policy usable. |
| [4](luna-prompts.md#4-club-confirmation-copy-and-medium-sheet-presentation) | iOS Club confirmation copy and medium-sheet presentation | The Remove Reading confirmation exposed internal model names/repeated preservation copy; its initial medium-sheet viewport clipped the title/action and left Cancel below the viewport. The empty under-limit Create Club field also used profile-oriented copy. [`ios-reading-withdrawal-initial.jpg`](ios-reading-withdrawal-initial.jpg). | **P2 client copy/layout bug.** Use user-facing copy, make the initial sheet viewport operable, and add Club-specific empty-name validation copy. |
| [6](luna-prompts.md#6-ios-reactions-section-header-hit-target) | iOS Reactions center hit target | Title/AX activation toggled the collapsed section, but a tap in the blank center of the same 84-point header did nothing. [`ios-reactions-header.jpg`](ios-reactions-header.jpg). | **P2 interaction bug.** Make the full visible header one hit target. VoiceOver focus and spoken value behavior remain unverified. |
| [9](luna-prompts.md#9-auth-link-terminal-recovery-and-context-copy) | Auth-link terminal recovery and context copy are wrong | Installed Staging iOS expired/used verification reached a generic “link sent to:” header with no destination, then Account-directed copy led back to signed-out landing where Account was unavailable. Android also showed reset success with verification wording and lacks equivalent retryable terminal recovery. [`ios-auth-link-expired.jpg`](ios-auth-link-expired.jpg). | **P2 client copy/recovery bug.** Source implementation landed in `b4c9c4a`; native verification of the recovery states remains pending. |
| [15](luna-prompts.md#15-ios-authservice-operation-specific-success-statuses) | iOS verification accepts the wrong success status | A controlled verification `202` rendered the contract `204` confirmation state; [`ios-auth-verify-202-accepted.jpg`](ios-auth-verify-202-accepted.jpg). | **P2 contract/client gap.** Source implementation landed in `bc61504d`; native verification of the wrong-2xx cases remains pending. Do not generalize this native reproduction to every auth call. |
| [16](luna-prompts.md#16-distinguish-library-load-failure-from-an-empty-library) | Library load failure uses the empty title | iOS and Android showed the empty-library title above retryable load-error copy while retaining a usable retry action. [`ios-library-error-copy.jpg`](ios-library-error-copy.jpg), [`android-library-error.png`](android-library-error.png). | **P2 copy/state bug.** Give transport failure its own localized title while preserving true empty and retry states. |
| [17](luna-prompts.md#17-preserve-android-club-settings-drafts-across-nested-rules) | Android Club Settings draft is lost through Rules | Editing a name, opening Rules, and pressing Back restored the old draft without a PATCH. [`android-club-settings-draft-lost-after-rules.png`](android-club-settings-draft-lost-after-rules.png). | **P2 client state bug.** Keep the parent-owned draft through nested Rules and discard only on the documented boundaries. |

## Static findings needing focused implementation

These are source or contract findings without a native reproduction in this
audit. They must not be reported as confirmed runtime failures.

| Prompt | Finding | Evidence and scope | Disposition |
| --- | --- | --- | --- |
| [1](luna-prompts.md#1-android-expired-invitation-busy-state) | Android expired invitation mutations can remain busy | `SessionViewModel` writes busy state before expired mutation-ID reconciliation in `acceptInvitation`, `issueInvitation`, and `revokeInvitation`; no native reproduction was claimed. | **Static P1 candidate.** Validate the mutation ID before setting busy or clear the exact busy state on the null path. |
| [13](luna-prompts.md#13-android-restricted-club-name-save-gate) | Android restricted Club name Save gate | `ClubSheets.kt` disables Save when a restricted Club name is edited; the restricted native state was not run. | **Static finding.** Reconcile the gate with the current iOS behavior and contract, then run the focused native case. |
| [15](luna-prompts.md#15-ios-authservice-operation-specific-success-statuses) | Other iOS AuthService operations accept broad 2xx responses | `APIClient.perform` accepts any 2xx and several unguarded `AuthService` call sites have operation-specific contract statuses. Only the verification `202` path was reproduced natively. | **Static P2 contract gap.** Test each correct and wrong 2xx status without claiming every operation has failed. |

## Harness, evidence, and baseline findings

These findings belong to the test harness, CI selection, evidence mapping, or
visual reference set. They are not product failures unless their linked work
finds a separate native defect.

| Prompt | Finding | Evidence and scope | Disposition |
| --- | --- | --- | --- |
| [8](luna-prompts.md#8-android-readingfixture-missing-past-review-route) | Android connected fixture omits the past-review route | Connected instrumentation received 404 for `GET /v1/clubs/{clubId}/past-read-reviews`; intended NOT_FOUND handling tombstoned the Club and masked later refresh assertions. The contract-valid empty body is `{page, limit, hasNextPage, reviews: []}`. | **Fixture failure.** Add only the missing test-owned route and rerun the focused and full connected cases. |
| [5](luna-prompts.md#5-golden-baseline-drift-triage) | Visual baselines need one-by-one triage | iOS result bundles contain six golden cases/43 assertions failing; Android preview validation has five of eight mismatches. | **Evidence triage.** Compare current output, fixtures, and references individually; do not regenerate all baselines. |
| [3](luna-prompts.md#3-native-ci-coverage) | Native CI selection is incomplete | The workflow omits four existing iOS test classes and has no supported connected Android instrumentation job. | **Verification gap.** Extend the workflow narrowly and preserve failure propagation. |
| [11](luna-prompts.md#11-reconcile-behavior-metadata-with-executed-test-nodes) | Behavior metadata can accept stale references | The parity checker accepts only the first identifier in one path and scenario metadata includes renamed methods/stale semantics. | **Evidence tooling finding.** Validate fully qualified class and method nodes and preserve exact pass/fail/missing distinctions. |

The temporary HTTP connection-contamination issue was repaired by closing the
isolated fixture responses, and the repaired `204 → 200`, `403 → 200`, and
`429 Retry-After → 200` probe is recorded as harness evidence. It is not an
open client failure in this index.

## Release and external gates

These are release, rights, or operator decisions rather than native app
failures.

| Prompt | Gate | Current evidence and required disposition |
| --- | --- | --- |
| [14](luna-prompts.md#14-google-books-commercial-rights-and-attribution-review) | Google Books commercial rights and attribution | Review the current Google Books fees/branding terms and obtain a product/backend rights decision before paid access or billing. |
| [19](luna-prompts.md#19-configure-and-verify-https-app-links-before-release) | Android HTTPS App Links | The audited staging host returned 404 for `/.well-known/assetlinks.json`; the installed debug package remains unverified. Configure release fingerprints and verify signed auth/verification/reset/invitation links. |
| [20](luna-prompts.md#20-supply-reviewed-public-legal-and-support-destinations) | Public legal and support destinations | Privacy and Terms are blank in the reviewed local configuration. Support is configured in `Legal.xcconfig`; verify its reviewed destination. Obtain and configure reviewed HTTPS legal URLs on both clients and keep unavailable configuration fail-closed. |

## Diagnose-only gap

| Prompt | Finding | Disposition |
| --- | --- | --- |
| [7](luna-prompts.md#7-diagnose-android-club-settings-scroll-before-proposing-a-fix) | Android Club Settings bottom-scroll report | The corrected Pixel 8/API 37 run reached the bottom, kept controls operable, and did not reproduce a general lock. The user's exact device, text scale, keyboard, sheet state, and gesture sequence remain pending. Reproduce or document the verification gap before proposing a fix. |

## Fixture boundary

The v4 temporary fixture's personal ReadingRecord reset keeps the same record
ID. The real API uses replacement-ID semantics and hides the old record. The
Android `409` from the fixture `/reset` probe was not native Undo evidence;
native Undo's `DELETE` plus replacement `POST` and readback remain unverified.
This is a fixture limitation and an open native path, not a new product bug.
