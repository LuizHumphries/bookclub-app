# iOS beta execution — 2026-09-04

Scope: iOS only. Android source, signing and Play Console configuration were not changed.
This record supersedes the earlier plan's assumptions about App Store Connect access and groups.

## Implemented in the app

- Build number is now `2` in all six Xcode build configurations; marketing version remains `0.1.0`.
- Landing, signup and Account expose Privacy Policy and Terms/Community Standards actions.
- Account has a Legal and support group, including the public support email action.
- Legal destinations accept HTTPS without embedded credentials, query strings or fragments.
  Support email rejects header/recipient injection. Opening support prepares a mail draft;
  it does not send a message.
- Missing configuration and unsuccessful URL opening produce localized feedback. No unfinished
  document or invented URL is opened, and the signup sentence no longer claims implicit acceptance.
- English/Portuguese copy, current iOS screen specifications, behavior fixtures and visual
  baselines are updated. Android implementation parity is explicitly deferred by user scope.

Configure the actual published destinations in `app-ios/Config/Legal.xcconfig`:

```text
BOOKCLUB_PRIVACY_POLICY_URL
BOOKCLUB_TERMS_URL
BOOKCLUB_SUPPORT_EMAIL
```

These values are intentionally empty until the operator supplies real publication/contact facts.
The links are implemented, but **the privacy/terms publication requirement is not complete**.

## Verification

- Full iOS Staging suite: **285 tests passed, zero failed**, iPhone 17 Pro, iOS 26.5, Xcode 26.6.
- Result: `/private/tmp/bookclub-ios-beta-final-tests.xcresult`.
- Additional support-email injection cases were added after the full run; a focused rerun
  passed separately (1 test) in `/private/tmp/bookclub-ios-beta-support-tests.log`.
- Changed/new legal baselines were rendered and visually inspected; the full suite then compared
  the recorded baseline files. The approved iOS baseline registry includes the added images.
- Computer opened the installed staging app, navigated to Account, verified the three legal/support
  actions and confirmed the missing-policy feedback by tapping Privacy Policy.
- `scripts/parity/check-product-parity.sh` passes. This validates the current static artifact
  checks; it does not mean the deferred Android UI changes were implemented.
- `git diff --check` passes.
- A local archive was created at `/private/tmp/bookclub-ios-beta-build-2.xcarchive`.
  `codesign --verify --deep --strict` passed using the system trust store. Archive metadata
  confirms `com.bookclub.app.staging`, `0.1.0 (2)`, the staging API and Apple Distribution
  signing for team `NVK6CA65GX`. All three legal/support settings are still empty; this is
  a packaging verification artifact, not an approved distribution candidate.

## Verified in App Store Connect using Computer

- Existing app: **Bookclub**, Apple ID `6805296622`, bundle ID `com.bookclub.app.staging`.
- TestFlight contains `0.1.0 (1)`, uploaded August 26, 2026 at 00:12 as displayed by Apple.
  Its status is **Approved** and Apple shows 81 days until expiry at inspection time.
- Both **Internal Testing** and external **Friends** are already attached to build 1.
- Friends has **0 testers**, **1 build**, and an existing public link with a **20-tester cap**.
  No duplicate group was created and no invitations were sent.
- App Privacy has no policy URL and still presents **Get Started** for data disclosures.
- TestFlight already has test instructions and an existing review-account entry. This inspection
  does not establish whether the account is permanent, functional or appropriately seeded.
- Saved the Portuguese beta description in TestFlight; Apple displayed **Saved**:

> Bookclub ajuda leitores a organizar livros, acompanhar o progresso de leitura e compartilhar
> leituras em clubes privados. Esta versão beta usa um serviço de staging e é destinada a
> testadores convidados.

Do not confuse the public App Store version `1.0` in Prepare for Submission with TestFlight
marketing version `0.1.0`. No public-store submission or version change was performed.

## Backend safety dependency

The existing sibling backend checkout has extensive uncommitted work and newer authentication
changes. It was preserved. A separate draft checkout was created at
`/private/tmp/bookclub-ios-safety-20260904`, branch `codex/ios-beta-safety`, starting from the app's
pinned backend revision `d772f81d0a118755076348534a2310f56452b6cc`.

That draft is **not deployed, not the mobile transport source of truth, and not release-ready**.
The app's pinned OpenAPI remains unchanged. The draft includes transactional report
idempotency, tighter member-note authorization, publication-specific acceptance checks and
report foreign keys that preserve account-deletion behavior. Staging/production startup now
requires a complete versioned legal document bundle; **13 runtime-configuration tests pass**.
The full isolated backend regression suite passed **168 tests in 23 files**;
a subsequent focused test passed for reported-note author identity and account deletion
while retaining report evidence. Type checking, lint and generated OpenAPI checking passed.
The temporary database container was stopped after validation.
This is backend validation only; the new safety contract has not been deployed or integrated
into iOS. See `docs/safety-beta.md` in that checkout for the contract and explicit limitations.
A complete audit of enforcement still remains. Companion unregistered Swift
transport/view prototypes are preserved under `ios-client-candidate/` in that isolated checkout;
they are not part of the current app or its test claims.
Acceptance enforcement, effective per-user protection, pre-publication filtering, moderation
actions and an operational drill must all pass before the UGC gap can be considered closed.

## Remaining gates

1. Supply the public legal operator/contact/hosting facts and finalize retention/provider/audience
   decisions in the existing [privacy package](../legal/README.md).
2. Finish and publish privacy and [Terms/Community Standards](../legal/terms-community-standards.pt-BR.md),
   then configure and test the actual app destinations.
3. Complete, review, deploy and version the backend safety contract; integrate acceptance,
   reporting and protection into iOS with boundary tests.
4. Assign moderation ownership and response targets; execute the [moderation drill](../legal/moderation-runbook.md).
5. Complete App Privacy and verify the permanent staging review account/contact using the
   [review packet](ios-testflight-review-packet.md). Credentials stay outside the repository.
6. Archive/upload the finished build `2` (or next unused number), reuse Friends, satisfy Apple's
   review requirements for that build, and verify it through a physical-device TestFlight pilot.
7. Only then expand invitations using the intended recipient list or the existing capped link.

The local archive was not uploaded, build 2 was not submitted, no legal policy was published and no
invitation was sent during this execution stage.
