# Bookclub release execution — 2026-09-05

The user requested iOS build 2 with published legal documents/privacy review and Android
release setup. Neither store has received a new build in this execution. This record
supersedes the September 4 Android deferral and the assumption that the old local iOS
archive is compatible with current staging.

## Completed

- Synced the mobile OpenAPI snapshot to backend `2355bcd062a83ae36f5495b47964b8cc3b716ac8`,
  observed READY as `dpl_3M4uPXM96ScvvpyZFpsYGKWsrQsE`.
- Adapted both clients to empty signup 202: password-setup email, no session, clear
  password fields, preserve destination email and pending invitation.
- Library summaries omit notes. Personal book details hydrate notes before editing;
  unchanged summaries preserve hydrated notes, and failures expose retry.
- Club invitations, books, shared-reading polls and rounds load all response pages.
- Android now mirrors iOS public legal/support access with safe destination validation.
- Public identity confirmed by the user: **Luiz Gustavo Humphries de Araujo Frota**;
  contact **bookclub.global.contact@gmail.com**; moderation owner is the operator.
  Source drafts and both app support configurations include those facts. No email was sent.
- [Store privacy worksheet](store-privacy-answers.md) and
  [live legal review](2026-09-05-live-legal-review.md) are prepared; no store privacy
  form was submitted or marked complete.

## Live legal pages

Staging advanced to backend `9f6b18057d4f026d88dd4d9d9c99154e12bdf086`, deployment
`dpl_FUyWbgXXXazJvXdTmn49afhqs6dj` (READY). It adds legal HTML routes; its OpenAPI
bytes are identical to the synchronized snapshot (SHA-256
`4f52d213008ad2a5c60475a5bda53aed46fd155334be0e6437238a2fe4c7f102`).

Unauthenticated HTTPS returned 200 HTML for `/privacy`, `/terms` and `/delete-account`
on `https://bookclub-api-staging.vercel.app`. They contain draft banners and respectively
16, 18 and 4 `PENDENTE` occurrences. The same paths on `https://bookclub-api.vercel.app`
returned 404. The staging paths can become canonical legal destinations once the
documents are finalized. App Privacy/Terms URL configuration remains empty while
they serve unfinished drafts.

Unresolved content includes provider/backup/transfer details, actual retention,
audience and minor-data handling, terms acceptance, and moderation/appeal operation.
Naming a moderator does not supply the missing general reporting and blocking controls.
These app-distribution controls are separate from finalizing accurate legal text.

## Verification

- iOS Staging: **291 tests passed, 0 failed** on iPhone 17 Pro.
  Result: `/private/tmp/bookclub-ios-sept5-contract-final.xcresult`.
- Contract schema checks and root product parity audit passed.
- Android: **55 unit tests passed**, lint, debug assembly, screenshot validation,
  staging lint and the optimized/signed `bundleStaging` build passed.
- Signed Android candidate: `app-android/app/build/outputs/bundle/staging/app-staging.aab`,
  `com.bookclub.app.staging`, version code `1`, version name `0.1.0-staging`.
  SHA-256: `f1200027433120491f70c27e4e052326268e9e297ebfc039ec8313d835675c00`.
  This candidate still has empty Privacy/Terms URL configuration and is not for distribution.
- Artifact inspection found no `google_app_id`, `google_api_key`, or
  `default_web_client_id` resource markers; Firebase libraries remain included.
  This is static evidence, not a runtime network/privacy certification.
- No Android device is attached, so connected runtime tests were unavailable.

## Android signing and account

- Permanent upload key created outside the repository:
  `/Users/lgfrota/Library/Application Support/Bookclub/signing/bookclub-staging-upload.jks`.
  RSA 4096, encrypted PKCS12, alias `bookclub-staging-upload`, private file mode 0600.
- Random password is stored in macOS Keychain under service
  `com.bookclub.android.staging.upload`, account `bookclub-staging-upload`.
  It was never printed, placed in source, or passed literally on a command line.
  Upload certificate SHA-256:
  `02:C5:8D:83:D3:10:2E:12:0B:E4:EB:77:9F:43:50:E5:81:71:FE:21:AF:C7:73:12:56:F3:F5:05:6A:CA:37:0D`.
  This is the upload certificate, not the future Google Play app-signing certificate.
- The user requested Mac-only storage. Verified encrypted backup:
  `/Users/lgfrota/Library/Application Support/Bookclub/signing-backups/bookclub-staging-upload-2026-09-05.p12`.
  Backup SHA-256: `80f1a67eed5c5b0dcf1afe28fb45392712e320d327136f4cf337f31078b1a469`.
  FileVault is on. This local copy is not protection against loss of the Mac.
- Play account exists under `luizgustavo.humphries@gmail.com`, personal account ID
  `8590187435443134209`. The user completed registration/identity upload while work
  continued. Google is reviewing the identity documents; contact-phone verification
  depends on that review. `Create app` is currently disabled until verification finishes.
  No registration fee or agreement was accepted by this agent.
- No Play app record, app-signing fingerprint, internal release, or verified Android
  asset-links record has been created yet.

## iOS upload hold

TestFlight still contains approved build `0.1.0 (1)` and the existing `Friends` group.
Build 2 has not been uploaded. The September 4 archive predates the API adaptations
and must not be used. Rebuild with finalized legal URLs, verify the exact archive,
then upload build 2 using the existing staging app record.
