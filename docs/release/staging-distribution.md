# Staging distribution

This runbook publishes the private staging applications to friends without publishing either app
to the public stores. The staging applications use these permanent identifiers:

- iOS: `com.bookclub.app.staging`
- Android: `com.bookclub.app.staging`
- API and auth-link origin: `https://bookclub-api-staging.vercel.app`

The iOS app requires iOS 17 or newer. The Android app requires Android 8.0 / API 26 or newer.

## Current execution status

See [the September 4 execution log](2026-09-04-ios-execution.md). Build `0.1.0 (1)` is
already Approved in TestFlight and belongs to the existing external `Friends` group. The local
project now uses build `2`; reuse the existing store record/group. Privacy/Terms/support access
is implemented but the public values in `app-ios/Config/Legal.xcconfig` remain unconfigured.
Finish publication and backend UGC safeguards before distributing the next build. The
September 5 instruction now includes Android. See the [September 5 execution record](2026-09-05-execution.md)
for the contract adaptation, legal-page validation, permanent upload key, and Play verification status.

## What the repository already guarantees

- Xcode's **Archive** action uses the `Staging` configuration, Apple Distribution signing, and the
  `Bookclub Staging App Store` provisioning profile.
- The iOS privacy manifest declares app-private `UserDefaults` access with Apple's `CA92.1`
  required reason.
- The iOS app declares that its current Apple-platform HTTPS and Keychain use is exempt from
  export-documentation upload requirements.
- The live Apple association file includes `NVK6CA65GX.com.bookclub.app.staging`.
- Android staging inherits the optimized and shrunk release configuration, keeps the staging
  package suffix, and refuses to package an APK or AAB without a permanent upload key.
- Signing files and Apple/App Store Connect private keys are ignored by Git.

Do not distribute either platform's `Release` configuration yet. Production origin, signing, and
store records remain deliberately undecided.

## Known limitations for this test round

- Do not ask friends to test push notifications yet. Native notification preferences and token registration remain inactive, and Android's staging
  Firebase configuration is intentionally not
  committed. Adding a local `google-services.json` alone would not complete the end-to-end feature.
- Android HTTPS links will not be verified App Links until the Play app-signing fingerprint is
  published in the staging server's `assetlinks.json`; follow section E after the first Play setup.

## Information only the account owner can supply

Prepare these before beginning:

- Apple Developer and App Store Connect access for team `NVK6CA65GX`.
- Google Play Console developer access.
- A public privacy-policy URL covering the staging service's real data practices.
- A feedback/support email.
- A dedicated staging review account whose credentials can be entered in each store portal. Never
  commit or paste those credentials into an issue, build log, or this document.
- The friends' Apple/Google account email addresses, unless using a TestFlight public link.

## Shortest path from here

Do these in order; the detailed instructions are in the matching sections below.

1. Publish the privacy-policy URL and external account-deletion request URL, choose the feedback
   email, and create the dedicated staging review account.
2. In App Store Connect, create or confirm the `Bookclub Staging` record, increase the iOS build
   number, archive and upload, complete App Privacy/TestFlight information, then submit an external
   `Friends` group for review.
3. In Play Console, create `Bookclub Staging` and enroll it in Play App Signing. Generate the
   permanent upload key outside this repository, increase `versionCode`, build `app-staging.aab`,
   and roll it out to Internal testing.
4. Configure the backend's paired `ANDROID_APP_PACKAGE` and
   `ANDROID_APP_SHA256_CERT_FINGERPRINTS` values with Play's **app-signing** fingerprint, deploy
   the backend, and verify App Links from the Play-installed app. Do not use a placeholder or the
   upload-key fingerprint.
5. Complete the two-account, two-platform smoke test before sending either invitation broadly.

## Publish the required policy pages first

The [privacy publication package](../legal/README.md) contains Brazilian Portuguese drafts,
source-code evidence, and the exact store fields. Those drafts are **not published** and still need
the operator/contact, production retention/provider settings, and audience decisions recorded in
that package. Backend source inspection does not establish deployed configuration. Before opening
either store record:

1. Publish a public HTTPS privacy-policy page that names Bookclub/developer contact information and
   accurately explains collected data, purposes, sharing/providers, retention, security, and how a
   user can request deletion.
2. Publish a separate, functional HTTPS account-deletion page. It must name Bookclub, explain how
   to request account deletion without reinstalling the app, identify the data deleted or retained,
   and state any retention period.
3. Test both URLs in a signed-out browser window, then use the exact privacy-policy URL in both
   stores and the exact deletion URL in Play Console.

Google's [account-deletion requirements](https://support.google.com/googleplay/android-developer/answer/13327111)
describe the external resource. The final wording is a product/legal decision and must match what
the staging backend actually does.

## iOS: TestFlight external testing

Friends who are not App Store Connect users are **external testers**. The first external build goes
through TestFlight App Review. Each approved build is usable for up to 90 days.

### A. One-time App Store Connect setup

1. Sign in to [App Store Connect](https://appstoreconnect.apple.com/).
2. Accept any pending agreements as the Account Holder. This is a legal action and must be done by
   the account owner.
3. Open **Apps**. If a staging record does not exist, choose **+ > New App** and use:
   - Platform: iOS
   - Name: `Bookclub Staging`
   - Primary language: the language used for the store record
   - Bundle ID: `com.bookclub.app.staging`
   - SKU: a stable internal value such as `bookclub-ios-staging`
4. Add the public privacy-policy URL and the support/feedback contact.
5. Complete App Privacy truthfully. Known app-visible categories to review include name, email,
   user ID, optional profile image, reading progress, ratings, notes, clubs, and invitations. Also
   confirm backend logging, retention, and email-provider behavior before submitting; the mobile
   repository cannot determine those server-side practices.

Apple's [App Privacy guidance](https://developer.apple.com/help/app-store-connect/manage-app-information/manage-app-privacy/)
requires the answers to include both the app and its integrated partners.

### B. Prepare each iOS build

1. Pull the exact commit to distribute and make sure the worktree contains no unintended changes.
2. In `app-ios/Bookclub.xcodeproj`, select the `Bookclub` scheme.
3. Open the Bookclub target's **General** tab and set:
   - Version to the intended user-facing version, currently `0.1.0`.
   - Build to a number never uploaded for that version. Build `1` was already uploaded; use `2` or the next number not consumed in App Store Connect.
4. Run the staging checks from `app-ios/`:

   ```sh
   xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
     -configuration Staging -sdk iphonesimulator \
     -destination 'generic/platform=iOS Simulator' \
     CODE_SIGNING_ALLOWED=NO build

   xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
     -configuration Staging -sdk iphonesimulator \
     -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
   ```

5. Select **Any iOS Device (arm64)**, then choose **Product > Archive**. The checked-in scheme now
   archives `Staging`, not `Release`. If macOS asks whether `codesign` may use the Apple
   Distribution private key, enter the Mac login password yourself and choose **Allow**.
6. In Organizer, verify the archive shows:
   - Bundle ID: `com.bookclub.app.staging`
   - Team: `NVK6CA65GX`
   - The intended version and build number
7. Choose **Distribute App > App Store Connect > Upload**. Do not use Ad Hoc or Development
   distribution for TestFlight.

The app currently uses only Apple-provided HTTPS through `URLSession` and Keychain cryptography,
so `ITSAppUsesNonExemptEncryption` is `false`. Re-audit that declaration before upload if a future
dependency adds its own cryptography. See Apple's
[export-compliance guidance](https://developer.apple.com/documentation/security/complying-with-encryption-export-regulations).

### C. Configure TestFlight and invite friends

1. Wait for App Store Connect to finish processing the uploaded build.
2. Open the app's **TestFlight** tab and supply:
   - Beta description
   - Feedback email
   - `What to Test`
   - Review contact name, email, and phone
   - Review notes
   - The dedicated staging review account, because most functionality requires sign-in
3. Create an internal group if App Store Connect requires one before allowing external groups. Do
   not grant friends App Store Connect access merely to avoid external review.
4. Create an external group such as `Friends` and add the processed build.
5. Submit the build for TestFlight App Review.
6. After approval, add testers by email or enable a public link with an appropriate tester limit.
7. Send friends these instructions:
   - Install Apple's TestFlight app.
   - Open the invitation using the invited Apple Account.
   - Install `Bookclub Staging`.
   - Report feedback through TestFlight or the supplied feedback channel.

Useful `What to Test` text:

```text
Please test account creation, email verification and password reset; book search and personal
library flows; reading progress, notes and ratings; and creating, inviting, joining and managing a
private club. This build uses staging data. Please include the screen, action and approximate time
when reporting a problem, but never include passwords or invitation/authentication tokens.
```

Apple documents the complete flow in its
[external TestFlight tester guide](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers).

## Android: Google Play internal testing

Use **Internal testing** for the fastest private test with up to 100 friends. Testing
`com.bookclub.app.staging` does not launch the separate future `com.bookclub.app` Play record.

### A. One-time Play Console setup

1. Create and verify a [Play Console developer account](https://support.google.com/googleplay/android-developer/answer/6112435)
   if one does not already exist. Account agreements, identity verification, the registration fee,
   and physical-device verification are account-owner steps.
2. In Play Console choose **Create app** and use:
   - App name: `Bookclub Staging`
   - Default language: the store record's language
   - App or game: App
   - Free or paid: Free
3. Enroll in Play App Signing. Google will hold the app-signing key used on testers' installed APKs;
   the repository build will use a separate upload key to authenticate AAB uploads.

### B. Create and protect the upload key

Do this once. Keep the keystore outside the repository and back it up securely. Losing the upload
key requires a Play Console reset; losing its password can also block uploads.

1. Choose a protected location outside the repository, for example:

   ```text
   /Users/lgfrota/Library/Application Support/Bookclub/signing/bookclub-staging-upload.jks
   ```

2. If the shell cannot locate Java, point it at Android Studio's bundled runtime first:

   ```sh
   export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
   ```

3. Create the parent directory and generate the key. `keytool` prompts for passwords, so they do
   not enter shell history:

   ```sh
   mkdir -p "/Users/lgfrota/Library/Application Support/Bookclub/signing"

   keytool -genkeypair -v \
     -keystore "/Users/lgfrota/Library/Application Support/Bookclub/signing/bookclub-staging-upload.jks" \
     -alias bookclub-staging-upload \
     -keyalg RSA -keysize 4096 -validity 10000
   ```

4. Store the keystore password, key password, and alias in a password manager. Keep an encrypted
   backup of the keystore in a second trusted location.
5. In the terminal session used to build, configure the non-secret path and alias:

   ```sh
   export BOOKCLUB_ANDROID_UPLOAD_STORE_FILE="/Users/lgfrota/Library/Application Support/Bookclub/signing/bookclub-staging-upload.jks"
   export BOOKCLUB_ANDROID_UPLOAD_KEY_ALIAS="bookclub-staging-upload"
   ```

6. Read the secrets without putting them in shell history. These commands use zsh:

   ```sh
   read -s "BOOKCLUB_ANDROID_UPLOAD_STORE_PASSWORD?Keystore password: "
   echo
   export BOOKCLUB_ANDROID_UPLOAD_STORE_PASSWORD

   read -s "BOOKCLUB_ANDROID_UPLOAD_KEY_PASSWORD?Key password: "
   echo
   export BOOKCLUB_ANDROID_UPLOAD_KEY_PASSWORD
   ```

The Gradle build intentionally refuses to package staging when any variable is absent, the path is
relative, the file does not exist, or the keystore is inside this repository. Google documents the
upload-key/app-signing-key split in [Sign your app](https://developer.android.com/studio/publish/app-signing).

### C. Build each Android staging release

1. In `app-android/app/build.gradle.kts`, increase `versionCode` to a value never uploaded for this
   package. Update `versionName` when the user-visible version changes.
2. If the shell cannot locate Java, use Android Studio's bundled runtime:

   ```sh
   export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
   ```

3. From `app-android/`, run:

   ```sh
   ./gradlew --no-daemon lintDebug lintStaging testDebugUnitTest \
     validateDebugScreenshotTest assembleDebug bundleStaging
   ```

4. Confirm the signed bundle exists at:

   ```text
   app/build/outputs/bundle/staging/app-staging.aab
   ```

5. Run `./gradlew signingReport` and confirm the staging variant says `stagingUpload`, not `debug`.
   The fingerprint shown here belongs to the upload key; do not use it as the sole fingerprint for
   Play-installed App Links.

### D. Upload to Internal testing

1. In Play Console open **Test and release > Testing > Internal testing**.
2. Create an email list containing the Google Accounts used on the testers' phones.
3. Create a release and upload `app-staging.aab`.
4. Resolve every Play validation error, add release notes, then roll out the internal release.
5. Copy the opt-in URL. The app is not discoverable through Play search before an open or
   production release, so every friend needs this URL.
6. Ask each friend to open the URL with the allowlisted Google Account, opt in, and install from
   Google Play.

Google documents tester lists, limits, and track behavior in its
[testing-track guide](https://support.google.com/googleplay/android-developer/answer/9845334).

### E. Publish and verify Android App Links

The Android manifest is ready. The backend intentionally returns 404 for
`/.well-known/assetlinks.json` until both `ANDROID_APP_PACKAGE` and
`ANDROID_APP_SHA256_CERT_FINGERPRINTS` are configured; no placeholder fingerprint should be
deployed.

1. In Play Console open **Setup > App integrity** or the **Deep links** page.
2. Copy the SHA-256 fingerprint for the **App signing key certificate**, not the upload key.
3. In the backend runtime environment, set the paired values (the API generates the endpoint
   response):

   ```text
   ANDROID_APP_PACKAGE=com.bookclub.app.staging
   ANDROID_APP_SHA256_CERT_FINGERPRINTS=AA:BB:CC:DD:...:11
   ```

   Replace the example with the complete uppercase colon-separated SHA-256 fingerprint from the
   **Play app-signing key certificate**. Never use a placeholder, upload-key fingerprint, or a
   value from an untrusted build.
4. Verify `https://bookclub-api-staging.vercel.app/.well-known/assetlinks.json` returns status 200,
   `application/json`, and no redirect after the paired config is deployed. Before then, 404 is
   the expected safe response.
5. After installing the Play build, verify from a connected device:

   ```sh
   adb shell pm verify-app-links --re-verify com.bookclub.app.staging
   adb shell pm get-app-links com.bookclub.app.staging
   adb shell am start -W -a android.intent.action.VIEW \
     -d "https://bookclub-api-staging.vercel.app/auth/verify-email"
   ```

Google requires the certificate that signs the installed release; with Play App Signing that is
the Play app-signing fingerprint. See [Troubleshoot App Links](https://developer.android.com/training/app-links/troubleshoot).

### F. Complete Play declarations

Internal testing can begin before every public-listing asset is ready, but complete any dashboard
task Play requires for the selected track. Before Closed or production testing, expect at least:

- App access instructions and the dedicated staging review account.
- Ads declaration.
- Content rating.
- Target audience and content.
- Data Safety answers covering app, backend, email provider, and Firebase behavior.
- Public privacy-policy URL.
- An external account-deletion URL. The app has in-app deletion, but Google also requires a web
  resource where users can request account and associated-data deletion.
- Store-listing text, icon, feature graphic, and screenshots.

Do not claim that the app collects no data. Known server-bound data includes account name/email,
user ID, optional profile image, reading records/progress, ratings, notes, clubs, memberships, and
invitations. Confirm backend logs, retention, and providers before finalizing either store's form.

## Final smoke test before inviting everyone

Use two fresh accounts and at least one real device per platform:

1. Create and verify both accounts.
2. Sign out, sign in, kill the app, and confirm session restoration.
3. Request a password reset and confirm the HTTPS link opens the installed app.
4. Search for and add a book; record progress, a rating, and a note.
5. Create a club with account A and invite account B using an HTTPS invitation link.
6. Join, add/import a club book, record club reading progress, and exercise one membership action.
7. Confirm no bearer, verification, password-reset, or invitation token appears in logs or
   screenshots.
8. Record the exact iOS build number, Android version code, git commit, and test date shared with
   the testers.

## Secrets that never belong in this repository

- Apple `.p8` API keys, `.p12` certificates, and provisioning profiles.
- Android upload/app-signing keystores and passwords.
- App Store or Play review-account passwords.
- Bearer, verification, password-reset, invitation, or FCM registration tokens.
- Firebase service accounts and `google-services.json`.
