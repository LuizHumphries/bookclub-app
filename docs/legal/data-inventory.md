# Privacy inventory and evidence

Inspected 2026-09-04. This is a source-code inventory, not a production audit or a
store-form submission. It covers the iOS authority, Android mirror and the local
backend checkout. No credentials, environment files or personal production records
were read for this inventory.

## Revisions and limits

- App checkout: `07c8c3621f0dca87c5ceba7453d934104eab0b60`.
- Versioned app OpenAPI snapshot: backend
  `d772f81d0a118755076348534a2310f56452b6cc`, as recorded in `CONTEXT.md`.
- Local backend checkout inspected read-only:
  `506306bb0b0d1100d144ea57c54002484a0d21ff` in sibling `bookclub-api`.
- The backend checkout is newer than the app's pinned snapshot. Its source
  confirms implementation intent, not which revision/configuration is running
  in a particular deployment. Reconcile the final release before publishing.
- Release app configurations currently use the staging origin. Production
  provider configuration, contracts, regions, backup lifecycle and log retention
  remain unverified.

Backend paths below are relative to `LuizHumphries/bookclub-api` at the inspected
commit. App paths are relative to this repository.

## September 5 release reconciliation

The staging alias was verified at backend `2355bcd062a83ae36f5495b47964b8cc3b716ac8`
(deployment `dpl_3M4uPXM96ScvvpyZFpsYGKWsrQsE`, READY), and the mobile snapshot
was synchronized to that exact revision. Signup now returns an empty 202, sends
a password-setup email, and creates no mobile session. Library summaries omit
notes, which remain available in detail and club sharing. The original inventory
above retains its inspection provenance; hosted-provider configuration and retention
remain unresolved. The mobile September 5 work adds Android legal-link parity.

## Data flows

| Area | Observed evidence | Policy consequence |
| --- | --- | --- |
| Identity/credentials | Backend `infra/db/schemas/auth-schema.ts`: name, email, profile image, verification status, timestamps, password hash, sessions with IP/user-agent, recovery/verification records. `src/plugins/auth/better-auth.ts` owns credential flows. | Disclose account and security data. A hash is not a reason to omit credential processing. No social sign-in should be claimed merely because generic provider columns exist. |
| Personal library | OpenAPI and `app-ios/Bookclub/Features/Library/`, `Features/UserBook/`; backend `infra/db/schemas/user-book-schema.ts`. | Books, notes, ratings, progress, reading cycles/dates and derived statistics can identify a reader and reveal sensitive interests. |
| Club visibility | Backend `src/modules/v1/clubs/club-books.schemas.ts` and `club-books.repository.ts` expose other participating members' ID/name/image, rating, notes and tracked pages. The OpenAPI versions `listClubBookShared`. | Do not promise that all personal notes/ratings are private. The policy needs an explicit disclosure of sharing in a connected ClubBook context. Club privacy is not per-reader secrecy. |
| Polls | Backend `shared-reading-polls.presenter.ts` returns aggregates and the viewer's vote without voter membership identities; vote persistence links membership and choice. | Differentiate server-held votes from what other members see. |
| Profile avatars | `app-ios/Bookclub/Core/Avatar/AvatarPreset.swift`, `AvatarPresetPicker.swift`; the account and owned/administered clubs store one of 24 preset keys (`book-01`..`book-24`) or none (initials). User photo upload, camera and library access, crop and local thumbnail caching were removed in 2.5B; the app collects no photos. | Do not claim photo collection. The preset key is account data. No photo-library or camera permission strings exist. |
| Local storage | `AuthTokenStore.swift`, `AppSettings.swift`; Android `core/security/AndroidKeystoreCredentialStore.kt`, `core/settings/`. | Protected credentials, ordinary local preferences and cached profile art are distinct. Avoid claiming all local state is server-side collection. |
| Book search | Backend `src/modules/v1/books/books.adapter.ts` forwards the query to `https://www.googleapis.com/books/v1/volumes`. | Name Google Books and search terms. The adapter does not add the Bookclub user's name/email to that search request. |
| Remote imagery | iOS remote image URLs and Android `ui/components/BookclubBitmap.kt` image loading. | Direct remote image requests expose connection metadata to the image host even if the book-search request passes through the API. |
| Transactional email | Backend `src/plugins/email/auth-email.ts` calls Resend with destination, content and one-time link. | Identify Resend; avoid claiming passwords/recovery links never reach any third party. No marketing-email flow was established. |
| Hosting/database | Backend uses Vercel functions and PostgreSQL via `infra/db/database.ts`. Database origin is runtime configuration. | Vercel is evidenced; a specific managed database vendor and storage country are not. Do not infer Neon/Supabase or Brazil-only storage. |
| Durable jobs | Backend `src/plugins/inngest/inngest.ts` and `inngest.functions.ts` dispatch events and run scheduled work. Step results may be retained by the job service. | Disclose Inngest independently of push activation. Verify which identifiers/content/step results reach the hosted service and its actual retention. |
| Android push | `app-android/app/build.gradle.kts` includes Firebase Messaging and conditionally applies local Google Services configuration. `feature/push/services/PushInstallationSynchronizer.kt` sends a protected Firebase installation ID only after explicit consent and notification delivery checks; `POST_NOTIFICATIONS` is declared. | Firebase receives installation metadata required by the SDK, and the API associates the protected installation ID with the signed-in account. Inspect the final configured build and Firebase settings for provider retention and diagnostics. |
| Logging | Backend `src/build-app.ts` serializes route templates and sanitized errors. Auth logger maps fixed events. Auth sessions separately have IP and user-agent fields. | No blanket “we store no IPs/logs.” Provider edge logs and retention are not determined by application log redaction. |
| Billing/analytics | No StoreKit/Play Billing/RevenueCat purchase integration found in the inspected native dependencies, nor advertising/analytics SDKs in those dependency declarations. | Payments remain future plans. Native dependency inspection alone cannot certify absence of all server/host analytics. Re-audit before each release. |

## Community rating and community notes

Added 2026-10-06 from the merged API (`bookclub-api` `docs/architecture/privacy-data-inventory.md`
and `src/modules/legal/privacy.content.ts`, `dev` at `69902a7`), iOS
(`app-ios/Bookclub/Features/CommunityNotes/`, `Features/Search/`, `AppSettings.swift`) and Android
(`feature/communitynotes/CommunityNotesSection.kt`, `core/product/communitynotes/`). Source reading only; no
deployed-environment test.

| Data | Observed behavior | Policy consequence |
| --- | --- | --- |
| Community rating | `UserBook.rating` is 0.5 to 5 in 0.5 steps. The API returns only `{average, count}` per local Book (edition), computed live, from one voter up. No per-user data or voter list. Excludes null ratings, Account-Suspended users and UserBooks under Content Restriction. Not stored in the provider search cache. Apps show it as a "Bookclub" element, "1 voter"/"12 voters", hidden when absent. | Do not say ratings are private: a rating is also shown with name to active Members through the ClubBook shared view. State the average is anonymous and shown from one voter, so a single voter's rating is the average. |
| Community notes | An annotation with `shared_with_community` (default false; allowed only for All clubs or Per club, never Private; cleared when it becomes private). Readers get `{noteId, text, restricted, createdAt, updatedAt}` with an opaque `noteId` that is not the annotation ID; no author, profile or Club. Apps show "Notes from readers" for books the API already stores, and a "Share with community" switch on the note. | Disclose that shared text is visible to authenticated readers of the book without identification, may be copied, and is withdrawn by switch off, going private, or deleting the annotation, UserBook or account. Text is user-generated content: keep it out of "no sensitive data" claims. |
| Restricted authors | A note whose author is suspended or whose UserBook is restricted stays listed with `text: null`, `restricted: true`; apps show a neutral placeholder. A restricted UserBook's rating leaves the average. | Operators can resolve the author; readers cannot. |
| Report path | Apps send a Safety Report with target `community_note` (`bookId`, `noteId`) from the note. The server stores the text and annotation ID as evidence and the author's UserBook and User IDs as operator-only columns. Evidence is kept for the report's limited period and is not erased when the note or account is deleted. | Disclose reporter-to-author anonymity and operator visibility. Report retention period is not defined here: see open questions. |
| Retention | Deleting the annotation, UserBook or account removes the note and rating from the next read. There is no aggregate copy to purge. | Matches the account-deletion draft; no new erasure promise beyond this. |

Open facts: the Safety Report evidence retention period, whether Community Note
text counts as a separate "user content" category in the operator's LGPD
assessment, and the production behavior (this was read from source, not run).

## Deletion and retention

The iOS `Features/Account/AccountTabView.swift` (sheet in `Components/DeleteAccountSheet.swift`) and `Features/Account/AccountTabViewModel.swift` expose deletion with
the current password. The API defines `deleteAccount`; backend
`src/modules/v1/auth/account-deletion.repository.ts` checks Club ownership before
Better Auth deletion. `infra/migrations/0006_account_lifecycle_deletion.sql`
removes non-owner memberships on user deletion; schema foreign keys cascade
associated account/library/reading/membership records. Votes cascade with their
membership. These are code observations, not a freshly executed deletion test.

Important limits:

- A Club owner must transfer ownership or delete the Club before the automatic
  deletion flow succeeds. Provide support for unresolved requests; do not describe
  the restriction as removal of LGPD rights.
- Clubs and collective metadata can survive a transfer. Do not promise erasure of
  the entire Club and other members' data when one account is deleted.
- Verification records lack a direct user foreign key in the inspected auth
  schema. Confirm provider cleanup rather than claiming every token record is
  immediately removed by the account cascade.
- The idempotency replay window is three days, but
  `src/shared/helpers/db/idempotency.repository.ts` shows command-related cleanup;
  this is not proof of a global maximum storage lifetime for every expired row.
- `pruneStalePushInstallations` removes installations after 30 days without
  registration or when their session is no longer valid. The scheduled function's
  comment mentions sessions, but the actual query deletes installation rows;
  do not misstate this as a general session-deletion policy. Job deployment and
  successful execution also require verification.
- Auth-token expiration is not the same as deletion. Backup expiry, provider
  logs, email contents/events, durable-job history, support records, restore
  procedures and lawful retention exceptions are not established here.
- Do not add a generic “30-day deletion” promise to the public policy based on
  the push-installation cleanup constant.

## Before completing store data forms

Review name, email, user identifiers, user content, reading and club
activity, searches, technical/security data and any configured device/SDK
identifiers under each store's definitions. Determine linkage, purposes, optional
versus required data and sharing exemptions separately; the two forms do not use
identical taxonomies. Do not mark “no data collected.”

Community rating and notes add no new SDK, device identifier or collection
purpose, so the privacy manifest needs no change. The store forms below must
still cover them under the user-content and reading-activity categories: see
the community checklist in [README.md](README.md#community-data-store-form-checklist).

Apple's `Resources/PrivacyInfo.xcprivacy` currently records UserDefaults reason
`CA92.1` and tracking false. It does not substitute for App Privacy disclosures or
prove the absence of collection by the service. Reconcile all disclosures with
the exact build and backend before submitting.

No native views, navigation, privacy manifests, store declarations or backend
behavior were changed as part of preparing this inventory and these drafts.
