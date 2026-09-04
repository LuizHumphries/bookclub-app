# Store-based beta distribution requirements

- Research date: 2026-09-04
- Scope: giving invited friends installable iOS and Android builds through Apple/Google's store-managed beta channels
- Sources: Apple and Google first-party documentation only

## Recommendation

Use **TestFlight external testing** for iPhone friends. They install Apple's TestFlight app from the
App Store, accept an email invitation or public link, and then install the beta. This is private beta
distribution, not a public App Store launch. Apple supports up to 10,000 external testers and sends
the first external build through a full TestFlight App Review. [Apple: TestFlight
overview](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview)

For Android, choose between two Google Play tracks:

- Use **Internal testing** for the fastest first round with up to 100 friends. It can start before
  the full Play listing is configured, and builds are normally available within minutes.
- Use **Closed testing** immediately if this app must satisfy the production-access gate for a
  personal Play developer account created after 2023-11-13. That gate requires at least 12 testers
  to remain opted into the closed test continuously for 14 days; internal testing does not count.

Both Android options install through Google Play after each friend opens an opt-in URL. Before an
open or production release, testers should not expect to find the app through Play search.
[Google: testing tracks](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)
and [Google: new-personal-account testing
requirements](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)

| Route | Who it is for | Tester capacity | Store review/setup gate |
| --- | --- | ---: | --- |
| TestFlight internal | App Store Connect team members | 100 | No external Beta App Review gate; testers must have an eligible App Store Connect role |
| TestFlight external | Friends outside the developer team | 10,000 | First external build receives full TestFlight App Review; later builds of the same version might not |
| Google Play internal | Fast, small private pilot | 100 | Can start before full app setup; internal releases might not receive standard Play policy/security review |
| Google Play closed | Controlled beta and production-gate test | 2,000 users per email list; up to 50 lists per track | Full app setup and applicable Play review/processing; this is the track that counts toward the 12-person/14-day gate |

The tester limits and review behavior are documented in [Apple's internal-tester
guide](https://developer.apple.com/help/app-store-connect/test-a-beta-version/add-internal-testers),
[Apple's external-tester
guide](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers),
and [Google's testing-track
guide](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en).

## 1. Apple / iOS through TestFlight

### Account, fee, and roles

An active Apple Developer Program membership is required for TestFlight distribution. It costs
USD 99 per membership year, or the local-currency price Apple displays. Individual enrollment shows
the person's legal name as the App Store seller; organization enrollment requires a legal entity,
D-U-N-S number, work-domain email, and public website. [Apple: program
enrollment](https://developer.apple.com/help/account/membership/program-enrollment)

The relevant App Store Connect permissions are:

- Creating the app record: Account Holder, Admin, or App Manager.
- Uploading builds: Account Holder, Admin, App Manager, or Developer.
- Creating and managing an external testing group: Account Holder, Admin, or App Manager.
- Internal testers must be App Store Connect users with an eligible Account Holder, Admin,
  App Manager, Developer, or Marketing role and access to the app.

Apple lists these roles in its [app-record](https://developer.apple.com/help/app-store-connect/create-an-app-record/add-a-new-app/),
[build-upload](https://developer.apple.com/help/app-store-connect/manage-builds/upload-builds/),
[external-testing](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers),
and [TestFlight](https://developer.apple.com/testflight/) documentation. Friends should be external
testers; they should not be given App Store Connect team access merely to avoid Beta App Review.

### Build and signing prerequisites

Before uploading the first build:

1. The Account Holder must accept the current Apple agreements, and an App Store Connect app record
   must exist. Its bundle ID must match the bundle ID in Xcode. [Apple: App Store Connect
   workflow](https://developer.apple.com/help/app-store-connect/get-started/app-store-connect-workflow)
2. Register an explicit App ID and use an App Store distribution provisioning profile, or let Xcode
   manage distribution signing automatically. TestFlight builds must contain application identifiers
   in their provisioning profiles. [Apple: App Store provisioning
   profile](https://developer.apple.com/help/account/provisioning-profiles/create-an-app-store-provisioning-profile)
   and [Apple: TestFlight
   overview](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview)
3. Archive a release-quality iOS build and upload it through Xcode/App Store Connect. The version,
   build string, and bundle ID associate the upload with the app record; use a new build string for
   each upload of a version. [Apple: upload
   builds](https://developer.apple.com/help/app-store-connect/manage-builds/upload-builds/)
4. As of 2026-04-28, iOS/iPadOS uploads must be built with Xcode 26 or later using the iOS/iPadOS 26
   SDK or later. [Apple: current SDK minimum](https://developer.apple.com/news/upcoming-requirements/)
5. Do not mark the archive **TestFlight Internal Only** if it needs to reach external friends;
   internal-only builds cannot be submitted for external testing or customer distribution.
   [Apple: add internal
   testers](https://developer.apple.com/help/app-store-connect/test-a-beta-version/add-internal-testers)

### External TestFlight review and invitation flow

1. Wait until App Store Connect finishes processing the uploaded build.
2. Provide the required TestFlight beta description and feedback email, plus per-build **What to
   Test** instructions. For Beta App Review, provide a real review contact, useful notes, and a
   non-expiring demo account when sign-in is required. [Apple: provide test
   information](https://developer.apple.com/help/app-store-connect/test-a-beta-version/provide-test-information)
   and [Apple: Beta App Review
   details](https://developer.apple.com/documentation/appstoreconnectapi/beta-app-review-detail)
3. Create an internal group first (Apple currently requires one before creating an external group),
   then create an external group such as **Friends**, attach the build, and submit it for TestFlight
   App Review. [Apple: invite external
   testers](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers)
4. The first external build receives a full review. Later builds of the same version might not need
   a full review, but Apple can review them; significant beta updates should be submitted to Beta
   App Review. [Apple: invite external
   testers](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers)
   and [Apple: App Review Guidelines §2.2](https://developer.apple.com/app-store/review/guidelines/)
5. After approval, invite named friends by email or enable a public link with an explicit tester
   cap. Public links can be reshared, and public-link testers appear anonymous in App Store Connect,
   so email invitations are preferable for a small known group. [Apple: invite external
   testers](https://developer.apple.com/help/app-store-connect/test-a-beta-version/invite-external-testers)
6. Each friend installs the free TestFlight app, opens the invitation email or public link on the
   iPhone, accepts, and installs the beta. Testers can submit screenshots, crash comments, and
   general feedback through TestFlight. [Apple: TestFlight
   overview](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview)
7. Replace or renew the build before it expires. Every TestFlight build is testable for at most 90
   days. [Apple: TestFlight
   overview](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview)

### Apple privacy, review, and export-compliance checklist

- TestFlight betas must be intended for eventual public distribution and comply with the App Review
  Guidelines. TestFlight cannot be used to compensate testers. [Apple: App Review Guidelines
  §2.2](https://developer.apple.com/app-store/review/guidelines/)
- Add a valid privacy-policy URL. Apple's App Review Guidelines require the policy in App Store
  Connect metadata and easily accessible inside the app. It must explain collection, use, sharing,
  retention/deletion, and third-party protections. [Apple: App Review Guidelines
  §5.1.1](https://developer.apple.com/app-store/review/guidelines/) and [Apple: manage app
  privacy](https://developer.apple.com/help/app-store-connect/manage-app-information/manage-app-privacy/)
- Complete accurate App Privacy data-practice answers, including data handled by integrated
  third-party partners/SDKs, and keep them current. [Apple: manage app
  privacy](https://developer.apple.com/help/app-store-connect/manage-app-information/manage-app-privacy/)
- Because Bookclub supports account creation, it must offer account deletion from within the iOS
  app. [Apple: App Review Guidelines §5.1.1(v)](https://developer.apple.com/app-store/review/guidelines/)
- Validate the app's PrivacyInfo.xcprivacy, approved-reason API entries, and every included SDK.
  App Store Connect rejects invalid privacy manifests, and Apple requires manifests/signatures for
  listed commonly used third-party SDKs. [Apple: privacy manifest
  validation](https://developer.apple.com/documentation/bundleresources/adding-a-privacy-manifest-to-your-app-or-third-party-sdk)
  and [Apple: third-party SDK
  requirements](https://developer.apple.com/support/third-party-SDK-requirements/)
- Resolve export compliance before distributing the build. If the app uses, accesses, contains, or
  incorporates encryption, answer App Store Connect's cryptography questions; when documentation is
  required, upload it and attach the approved document to the beta build. If no documentation is
  required, set the appropriate Info.plist declaration so the questions need not recur.
  [Apple: export-compliance
  overview](https://developer.apple.com/help/app-store-connect/manage-app-information/overview-of-export-compliance)
- Supply working reviewer access. If the app requires login, the demo account must not expire and
  notes must explain any special settings, registration steps, or multi-factor flow the reviewer
  needs. [Apple: App Review
  information](https://developer.apple.com/help/app-store-connect/reference/app-information/platform-version-information/)

## 2. Android through Google Play testing

### Account, fee, verification, and permissions

A Play Console developer account requires accepting the Developer Distribution Agreement, choosing
Personal or Organization ownership, completing the applicable identity/contact verification, and
paying a one-time USD 25 registration fee. Google may request a government ID and payment method in
the account holder's legal name. [Google: get started with Play
Console](https://support.google.com/googleplay/android-developer/answer/6112435?hl=en)

New personal accounts must also prove access to a non-rooted physical Android phone running Android
10 or later through the Play Console mobile app before making an app available on Google Play.
[Google: device verification](https://support.google.com/googleplay/android-developer/answer/14316361?hl=en)

If release work is delegated, grant only the needed Play Console permissions:

- **Release apps to testing tracks** to upload and roll out test releases.
- **Manage testing tracks and edit tester lists** to configure tracks and allowlists.
- **Manage policy declarations** to complete Data safety and permission declarations.
- **Release to production, exclude devices, and use Play App Signing** only to users who need
  production/signing authority. Play App Signing setup itself requires admin permission.

Google defines these capabilities in [Play Console user
permissions](https://support.google.com/googleplay/android-developer/answer/9844686?hl=en) and
[Play App Signing](https://support.google.com/googleplay/android-developer/answer/9842756?hl=en).
Friends need no console role; they only need an eligible Google or Google Workspace account.

### Artifact, package, target SDK, and signing prerequisites

1. Create the Play app using the intended permanent package name. Once an artifact is uploaded, the
   package name is fixed. [Google: testing tracks](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)
2. Build a signed Android App Bundle (.aab). New Play apps are required to publish with AAB, and
   Play App Signing is required for new apps. [Google: Android App
   Bundles](https://developer.android.com/guide/app-bundle) and [Google: App Bundle
   FAQ](https://developer.android.com/guide/app-bundle/faq)
3. Keep the two signing roles distinct: the developer signs the AAB with a private **upload key**;
   Google protects the **app-signing key** and uses it to sign the APKs installed on tester phones.
   Keep the upload keystore and credentials out of source control and backed up securely.
   [Google: sign your app](https://developer.android.com/studio/publish/app-signing)
4. Register the Play app-signing certificate—not merely the upload certificate—with APIs that bind
   access to the installed app signature. [Google: Play App
   Signing](https://support.google.com/googleplay/android-developer/answer/9842756?hl=en)
5. Increment versionCode for every uploaded update. The phone receives the highest compatible
   version code from a track for which that account is eligible. [Google: test-track version
   behavior](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)
6. As of 2026-08-31, a new phone app or update submitted to Google Play must target Android 16 / API
   level 36 or later. [Google: target API-level
   requirements](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en)

### Option A: fastest private round — Internal testing

1. In Play Console, open **Test and release > Testing > Internal testing**.
2. Create an email list with the Google-account addresses the friends actually use on Google Play;
   internal testing is limited to 100 testers per app.
3. Add a feedback email or URL, create the release, upload the signed AAB, resolve validation
   errors, and roll it out.
4. Wait for the app status/link to become available, then send the opt-in URL. Each friend signs in
   with the allowlisted account, explicitly opts in, and follows the Google Play link to install.

Google says a valid internal AAB can be distributed before the full app setup is complete, builds
are normally available within minutes, and internal tests might not be subject to the standard Play
policy/security review. The first test link and later changes can nevertheless take several hours.
[Google: set up an internal
test](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)

Internal-only apps are exempt from the Data safety form. That exemption ends when the app is active
on a closed, open, or production track, and it does not waive the developer's responsibility for app
behavior or sensitive-permission rules. [Google: Data safety
requirements](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en) and
[Google: permissions declarations](https://support.google.com/googleplay/android-developer/answer/9214102?hl=en)

### Option B: controlled beta that counts toward production — Closed testing

1. Complete the Play dashboard's app setup before starting closed testing: main store listing,
   support contact, app category/tags, pricing and countries, and every applicable App content
   declaration. [Google: personal-account testing
   requirements](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en) and
   [Google: prepare a
   release](https://support.google.com/googleplay/android-developer/answer/9859348?hl=en)
2. Open **Test and release > Testing > Closed testing**, configure the track, and select email lists
   or Google Groups. A closed-test email list can contain up to 2,000 users; Play Console permits up
   to 200 lists total and 50 lists per track. [Google: set up a closed
   test](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)
3. Upload and roll out the signed AAB, send changes for review when Play Console requests it, and
   then send the resulting opt-in URL. Google says change processing can take a few hours to seven
   days, or longer exceptionally, so budget at least a week for review rather than promising a date.
   [Google: control review and
   publishing](https://support.google.com/googleplay/android-developer/answer/9859654?hl=en-1)
4. Each tester must be included in the configured list/group **and** actively opt in. Google Group
   testers must join the group first. The app is not reliably discoverable by search before
   open/production, so always send the direct URL. [Google: testing
   tracks](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)

A person opted into the internal track cannot receive the closed build. Have that tester opt out of
internal, then opt into closed, before starting the counted period. [Google: testing-track
eligibility](https://support.google.com/googleplay/android-developer/answer/9845334?hl=en)

### New personal developer accounts: the production-access gate

For a **personal** Play developer account created after 2023-11-13, Google keeps Open testing and
Production unavailable until this app completes the closed-test requirement:

1. At least 12 testers must remain opted in continuously for the preceding 14 days when the owner
   applies. Use the closed track; internal testers do not count.
2. Collect real usage and feedback. The production-access application asks how testers engaged,
   what feedback they provided, what changed, the app's audience/value, and why it is ready.
3. Apply from the Play Console Dashboard. Google says this application review is usually seven days
   or less, but it can take longer.
4. Approval is not automatic. Google may require more testing for fewer than 12 continuously opted-
   in testers or insufficient tester engagement.

[Google: app testing requirements for new personal developer
accounts](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)

This gate does **not** prevent the friends from using an internal or closed build. It prevents the
developer from moving the app to Open testing or public Production until approved.

### Google Play privacy, review, and export-compliance checklist

Before closed testing, complete the App content page truthfully:

- Privacy policy, ads declaration, reviewer app-access instructions, target audience/content,
  content-rating questionnaire, Data safety form, and any permission- or category-specific
  declarations. [Google: prepare your app for
  review](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en)
- The Data safety form must include collection and sharing by the app and its SDKs. It is required
  for closed, open, and production tracks even when the app collects no data; internal-only is the
  documented exemption. [Google: Data safety
  requirements](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)
- Every app needs a comprehensive, publicly reachable, non-PDF privacy policy linked in Play Console
  and accessible in the app. It must match the Data safety answers and cover collection, use,
  sharing, security, retention/deletion, developer/app identity, and third parties. [Google: User
  Data policy](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en)
- Because Bookclub supports account creation, it needs a discoverable in-app deletion request and
  an external deletion web resource whose URL is entered in Play Console; deletion must include the
  associated user data except retention disclosed for legitimate reasons. [Google: User Data
  policy](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en)
- If sign-in protects any functionality, give reviewers stable access instructions and credentials,
  including any special one-time-password or multi-factor steps. [Google: prepare your app for
  review](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en)
- High-risk/sensitive permissions can trigger a Permissions Declaration even on internal, closed,
  or open tracks; this extended review can take several weeks. Remove permissions the app does not
  genuinely need. [Google: declare app
  permissions](https://support.google.com/googleplay/android-developer/answer/9214102?hl=en)
- The developer remains responsible for U.S. export-law compliance, including encryption rules,
  even when the developer is not in the United States; Google blocks downloads in embargoed
  countries. [Google: export
  compliance](https://support.google.com/googleplay/android-developer/answer/113770?hl=en)

### Brazil deadline immediately after this research date

From 2026-09-30, Google requires Play package names to be registered to a verified developer. Apps
not registered by that date can be removed from Google Play. Google attempts to register new and
existing Play apps automatically, but the account owner should check the Android developer
verification status on the Play Console Home page and resolve any package/key-ownership task.
[Google: registering Play package
names](https://support.google.com/googleplay/android-developer/answer/16984799?hl=en-GB)

This is especially time-sensitive for testers in Brazil: Android's regional enforcement begins on
2026-09-30 for certified Android devices installing through participating stores, including Google
Play. [Google: Android developer
verification](https://support.google.com/android-developer-console/answer/16561738?hl=en)

### User-generated content safeguards apply to Bookclub

Bookclub lets people create content that other Club members can see, including profile identity,
Club names/descriptions, and shared member notes. Both stores therefore treat it as an app with
user-generated content (UGC), even though Clubs are private and invitation-based.

- Apple requires UGC apps to filter objectionable material, provide a mechanism to report
  offensive content with timely responses, let users block abusive users, and publish reachable
  contact information. These requirements also apply to TestFlight builds because TestFlight apps
  must comply with the App Review Guidelines. [Apple: App Review Guidelines §1.2 and
  §2.2](https://developer.apple.com/app-store/review/guidelines/)
- Google requires clear Terms of Use accepted before a user creates/uploads UGC, terms that define
  and prohibit objectionable content/behavior, reasonable ongoing moderation, and in-app reporting
  and blocking appropriate to the UGC experience. Google explicitly defines UGC as content visible
  to even a subset of an app's users. [Google: User-generated content
  policy](https://support.google.com/googleplay/android-developer/answer/9876937?hl=en)

The current mobile source shows an unlinked sentence saying account creation accepts terms, and it
has Club-admin membership blocking, but the versioned API and clients expose no content/user report
operation or general moderation workflow. Before a reviewed external TestFlight or Play release,
the product therefore needs an accessible Terms/Community Standards document and consent flow, an
in-app reporting path backed by an operational response process, and a deliberate review of whether
the existing Club-admin block action and server-side content controls fully satisfy each policy.

## Practical launch checklist

### iOS ready to invite

- [ ] Active USD 99/year Apple Developer Program membership and current agreements
- [ ] App Store Connect record whose bundle ID matches the signed build
- [ ] Xcode 26+ / iOS 26 SDK+ archive, valid App Store signing, unique build number
- [ ] Privacy manifest and integrated SDK audit pass
- [ ] Privacy policy, App Privacy answers, age rating, and export-compliance answer are complete
- [ ] UGC terms/consent, reporting, blocking/filtering, moderation process, and support contact meet
      App Review Guidelines §1.2
- [ ] TestFlight beta description, feedback email, What to Test, review contact, and stable review login
- [ ] External Friends group and first build approved by TestFlight App Review
- [ ] Email invitations or a tester-limited public link sent with TestFlight install instructions

### Android ready to invite

- [ ] Verified USD 25 one-time Play developer account; physical-device verification complete if required
- [ ] Permanent package name/app record, Play App Signing, protected upload key, unique versionCode
- [ ] Signed AAB targeting Android 16 / API 36+
- [ ] Android developer/package-name verification status clear before the 2026-09-30 Brazil deadline
- [ ] Internal track selected for fastest pilot, or closed track selected for the production-access count
- [ ] For closed: store listing, Data safety, privacy policy, account deletion, app access, content rating,
      target audience, ads, countries/pricing, and applicable permission declarations complete
- [ ] UGC terms/consent, reporting, blocking/moderation, and support process meet Play's UGC policy
- [ ] Tester Google-account emails/Group configured, feedback channel set, and release processed
- [ ] Direct opt-in URL sent; for a new personal account's launch gate, at least 12 engaged testers stay
      opted into **closed** testing continuously for 14 days
