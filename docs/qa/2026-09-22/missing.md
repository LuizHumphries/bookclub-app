# Missing native paths — 2026-09-22

This is the finite follow-up list from the latest
[`ios-paths.md`](ios-paths.md) and [`android-paths.md`](android-paths.md)
ledgers. A row is missing when the audit did not record the named action and
required outcome together. A completed happy path is not repeated here. A
missing path is not a product failure unless it appears in
[`failures-and-prompts.md`](failures-and-prompts.md) as a reproduced defect.

## Classification

- **Locally unrun:** the native action still needs a bounded run.
- **Bug-blocked:** the route was attempted, but a confirmed client defect
  blocks trustworthy completion; the failure index owns the fix prompt.
- **Fixture/evidence limit:** a temporary route, stale baseline, or evidence
  mapping prevents a valid claim; this is not a production defect.
- **OS/external:** the result depends on mailbox delivery, OS services,
  signed deployment, reviewed URLs, storage/provider behavior, or another
  release boundary.
- **Product contract absent:** the current product/API contract has no
  implementation to exercise.

The 53 screen IDs remain exhaustive in [`full-coverage.md`](full-coverage.md),
the 122 behavior IDs in [`behavior-test-evidence.md`](behavior-test-evidence.md),
and the 113 OpenAPI operations in [`operation-accounting.md`](operation-accounting.md).

## iOS — locally unrun

| Area | Remaining native steps | Boundary |
| --- | --- | --- |
| Club creation and limits | Submit a valid under-limit Club, read it back, then cover create failure/retry and the loaded-limit response. The cap sheet and empty-name validation were already observed. | No successful create mutation was submitted. |
| Club settings and membership edge cases | Reopen Rules without losing every parent settings draft; exercise role authorization/error/retry, restricted-name Save authorization where the surface exists, owner Leave before transfer, member Leave after owner transfer, and post-owner Club delete/readback. | Settings save/Rules read-only, the role mutation batch, transfer with former-owner Leave, and an earlier synthetic Club delete passed; draft retention and these authorization, durability, and failure branches remain open. |
| Past Read review and import | Complete a fresh catalog-only Past Read import and readback, exercise the duplicate/current or archived `409` conflict, and repeat **Haven’t read it** with a stateful GET/readback. **I’ve read it** passed the v4 stateful pending-review sequence; the earlier Haven’t-read result was controlled UI evidence. | Import, conflict, and stateful Haven’t-read evidence are missing. |
| Shared Reading variants | Exercise random draw, member selection, and the remaining authorization, conflict, retry/offline, and backend-refresh paths. Manual selection, scheduling, start/finalize, and vote replacement already have synthetic readback. | The missing branches need one bounded run each. |
| Club Vault durability | After Finish/Grace/Archive/Delete/Withdraw, reopen the personal Library and reading history and verify preservation with the post-mutation projections. Add mutation failure/retry/offline cases and backend durability. | The preservation copy was seen; actual post-mutation personal readback was not checked. |
| Media follow-through | Remove Account and Club images, exercise upload failure/retry, and fetch the authenticated original image as binary with the fallback path. | Small-image save/readback and local oversized rejection passed; fixture data-URI readback is not binary storage evidence. |
| Safety report | Exercise native failure/retry and the completed moderation receipt against the real flow. | The successful synthetic receipt is only a success subset. |
| Reactions | Exercise delete/cancel, audience change after save, pagination, feed-load failure/retry, and the full accessibility interaction. | Compose/publish passed; the center hit target is bug-blocked by [Prompt 6](luna-prompts.md#6-ios-reactions-section-header-hit-target), and spoken VoiceOver behavior was not verified. |
| Preferences and badges | Read back app-icon selection after relaunch; verify notification permission/category behavior with the OS; exercise badge empty/load-error states and show-once behavior across relaunch. | Language/dark and badge catalogue surfaces were observed; icon readback, OS push, and error branches were not. |
| Auth/session edges | Complete an actual mailbox link, newer-link replacement/concurrency, expired-link network retry, logout/session-fence races, and the remaining operation-specific wrong-2xx status cases. | Terminal recovery is bug-blocked by [Prompt 9](luna-prompts.md#9-auth-link-terminal-recovery-and-context-copy); broad status guards are covered by [Prompt 15](luna-prompts.md#15-ios-authservice-operation-specific-success-statuses). |

## Android — locally unrun

| Area | Remaining native steps | Boundary |
| --- | --- | --- |
| Club creation, caps, and lifecycle | Enter the loaded cap/limit path, submit a valid Club and read it back, exercise restricted-name Save, complete successful Close → Reopen and Delete/readback, then cover create/save/lifecycle failure and retry. | Owner detail, roster actions, invitations, transfer, former-owner Leave, and the Glass Orchard personal UserBook Add/readback/remove already passed. No native Club creation or successful Close → Reopen/Delete mutation was recorded. |
| Invitations | Complete signed-out accept/deep-link handoff, expired/revoked/duplicate cases, and issue/list/accept failure/retry. | Create/list/revoke passed; the acceptance and negative lifecycle paths remain local gaps. |
| Shared Reading | Open the dedicated Club Reading and Shared Reading setup sheets; exercise book selection, manual/random/member selection, round create/start/finalize, poll/vote replacement, member affordances, refresh, conflicts, and retry/offline. | Settings duration/late-join and scroll states are a different surface and do not count as the live flow. |
| Past Read and Club Vault | Import a distinct catalog-only ClubBook, resolve I’ve Read/Haven’t Read, and commit/read back Finish, Grace, Archive, Delete, and Withdraw. | The Glass Orchard sequence was a personal UserBook Add/readback/remove flow, not ClubBook/Past Read/Vault evidence. The connected past-review route is also fixture-blocked by [Prompt 8](luna-prompts.md#8-android-readingfixture-missing-past-review-route). |
| Personal Undo | Execute native Undo with `DELETE /v1/reading-records/{id}` followed by replacement `POST /v1/user-books/{id}/reading-records`, then verify the active record, history, and Library projection. | The `409` from the fixture `/reset` probe was not native Undo evidence. The v4 same-ID reset boundary is recorded below. |
| Notes, Reactions, and safety | Exercise populated Reactions, compose/publish, delete/cancel/audience changes, pagination, feed failures, note deletion/failure, and the native safety-report receipt/retry flow. | The valid empty Reactions terminal page is bug-blocked by [Prompt 10](luna-prompts.md#10-android-reactions-empty-page-validation); the dirty note editor is bug-blocked by [Prompt 18](luna-prompts.md#18-keep-dirty-android-club-vault-notes-dismissible-and-recoverable). |
| Media | Select small and oversized Club images, upload/read back, remove, retry failures, and verify authenticated binary fallback. | No complete Android media sequence was recorded. |
| Preferences and badges | Read back app-icon/photo changes after relaunch, verify notification permission/category transitions, and exercise badge detail plus empty/error/show-once states. | Profile/name, notification rows, and catalogue entry were reached; durable icon/media/OS and error branches were not. |
| Session and transport | Run delayed/chunked success/error/binary responses, 401/403/409/429/500 retry combinations, duplicate mutation/accept attempts, and stale-session publication after account change. | The forbidden `403` path is bug-blocked by [Prompt 12](luna-prompts.md#12-android-forbidden-response-body-reads-off-main); the expired invitation busy ordering is static-only in [Prompt 1](luna-prompts.md#1-android-expired-invitation-busy-state). |

## Both platforms — cross-cutting local gaps

The remaining bounded matrix includes delayed and offline responses, duplicate
submission/accept, cancellation during an in-flight mutation, and the
post-account-change session fence. It also includes large-font and keyboard
permutations for every long sheet; actual VoiceOver focus/value/action speech;
actual TalkBack focus, actions, and values; and Reduce Motion final-state
checks. Selected font/keyboard and AX hierarchy states were recorded, but the
full OS accessibility behavior was not.

## Bug-blocked paths

These rows are intentionally separate from locally unrun work because a fresh
run would repeat a confirmed failure until the owning prompt is fixed:

- iOS password-reset request failure — [Prompt 2](luna-prompts.md#2-ios-password-reset-request-failure-projection).
- iOS Club confirmation copy/medium-sheet initial viewport — [Prompt 4](luna-prompts.md#4-club-confirmation-copy-and-medium-sheet-presentation).
- iOS Reactions center hit target — [Prompt 6](luna-prompts.md#6-ios-reactions-section-header-hit-target).
- iOS/Android auth-link terminal recovery/context — [Prompt 9](luna-prompts.md#9-auth-link-terminal-recovery-and-context-copy).
- Android empty-terminal Reactions page — [Prompt 10](luna-prompts.md#10-android-reactions-empty-page-validation).
- Android forbidden response body read on Main — [Prompt 12](luna-prompts.md#12-android-forbidden-response-body-reads-off-main).
- Android nested Club Settings draft loss — [Prompt 17](luna-prompts.md#17-preserve-android-club-settings-drafts-across-nested-rules).
- Android dirty Club Vault note dismissal — [Prompt 18](luna-prompts.md#18-keep-dirty-android-club-vault-notes-dismissible-and-recoverable).

## Fixture and evidence limits

- The temporary v4 reset route keeps the personal ReadingRecord **same-ID**;
  the real API uses replacement-ID semantics and hides the old record. Native
  Android Undo's DELETE-plus-replacement-POST sequence remains unverified as a
  separate native path; the fixture reset behavior does not determine that
  sequence's result.
- Android connected refresh evidence is blocked by the test-owned missing
  `GET /v1/clubs/{clubId}/past-read-reviews` route; use [Prompt 8](luna-prompts.md#8-android-readingfixture-missing-past-review-route).
- iOS and Android golden mismatches require one-by-one reference/fixture triage
  under [Prompt 5](luna-prompts.md#5-golden-baseline-drift-triage), not blanket
  regeneration.
- Native CI selection and stale behavior references remain evidence gaps under
  [Prompt 3](luna-prompts.md#3-native-ci-coverage) and [Prompt 11](luna-prompts.md#11-reconcile-behavior-metadata-with-executed-test-nodes).

## OS and external prerequisites

Actual mailbox delivery and auth-link completion, OS push/FCM delivery,
signed HTTPS App Links and Digital Asset Links, public reviewed Privacy/Terms/
support destinations, release origin/signing/Firebase configuration, Google
Books provider/storage behavior, and backend production authorization are
external or release checks. The Android `assetlinks.json` check returned 404;
the iOS association file was reachable, but neither result proves a signed
production handoff. Privacy and Terms are blank locally; support is configured
and needs destination review. Track the bounded work in [Prompt 19](luna-prompts.md#19-configure-and-verify-https-app-links-before-release) and [Prompt 20](luna-prompts.md#20-supply-reviewed-public-legal-and-support-destinations).

## Product contract absent

StoreKit 2 and Play Billing are not merely unrun native UI. The current
product/API contract has no purchase, receipt, entitlement, restore, or
subscription implementation, so there is no valid native path to execute.
Capacity, ownership, entitlement, downgrade, and restore decisions belong in
[`membership-readiness.md`](membership-readiness.md); later reminders,
insights/export, and Club recap proposals belong in
[`future-feature-prompts.md`](future-feature-prompts.md). Do not mark those
future features as missing coverage for the existing product.
