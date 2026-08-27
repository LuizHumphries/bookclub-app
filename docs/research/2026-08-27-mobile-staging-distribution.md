# Mobile staging distribution to friends

- Research date: 2026-08-27
- Scope: iOS TestFlight and Google Play testing tracks
- Sources: Apple and Google first-party documentation only

## Recommendation

Use **TestFlight external testing** for iPhone friends. They are external testers, not members of
the App Store Connect team.

For Android, use **Google Play internal testing** for the fastest small pilot (up to 100 friends).
Use **closed testing from the start** instead when the Play developer account is a personal account
created after 2023-11-13 and this test should count toward production access: Google requires at
least 12 closed testers to remain opted in continuously for 14 days before that account can apply
for production access. Internal testing does not satisfy that gate. [Google: app testing
requirements for new personal accounts](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)

| | iOS | Android internal | Android closed |
| --- | --- | --- | --- |
| Recommended use | Friends outside the developer team | Fast pilot with up to 100 friends | Larger controlled test or production-access gate |
| Tester access | Email invite or public TestFlight link | Google-account email list and opt-in URL | Email lists or Google Groups and opt-in URL |
| Publicly searchable | No | No; share the URL | Do not rely on search before open/production; share the URL |
| Initial review | First external build gets full TestFlight App Review | Usually fast, but a first fully configured release can require review | Goes through the Play publishing/review flow |
| Build lifetime | 90 days | Until replaced or the track is paused | Until replaced or the track is paused |

Apple documents the TestFlight limits and review behavior in its [TestFlight overview](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview)
and [external tester guide](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers).
Google documents track behavior, tester access, and discoverability in its [testing-track guide](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en).

## 1. iPhone friends: TestFlight external testing

### Account and build prerequisites

1. Maintain an active Apple Developer Program membership. TestFlight distribution is a paid-program
   benefit; the membership is USD 99 per year. [Apple: program membership](https://developer.apple.com/programs/)
2. Create the app record in App Store Connect before uploading a build. The selected bundle ID must
   match the build, and the Account Holder must have accepted the current agreements. [Apple: add a
   new app](https://developer.apple.com/help/app-store-connect/create-an-app-record/add-a-new-app)
3. Archive and upload a signed build. As of 2026-04-28, App Store Connect uploads must be built with
   Xcode 26 or later and the iOS 26 SDK or later. [Apple: current SDK minimum](https://developer.apple.com/news/upcoming-requirements/?id=02032026a)
4. Wait for App Store Connect processing, then resolve any `Missing Compliance` state by answering
   the encryption/export-compliance questions or attaching required documentation. [Apple: upload
   builds](https://developer.apple.com/help/app-store-connect/manage-builds/upload-builds) and [beta
   export compliance](https://developer.apple.com/help/app-store-connect/test-a-beta-version/provide-export-compliance-information-for-beta-builds/)

### TestFlight setup and invitation

1. In the TestFlight tab, provide the beta description, feedback email, and `What to Test` notes.
   For external review, also provide review contact details, notes, and a non-expiring demo account
   when sign-in is required. [Apple: test information](https://developer.apple.com/help/app-store-connect/test-a-beta-version/provide-test-information/)
   and [TestFlight review information](https://developer.apple.com/help/glossary/testflight-test-information/)
2. Create an internal testing group first; Apple currently requires one before an external group can
   be created. Friends should still be invited to the external group rather than being granted App
   Store Connect access. [Apple: external testers](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers)
3. Create the external group, add the build, and submit it to TestFlight App Review. The first build
   submitted for external testing receives a full review; later builds of the same version might not,
   but approval is not guaranteed. [Apple: external testers](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers)
4. After approval, invite friends by email or create a public link. They install Apple's TestFlight
   app and accept the invitation. Apple supports up to 10,000 external testers per app. [Apple:
   external testers](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers)
5. Upload another build before the current one expires: each TestFlight build is testable for up to
   90 days. [Apple: TestFlight overview](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview)

This does not publish the app to the public App Store. It creates a beta-only installation path
through TestFlight. [Apple: TestFlight overview](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview)

### Repo-specific submission blocker: declare `UserDefaults`

At audit time, the app read and wrote `UserDefaults.standard` in `Bookclub/AppSettings.swift` for
the reader's language and theme while its bundled `Bookclub/Resources/PrivacyInfo.xcprivacy` left
`NSPrivacyAccessedAPITypes` as an empty array. The implementation work following this research adds
the required declaration described below.

Apple categorizes `UserDefaults` as a required-reason API and has rejected App Store Connect uploads
that use a required-reason API without an approved reason since 2024-05-01. Apple also documents an
empty `NSPrivacyAccessedAPITypes` array as invalid: it should either contain valid dictionaries or be
removed when no required-reason API is used. [Apple: describing required-reason API use](https://developer.apple.com/documentation/bundleresources/describing-use-of-required-reason-api)
and [TN3181: invalid privacy manifests](https://developer.apple.com/documentation/technotes/tn3181-debugging-invalid-privacy-manifest)

For the code currently shipped here, Apple's approved reason **`CA92.1`** is the exact match: it is
for reading and writing defaults accessible only to the app itself. Before uploading to TestFlight,
the existing array should therefore contain this dictionary:

```xml
<key>NSPrivacyAccessedAPITypes</key>
<array>
	<dict>
		<key>NSPrivacyAccessedAPIType</key>
		<string>NSPrivacyAccessedAPICategoryUserDefaults</string>
		<key>NSPrivacyAccessedAPITypeReasons</key>
		<array>
			<string>CA92.1</string>
		</array>
	</dict>
</array>
```

Apple's other approved `UserDefaults` reasons do not match the current app code:

- `1C8F.1` is for defaults shared only among members of the same App Group.
- `C56D.1` is restricted to qualifying third-party SDK wrappers.
- `AC6B.1` is for managed configuration or feedback exchanged through MDM.

These reason definitions come from Apple's [`NSPrivacyAccessedAPIType` reference](https://developer.apple.com/documentation/bundleresources/app-privacy-configuration/nsprivacyaccessedapitypes/nsprivacyaccessedapitype),
and [TN3183](https://developer.apple.com/documentation/technotes/tn3183-adding-required-reason-api-entries-to-your-privacy-manifest)
documents the dictionary structure. This finding covers the required-reason entry only; it does not
by itself validate the separate collected-data declarations for the whole app and its dependencies.

## 2. Android friends: Google Play testing

### Account and artifact prerequisites

1. Create and verify a Play Console developer account if one does not already exist. Registration
   requires age 18+, accepting the distribution agreement, identity/contact verification, and a
   one-time USD 25 fee. New personal accounts also have a physical Android-device verification task.
   [Google: get started with Play Console](https://support.google.com/googleplay/android-developer/answer/6112435?hl=en)
   and [device verification](https://support.google.com/googleplay/android-developer/answer/14316361?hl=en)
2. Create the Play app, choose the permanent package name, accept Play App Signing, and upload a
   signed Android App Bundle (`.aab`). Play App Signing is mandatory for new Play apps, and each
   update needs a higher `versionCode`. [Google: create and set up an app](https://support.google.com/googleplay/android-developer/answer/9859152?hl=en)
   and [upload an app bundle](https://developer.android.com/studio/publish/upload-bundle)
3. Build against the imminent target-level rule now: starting 2026-08-31, new apps and updates
   submitted to Google Play must target Android 16 / API level 36 or later. [Google: target API
   requirements](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en)

### Option A: internal testing (fastest for a few friends)

1. In Play Console, open **Test and release > Testing > Internal testing**.
2. Create/select an email list containing the Google or Google Workspace accounts the friends will
   use on their phones. Internal testing supports up to 100 testers per app.
3. Add a feedback email or URL, create the release, upload the AAB, resolve validation errors, and
   roll it out.
4. Copy and send the opt-in link. Before an open or production release, the app is not discoverable
   through Play search, and each friend must explicitly opt in with the allowlisted Google account.

Google says an internal test can begin before the app's full store/app-content setup is complete,
and new internal bundles are generally delivered within minutes. The first test link or later
changes can still take several hours. A first *fully configured* internal release can require review
(except the documented not-fully-configured internal-test path), with processing ranging from a few
hours to seven days or longer in exceptional cases. [Google: testing tracks](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)
and [review/publishing behavior](https://support.google.com/googleplay/android-developer/answer/9859654?hl=en)

### Option B: closed testing (use when it should count toward launch)

1. Complete the Play dashboard's app setup, including the store listing, App content declarations,
   contact/feedback details, and pricing. Closed testing requires completed app setup. [Google:
   personal-account testing tracks](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)
   and [prepare a release](https://support.google.com/googleplay/android-developer/answer/9859348?hl=en)
2. Open **Test and release > Testing > Closed testing**, create/manage a track, and select email
   lists or Google Groups for tester access.
3. Create the release, upload the AAB, roll it out, and send the resulting opt-in URL. A tester using
   a Google Group must join the group before opting in. [Google: testing tracks](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)
4. If the account is a personal account created after 2023-11-13, keep at least 12 testers opted in
   continuously for 14 days, collect real feedback, then apply for production access from the Play
   dashboard. Opting out breaks an individual's continuous period. [Google: personal-account testing
   requirement](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)

A tester opted into the internal track cannot simultaneously receive a closed-track build. To move
the same friends to the production-gate test, have them opt out of internal testing and then opt in
to closed testing; only the closed-test period counts. [Google: testing tracks](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)

## Direct APK alternative

A release-signed APK can be hosted or sent directly to friends; an AAB is not the directly
installable artifact. On Android 8.0 and later, each friend must allow app installs from the specific
browser or file-sharing source. This avoids Play-track setup, but installation and updates are
manual and use Android's unknown-source security flow. [Android: direct website/APK distribution](https://developer.android.com/studio/publish/)

If any testers are in Brazil, also track Android developer verification. The initial enforcement
for participating stores, including Google Play, begins in Brazil on
2026-09-30; Play developers should check identity and app-registration status in Play Console.
Google currently says direct sideloading is outside that initial September enforcement, but the
verification requirement expands globally in 2027. [Android: developer verification](https://developer.android.com/developer-verification)
and [verification FAQ](https://developer.android.com/developer-verification/guides/faq)

For normal friend testing, Google Play internal or closed testing is preferable to direct APKs
because installation and subsequent updates stay in the Play Store flow.

## Implementation verification

The following choices were rechecked against current Apple and Google documentation before changing
the staging build configuration.

### Apple privacy manifest and export compliance

- `UserDefaults.standard` used only for app-owned preferences is covered by
  `NSPrivacyAccessedAPICategoryUserDefaults` with approved reason `CA92.1`. The
  `NSPrivacyAccessedAPITypes` array must contain the category/reasons dictionary; Apple explicitly
  treats an empty accessed-API array as invalid and says to remove the key when it has no entries.
  [Apple: required-reason API values](https://developer.apple.com/documentation/bundleresources/app-privacy-configuration/nsprivacyaccessedapitypes/nsprivacyaccessedapitype)
  and [TN3181: invalid privacy manifests](https://developer.apple.com/documentation/technotes/tn3181-debugging-invalid-privacy-manifest)
- Local-only preferences are not collected data: Apple defines collection as transmitting data off
  the device for longer than needed to service a real-time request. No
  `NSPrivacyCollectedDataTypes` entry is needed *for those preferences*. Apple says to add that key
  when the app collects data, but unlike the accessed-API key, its validation technote does not say
  that an empty collected-data array is invalid. Omit the empty array as the minimal representation;
  separately inventory the account and book data the app sends to the API and keep the manifest and
  App Store Connect privacy answers consistent with the real off-device behavior.
  [Apple: app privacy details and definition of collection](https://developer.apple.com/app-store/app-privacy-details/)
  and [TN3184: collected-data manifest entries](https://developer.apple.com/documentation/technotes/tn3184-adding-data-collection-details-to-your-privacy-manifest)
- `ITSAppUsesNonExemptEncryption = false` is appropriate when the app and every linked dependency use
  only exempt encryption supplied by Apple, such as HTTPS through `URLSession` and Keychain-backed
  secure storage, and do not implement or bundle custom/non-exempt cryptography. (Treating Keychain
  as exempt here is an inference from Apple's “encryption limited to the Apple operating system”
  category; Apple specifically names `URLSession`, not Keychain, in its example.) `false` means “no
  **non-exempt** encryption,” not “no encryption.” Re-evaluate the value if a future dependency adds
  its own cryptographic implementation. Apple also warns that some exempt encryption may still
  require a U.S. year-end self-classification report.
  [Apple: complying with encryption export regulations](https://developer.apple.com/documentation/security/complying-with-encryption-export-regulations)

### Android signing and Digital Asset Links

- For a new Play app, configure Play App Signing and keep two roles separate: the developer retains
  an **upload key** that signs the AAB sent to Play, while Google retains the **app signing key** that
  signs APKs installed on tester devices. Google recommends that these keys differ because a lost or
  compromised upload key can be reset without changing the app identity. Do not commit the keystore
  or its passwords.
  [Android: sign your app and use Play App Signing](https://developer.android.com/studio/publish/app-signing)
- The Digital Asset Links statement for the staging application must name
  `com.bookclub.app.staging` and contain the SHA-256 fingerprint of the **Play app signing
  certificate**, not the upload certificate. Copy it from Play Console under the app-signing-key
  certificate (Play also supplies the correct JSON snippet). The fingerprint array may contain
  additional signing certificates when local/debug installs also need verified links. Serve the
  file as valid JSON at `https://<host>/.well-known/assetlinks.json` over HTTPS without redirects.
  [Android: configure website associations](https://developer.android.com/training/app-links/configure-assetlinks),
  [App Links fingerprint FAQ](https://developer.android.com/training/app-links/faq), and
  [App Links troubleshooting](https://developer.android.com/training/app-links/troubleshoot)

### Mandatory metadata to include in the runbook

- **TestFlight external testing:** create the App Store Connect record and upload a processed build
  that was not marked “TestFlight Internal Only.” Supply the required Beta App Description and
  feedback email; review contact first name, last name, email, and phone; a non-expiring demo account
  when sign-in is required; any review notes needed to exercise the app; per-build “What to Test”
  text; the iOS privacy-policy URL; and the export-compliance answer. An internal group must exist
  before creating an external group. Screenshots/category in the invitation, localized test text,
  marketing URL, and a custom beta license agreement are optional.
  [Apple: provide TestFlight test information](https://developer.apple.com/help/app-store-connect/test-a-beta-version/provide-test-information/),
  [TestFlight review information](https://developer.apple.com/help/glossary/testflight-test-information/),
  [app privacy](https://developer.apple.com/help/app-store-connect/manage-app-information/manage-app-privacy/),
  and [invite external testers](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers)
- **Play internal testing:** app creation requires the default language/name, app-or-game and
  free-or-paid selections, contact email, policy/export declarations, and Play App Signing terms.
  The test itself needs a signed AAB, release name and release notes, a tester email list, and a
  feedback email or URL. Google permits this track before full app setup and exempts apps active
  exclusively on internal testing from the Data safety form.
  [Google: create and set up an app](https://support.google.com/googleplay/android-developer/answer/9859152?hl=en),
  [set up a test](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en), and
  [Data safety requirements](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)
- **Play closed testing:** complete app setup first. The runbook should therefore include the store
  listing and contact details, category/tags, pricing and country availability, privacy policy, ads
  declaration, reviewer app-access instructions and stable credentials, target audience/content,
  content rating, Data safety form, and any permission-specific declarations. Because Bookclub lets
  users create accounts, Google also requires both an in-app deletion path and a functional external
  account-deletion web resource whose URL is entered in Play Console.
  [Google: prepare an app for review](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en),
  [personal-account testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en),
  and [account deletion requirements](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en)
