# Store privacy answer sheet — Bookclub

Prepared 2026-09-05 from the checked-in iOS/Android clients, the pinned OpenAPI
snapshot, and `docs/legal/data-inventory.md`. This is a submission worksheet,
not a store-form submission. It describes the app revision examined here; verify
the exact archive/AAB and the deployed backend before submitting.

Apple's definitions and disclosure rules are in [App Privacy Details](https://developer.apple.com/app-store/app-privacy-details/).
Google's current categories, sharing exceptions, optional/required rule, and
SDK responsibility are in [Data safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en).

## Evidence boundary

- The iOS privacy manifest declares `UserDefaults` reason `CA92.1` and
  `NSPrivacyTracking=false` in
  [`PrivacyInfo.xcprivacy`](../../app-ios/Bookclub/Resources/PrivacyInfo.xcprivacy).
  That manifest does not replace App Store Connect's App Privacy answers.
- The client uses the pinned API at `https://bookclub-api-staging.vercel.app` in
  the checked-in release configurations. Production origin, provider contracts,
  provider retention, edge-log retention, database vendor/region, backups, and
  durable-job retention are not established by this repository.
- The Android client compiles Firebase Messaging, but
  [`PushTokenSynchronizer.kt`](../../app-android/app/src/main/java/com/bookclub/app/core/push/PushTokenSynchronizer.kt)
  only stores a token in Android Keystore and returns
  `ProductActivationDeferred`; it does not upload the token through the pinned
  OpenAPI contract. A release with `google-services.json` can still activate
  Firebase SDK behavior, so the final AAB must be audited.
- No advertising, analytics, crash-reporting, StoreKit, or Play Billing SDK was
  found in the inspected native dependency declarations. This is evidence for
  the inspected revision, not a substitute for an archive/AAB dependency audit.

## Apple App Store Connect — suggested answers

Proposed answer: **Data Used to Track You: No**, subject to confirming hosted-provider practices. The app has no observed advertising,
cross-app retargeting, or data-broker use. Set **Linked to You: Yes** for stored account/content/activity
rows below; assess search and technical rows separately: account and feature data are associated with the authenticated
account, and Apple treats personal information as linked unless it is
de-identified before collection.

| Apple data type | Select? | Suggested purposes | Evidence and submission note |
| --- | --- | --- | --- |
| **Name** | Yes | App Functionality | Signup/session responses and account update accept a display name (`contracts/bookclub-api-v1.openapi.json`, `app-ios/Bookclub/AccountTabView.swift`). |
| **Email Address** | Yes | App Functionality | Email/password account, verification, recovery, and transactional email (`contracts/bookclub-api-v1.openapi.json`; `docs/legal/data-inventory.md`). |
| **User ID** | Yes | App Functionality | Authenticated account/session and account-owned library, readings, clubs, memberships, and invitations. |
| **Photos or Videos** | Yes | App Functionality | The profile flow uses `PhotosPicker`; the selected image is normalized and sent as the profile image, with a local thumbnail cache. It is user-controlled, but still disclose it. |
| **Other User Content** | Yes | App Functionality | User book notes and club-provided text/content are stored and, for connected club books, can be visible to authorized members. Do not describe these notes as always private. |
| **Search History** | Conditional — resolve retention/linkage | App Functionality | Queries reach the API and Google Books. Apple excludes processing confined to servicing the real-time request; confirm provider/edge retention before selecting. Google Books receives the query without the Bookclub name/email, so do not infer account linkage there. |
| **Other Usage Data** | Yes | App Functionality | Stored reading progress, reading status/history, ratings, club membership/activity, invitations, and votes are core features. Do not select Analytics unless a separate analytics implementation is enabled. |
| **Other Data Types / Other Diagnostic Data** | Conditional — classify actual purpose | App Functionality | Session IP/user-agent used for security are not automatically technical diagnostics. Use Other Diagnostic Data only for data measuring technical diagnostics; otherwise evaluate Other Data Types and identifier categories. Confirm retained fields and purpose in the deployed configuration. |

Do not select phone number, physical/coarse/precise location, contacts, health,
financial or purchase history, audio, browsing history, advertising data, crash
data, performance data, or device ID based on the inspected implementation. Do
not select **Device ID** merely because Android has an FCM scaffold; this Apple
answer concerns the iOS artifact and its actual SDKs.

For the Apple purpose taxonomy, account, content, search, and reading rows use
**App Functionality**. There is no evidence for Third-Party Advertising,
Developer's Advertising or Marketing, or Analytics. Profile data could be
described as Product Personalization only if the final product uses it to
customize what the user sees; the current evidence supports App Functionality
alone.

## Google Play Data safety — suggested answers

For each row marked **required**, choose “Data collection is required.” For
profile photos and user-written content, choose “Users can choose whether this
data is collected.” Choose **Collected** for first-party app/server handling.
Under Google's definition, transfers to a service provider processing data on
the developer's instructions are not “sharing”; a transfer to Google Books is
not automatically a service-provider transfer and should be disclosed as
sharing. Google's form is global for the package and includes third-party SDK
behavior in the distributed versions.

| Google Play data type | Collected? | Shared? | Required/optional | Purposes | Evidence and note |
| --- | --- | --- | --- | --- | --- |
| **Personal info — Name** | Yes | No, if only first party/service providers | Required | App functionality; Account management | Required account field. Vercel/database/email processors are service-provider candidates, but confirm contracts. |
| **Personal info — Email address** | Yes | No, if Resend is only a service provider | Required | App functionality; Account management | Account, verification, recovery, and transactional email. |
| **Personal info — User IDs** | Yes | No, if infrastructure is only service-provider processing | Required | App functionality; Account management; Fraud prevention, security, and compliance | Opaque account/session/membership identifiers associate data and authorize access. |
| **Photos and videos — Photos** | Yes | No for service-provider processing; user-initiated club display may use Google's exception | Optional | App functionality | Profile image upload and club display. Confirm the final disclosure and whether any other image host receives it. |
| **Other user-generated content** | Yes | No for service-provider processing; user-initiated club sharing may use Google's exception | Optional | App functionality | Notes and other user-authored club/book content. |
| **App activity — In-app search history** | Yes | **Yes — Google Books receives the search query** | Optional — manually chosen search | App functionality | The API forwards book-search terms to `www.googleapis.com/books/v1/volumes`. |
| **App activity — Other actions** | Yes | No for service-provider processing | Required | App functionality | Reading progress/status, ratings, club activity, invitations, and votes are persisted feature state. Use this row rather than Analytics for feature state that is not collected to measure behavior. |
| **App info and performance — Diagnostics** | Conditional — resolve before submit | Conditional | Required only if enabled/retained | Fraud prevention, security, and compliance; possibly Analytics only if actually used for measurement | Server sessions/logs contain technical/security data, but Google’s Diagnostics category is app-performance oriented. Confirm what the final Android app/backend retain and whether a diagnostics SDK is present. |
| **Device or other IDs** | Conditional — resolve from final AAB | Conditional | Usually optional if only notification-related | App functionality | The deferred Bookclub token-upload path alone is not evidence for selecting or excluding this type. Select if Firebase or another enabled SDK transmits a Firebase installation ID/device identifier in the distributed AAB. |

Do not select location, contacts, phone number, financial data, health/fitness,
messages, installed apps, web browsing history, crash logs, user payment info,
purchase history, advertising/marketing, or analytics without new artifact or
backend evidence. The user's local profile thumbnail and Keystore credentials
are on-device-only processing when they are not sent off-device; Google's and
Apple's rules exclude such local-only processing from collection disclosure.

For Google Play's security questions, the intended answer is **Yes, data is
encrypted in transit** for the HTTPS release API and remote services, but verify
that every user-data path in the final AAB and configured backend uses encrypted
transport. Account deletion is implemented in-app; answer **Yes** to the data
deletion request question only after the public deletion/support path and the
provider/backups treatment are operationally confirmed. Do not promise a fixed
retention period from the source inventory.

## Facts that block an accurate final submission

Resolve these against the exact distributed artifacts and deployment:

1. **Android Firebase activation:** whether the release AAB contains an active
   `google-services.json`, initializes Firebase Messaging, and transmits a
   Firebase installation/device identifier. This determines the Device or other
   IDs row and any SDK disclosures.
2. **Backend/provider classification:** identify the actual database, email,
   image, hosting/edge-log, and Inngest providers and confirm that each acts only
   as a service provider on the developer's instructions. This determines Google
   “Shared” answers and whether Apple partner collection needs inclusion.
3. **Technical-data retention:** confirm whether IP, user-agent, request/error
   events, email events, and durable-job records are retained, for what purpose,
   and for how long. This determines the conditional diagnostic/security rows and
   must be consistent with the published privacy policy.
4. **Audience/age treatment:** decide the actual target audience and whether any
   child-directed or age-specific handling exists before completing the store
   audience questions. The inspected client does not demonstrate age
   verification.
5. **Exact artifact parity:** repeat dependency and network/SDK review on the
   final iOS archive and Android AAB after release configuration is applied.

Do not submit “no data collected.” The exact current code clearly transmits and
stores account and feature data.

## Local evidence map

- [`docs/legal/data-inventory.md`](../legal/data-inventory.md) — inspected data
  flows, deletion limits, Android Firebase scaffold, and provider uncertainty.
- [`docs/legal/privacy-policy.pt-BR.md`](../legal/privacy-policy.pt-BR.md) —
  user-facing categories, club visibility, providers and explicit pending facts.
- [`contracts/bookclub-api-v1.openapi.json`](../../contracts/bookclub-api-v1.openapi.json) —
  account, image, book-search, reading, club, invitation, and deletion operations.
- [`app-ios/Bookclub/Resources/PrivacyInfo.xcprivacy`](../../app-ios/Bookclub/Resources/PrivacyInfo.xcprivacy) —
  iOS privacy-manifest declarations.
- [`app-android/README.md`](../../app-android/README.md) and
  [`PushTokenSynchronizer.kt`](../../app-android/app/src/main/java/com/bookclub/app/core/push/PushTokenSynchronizer.kt) —
  Firebase build activation and deferred token synchronization.

The store forms remain the developer's responsibility: [Apple App Privacy
reference](https://developer.apple.com/help/app-store-connect/reference/app-privacy/)
and [Google Play Data safety guidance](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en).
