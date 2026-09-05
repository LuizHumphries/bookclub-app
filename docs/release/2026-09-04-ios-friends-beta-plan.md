# iOS friends beta execution plan — 2026-09-04

Deliver `com.bookclub.app.staging` through external TestFlight. Complete privacy and
user-generated-content safety before submitting the candidate. Start App Store Connect
access and metadata preparation alongside implementation.

Execution progress and verified store state are recorded in [the execution log](2026-09-04-ios-execution.md).

Scope is iOS only, following the latest user instruction. Android implementation,
parity execution, signing and Play Console work are deferred. Update the iOS product
specifications and shared copy/behavior artifacts truthfully; record any resulting
Android parity gaps rather than claiming both platforms are synchronized.

## Evidence and limits

- App revision inspected: `07c8c3621f0dca87c5ceba7453d934104eab0b60`.
- The supplied baseline is 280 passing tests, working staging build/archive/signing,
  certificates valid until August 26, 2027, an existing store record and functioning
  Apple association file. These were not rerun for this planning task.
- `Bookclub.xcodeproj/project.pbxproj` still sets build `1`. The reported August 26
  upload consumed `0.1.0 (1)`; choose `2` or the next unused build after inspecting history.
- [Privacy and deletion drafts](../legal/README.md) already exist and remain unpublished
  with unresolved fields. No separate public Terms/Community Standards is established.
- `AccountViews.swift` has an unlinked signup terms sentence. `AccountTabView.swift`
  offers deletion but no privacy link. `ClubVaultView.swift` displays member notes.
- The contract supports Club-manager membership block/unblock. It has no report or
  general abusive-user protection workflow available to ordinary members.
- Computer reached Apple sign-in; authenticated app information and upload history
  could not be inspected. Console access is an execution dependency.
- Fresh association verification was unavailable in this environment. Preserve the
  supplied success baseline and retest on the actual TestFlight installation.
- Push activation remains deferred and is outside this beta test scope. The pinned
  contract already contains push-installation operations; older runbook statements
  that no such operations exist need correction when that documentation is updated.

## Sequence, ownership and release gates

| Step | Work | Owner | Completion evidence |
| --- | --- | --- | --- |
| 1 | Confirm existing staging record, Apple team, roles, agreements and uploaded builds through Computer | Lead + account owner | Correct record and consumed build history visible |
| 2 | Complete and publish privacy, Terms/Community Standards and support details | Owner supplies facts; Luna prepares documents | Stable public HTTPS pages, no pending fields, monitored contact |
| 3 | Implement acceptance, reporting, filtering, moderation and user protection in the backend | Lead owns design; bounded implementation can use Luna | Deployed contract, authorization tests and successful moderation drill |
| 4 | Add legal links and safety flows to iOS | Lead integrates; Luna handles bounded UI/copy/test work | Working iOS flows, updated product artifacts and focused tests |
| 5 | Prepare metadata, persistent review account and the next unused build number | Luna drafts; lead verifies; owner supplies contact/account facts | Complete review packet and verified candidate |
| 6 | Run staging checks, archive and upload via Xcode/Computer | Lead | Correct signed archive and processed TestFlight build |
| 7 | Create external Friends group, attach build and submit | Lead + Computer | TestFlight review submission visibly confirmed |
| 8 | After approval, run a store-installed pilot and invite friends | Lead + owner | Pilot passes; tested invitation or capped public link |

Critical path: **2 + 3 → 4 → 5 → 6 → 7 → 8**. Run step 1 and metadata drafting while
privacy/safety work proceeds. Review duration is external; no approval date is assumed.

## 1. App Store Connect access

Use Computer to open the existing app and verify team `NVK6CA65GX`, bundle identifier
`com.bookclub.app.staging`, app access and uploaded build history. Do not create a duplicate
record. Confirm any pending agreements and route account-holder actions to the owner.
Prepare the relevant screen before an action-time approval or credential handoff is needed.
Passwords and authentication codes must never enter repository files or release notes.

## 2. Publish real documents

Finish the existing privacy draft using the [data inventory](../legal/data-inventory.md).
Resolve legal operator identity, public monitored support/privacy contact, controlled
hosting origin, audience/age policy, deployed providers/regions, retention, backups and
request handling. Describe the staging service that testers actually use. Code inspection
alone does not establish deployed vendor settings or retention.

Publish readable Portuguese HTML at stable HTTPS URLs for Privacy Policy and Terms/Community
Standards. Define prohibited content, moderation actions, reporting, blocking and a support/
appeal contact. Include accurate sharing of connected Club notes and the new report/evidence
processing. Test links while signed out and on a phone; remove all pending/editorial fields.

Preserve the existing password-confirmed in-app deletion. Verify its Club ownership recovery
path and support handling. An external deletion page can reuse the prepared draft if useful,
but it is not an additional iOS-only launch prerequisite and cannot replace in-app deletion.
[Apple privacy and deletion rules](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage)

## 3. Close the backend safety gap

Agree behavior in the backend first, publish the transport contract, then synchronize the
versioned OpenAPI before wiring the client. Do not invent client-only endpoints.

- **Acceptance:** explicitly accept the current Terms/Standards before sharing content.
  Persist version and timestamp per account; cover existing accounts as well as signup.
  Protect edits and transitions that expose existing notes through a Club, and shared
  profile/Club text and images. Server enforcement must prevent older clients bypassing
  the requirement. Declining makes no content mutation. Keep privacy acknowledgement
  distinct from blanket consent to data processing.
- **Reporting:** let ordinary members report users and visible content from context, with
  reasons, a receipt and recoverable failure. Authorize access to targets and minimize
  evidence retention. Notes are arrays of strings: use stable targeting or versioned
  evidence so edits/duplicate notes cannot remove the wrong content. Retry must not
  create duplicate reports.
- **User protection:** preserve Club-manager actions and add effective protection for
  ordinary members, including against abusive owners/admins. Specify hidden content,
  interaction/invitation consequences, unblock and cross-device persistence. Enforce
  server rules and refresh cached iOS projections.
- **Filtering/moderation:** apply a proportionate process before objectionable text/images
  become visible, including existing content. Supply a restricted report queue, content
  removal/quarantine, service-level suspension and an audit trail. A mail link or word
  blacklist alone does not complete the workflow. A small operational queue is enough;
  building a full administration app is not a prerequisite.
- **Operations:** name the moderator, choose achievable response/escalation targets,
  define urgent handling and appeals, and test report → triage → removal/suspension.
  Ensure report retention and account deletion behavior agree with published disclosures.

Apple requires filtering, reporting with timely responses, abusive-user blocking and
published contact details. Treat explicit acceptance as the requested product safeguard;
these changes support review readiness and do not guarantee approval.
[Apple UGC requirements](https://developer.apple.com/app-store/review/guidelines/#user-generated-content)

## 4. Implement iOS and its product artifacts

Add working Privacy Policy, Terms/Community Standards and support links to signed-out
entry/signup and Account. Replace the unlinked signup sentence with the agreed acceptance
flow. Add contextual report and protection actions to Club/member/shared-content surfaces
without requiring manager privileges.

Start with `app-ios/Bookclub/AccountViews.swift`, `AccountTabView.swift`, `AppSettings.swift`,
`ClubsView.swift` and `ClubVaultView.swift`, plus their view models and typed services.
Put localized English/Portuguese strings in `BookclubCopy`, use existing design tokens and
native sheets/menus, and preserve VoiceOver, Dynamic Type and 44pt targets.

Update `docs/product/screen-matrix.md` rows `auth.landing`, `auth.create-account`,
`tab.account` and affected Club/member/vault surfaces, behavior fixtures and deterministic
iOS baselines. Regenerate `fixtures/product/copy-catalog.json`. Record deferred Android
parity because this task is expressly iOS only; do not change Android to make an audit green.

Focused checks: decline/no-write, acceptance version restoration, stale-client rejection,
report permissions and retry, protection against abusive owners/admins, persistent block/
unblock, moderated-content cache refresh, offline recovery, policy-link reachability and
accessible labels/text sizes. Use disposable staging accounts/content for destructive tests.

## 5–6. Review packet and upload

Complete App Privacy from verified data practices and partners. Do not select “no data
collected”; the privacy manifest is separate from the store questionnaire. Supply the real
policy URL, feedback/support email, beta description, What to Test, review contact name/
email/phone and review notes.

Provision a persistent staging review account with seeded books and a Club. Verify login
without a dependency on the owner's inbox and keep credentials only in protected storage
and Apple's review fields. Explain the exact paths to acceptance, report, block, moderation
and deletion. Keep this account and the staging backend available through review/testing.

Suggested beta description:

> Bookclub helps readers organize books, track reading progress and share reading in private
> clubs. This beta uses a staging service and is intended for invited testers.

Suggested What to Test, to use after safety implementation passes:

> Test signup, email verification and password reset; privacy and community rules; book search,
> library and reading progress; Club creation, invitations and shared notes; and reporting,
> blocking and account deletion. Include the screen, action and approximate time in feedback.
> Never include passwords or authentication/invitation links. Push notifications are outside
> this test round.

Set the next unused build number, at least `2`, consistently across applicable configurations.
Keep marketing version `0.1.0` unless deliberately changed. From `app-ios/`, run:

```sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build

xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
```

Archive using the Bookclub scheme's **Staging** Archive action. Verify bundle ID, Apple team,
profile, version/build, distribution signing, supported upload toolchain and staging backend.
Use Organizer → Distribute App → App Store Connect → Upload; do not select **TestFlight
Internal Only**. Confirm processing in App Store Connect. Record candidate commit, backend
contract/deployment, artifact hash and check results without credentials.
See [the existing iOS runbook](staging-distribution.md#ios-testflight-external-testing).

## 7–8. Submit, pilot and invite

In TestFlight, ensure an internal group exists if required for external-group setup, create
external **Friends**, attach the processed candidate and submit for Beta App Review. Record
visible review status. If Apple requests changes, fix the issue, rerun affected checks and
upload a new build number when binary changes are needed.

After approval, pilot on physical iPhones installed through TestFlight. Use two ordinary
accounts plus an owner/admin role to check authentication, HTTPS verification/reset/invitation
links, policy access, acceptance, reading flows, Club join/shared notes, reporting/protection,
moderation and deletion. Exercise links while signed in/out. Do not retain token-bearing
screenshots or logs.

Then add the supplied friends' emails or enable a public link with a deliberate tester cap.
Verify the destination and prepare invitation text before sending. Public links can be reshared.
Friends install TestFlight, accept the invitation and install Bookclub Staging. Apple permits
up to 10,000 external testers and each build is available for up to 90 days; the first external
build requires review and later builds may also be reviewed.
[Apple TestFlight overview](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview/)

If a safety or authentication regression occurs, pause invitations, apply needed moderation/
access controls, and ship a corrected candidate. Record the build's expiry and replace it
before testers lose access. This plan does not create a scheduled monitor.

## Luna allocation and owner inputs

Use Luna for bounded document drafting from supplied facts, localized copy/fixture updates,
focused tests and review metadata. Keep the lead on backend safety semantics, contract review,
iOS integration, Computer console work and final verification. Parallelize only independent
packages with non-overlapping files and reuse agent sessions for follow-ups.

Execution still needs: authenticated Apple access; legal operator/contact and hosting facts;
verified retention/provider/audience decisions; a moderator and response targets; protected
review credentials/contact; and friends' emails or public-link preference. Continue independent
preparation while these are resolved. No app code, store metadata, build upload or invitation
was changed as part of this planning task.
