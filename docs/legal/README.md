# Privacy publication

Prepared on 2026-09-04 for a Brazil-first Bookclub launch. **Nothing in this folder
has been published, connected to the apps, or submitted to either store.** The
Portuguese drafts contain explicit `PENDENTE` fields and are not release assets.

- [Privacy policy draft](privacy-policy.pt-BR.md)
- [Account-deletion page draft](account-deletion.pt-BR.md)
- [Implementation evidence and unresolved production facts](data-inventory.md)
- [Current legal/store requirements and first-party examples](../research/2026-09-04-privacy-policy-requirements.md)

## Finish the facts before publication

| Item | Required completion |
| --- | --- |
| Operator | Supply the legal name/company and applicable business/contact details. Do not infer a legal identity from a GitHub username or development account. |
| Contact | Supply and test a public, monitored privacy/deletion email. Establish who handles requests and how identity is verified without asking for passwords. |
| Hosting | Choose a controlled public HTTPS origin and stable paths, for example `/privacy` and `/delete-account`. Those paths are proposals, not live URLs. |
| Providers/transfers | Confirm the production database and backup vendors, provider regions/countries, support/email/job hosting, subprocessors and applicable transfer contracts. Local code does not establish the deployed configuration. |
| Retention | Set and verify category-specific deletion/retention for operational data, logs, backups, authentication records, Resend, Inngest and support requests. Record lawful exceptions; do not equate token expiry with deletion. |
| Firebase | Inspect the exact Android release artifact/configuration and network behavior. Deferred token upload to Bookclub does not establish that Firebase itself collects nothing. |
| Audience | Choose the age policy and evaluate likely access by minors under current Brazilian law. Verify that product safeguards support the final wording; a sentence in the policy is insufficient. |
| Legal bases | Validate the per-purpose mapping, legitimate-interest assessment, incidental sensitive reading/note content, and any applicable minor-data processing. |

A Brazilian privacy/consumer lawyer should review the completed policy and a
separate Terms of Use document. This is a recommendation for this legal task,
not a requirement to obtain an additional user approval for routine edits.

## Publish and connect the same policy

1. Resolve the fields in both drafts and remove their editorial notes. Set the
   actual effective date and retain the previous versions in version control.
2. Publish readable Brazilian Portuguese **HTML**, without login, geographic
   blocking, an expiring share link or visitor editing. A static page can avoid
   adding analytics, advertising scripts and third-party fonts. Hosting access
   logs still need to be included in the inventory.
3. Publish the deletion page with a working email link and the visible address,
   or an equally functional request mechanism. Test a request from outside the
   app and verify fulfillment. Never ask a requester to email their password.
4. Add a localized **Privacy policy / Política de Privacidade** link before
   account creation and in **Account / Conta** in iOS first. Mirror the same
   behavior on Android. Keep the policy available when signed out.
5. For those UI changes, update the affected `auth.landing`,
   `auth.create-account` and `tab.account` rows, behavior fixtures, generated copy
   catalog and platform design mapping as applicable. Run the platform checks
   and parity audit. Do not point either app at an unfinished draft or invented
   URL. The current sign-up sentence references Terms of Use without a linked
   document; supply real separate terms when implementing the legal links.
6. Check both final URLs in a signed-out browser, on a phone and from outside
   Brazil. Check that the links in the exact distributed builds open the same
   version and that in-app deletion still works.

The stores require in-app access; the exact placement before registration and in
Account is our recommended implementation. See [Apple guideline
5.1.1](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage)
and [Google's User Data
policy](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en).

## Store fields

| Platform | Where the URL goes | Separate disclosure |
| --- | --- | --- |
| Apple | App Store Connect → Apps → Bookclub → App Privacy → Privacy Policy → Edit → Privacy Policy URL → Save. | Complete App Privacy data categories/purposes, including the service and partners. The `PrivacyInfo.xcprivacy` file is a separate SDK/API manifest, not the hosted policy. |
| Google Play | Play Console → Bookclub → Policy and programs → App content → Privacy policy → Start/Manage → URL → Save. | Complete Data safety and its account/data deletion URL field using the functional deletion page. `AndroidManifest.xml` does not register a public privacy-policy URL with Play Console. |

Sources: [Apple: Manage app
privacy](https://developer.apple.com/help/app-store-connect/manage-app-information/manage-app-privacy),
[Google: Prepare app for
review](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en_EN),
[Google: Account deletion](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en),
[Apple: Privacy manifest files](https://developer.apple.com/documentation/bundleresources/privacy-manifest-files).

The current app already offers password-confirmed account deletion. Preserve that
flow: a support email on the web page supplements it. An ordinary iOS app cannot
replace in-app deletion with an email-only process. [Apple: Offering account
deletion](https://developer.apple.com/support/offering-account-deletion-in-your-app/)

## Community data store form checklist

Owner task before submitting either form for a build that includes the community
rating and notes. Facts come from the [inventory](data-inventory.md#community-rating-and-community-notes);
the console answers themselves are the owner's and are not recorded as submitted.

- [ ] **Apple App Privacy.** Confirm "Other User Content" (notes, ratings) and the
      reading-activity categories are declared as collected, linked to the user, for App
      Functionality, not for tracking. Community notes are shown to other users without
      identification, but they stay linked to the account server-side and are collected
      as linked data. Anonymity to readers does not make them "not linked".
- [ ] **Google Play Data safety.** Declare user-generated content (notes, ratings) as
      collected and optionally shared with other users in-app (the notes are anonymous to
      readers); purpose App functionality; encrypted in transit; deletion available.
      The "shared" field covers sharing with other users only if the Play definition for
      that field applies to in-app visibility: confirm against the form's current help
      text.
- [ ] Re-check that no new SDK, identifier or analytics was added by these features
      (none found in the code read for this task).
- [ ] The privacy policy URL submitted already contains the community rating and notes
      text (API `privacy.content.ts` at or after `69902a7`, and the final pt-BR draft).
- [ ] Review the Terms/Community Standards draft for the community-note paragraph and
      the report path before the build ships.

## What reduces exposure

Prefer concrete operational controls: collect fewer fields, restrict access,
document retention, actually honor deletion requests, confirm vendor contracts
and keep credentials out of logs. Describe only the controls that are in place.
Do not promise perfect security or immediate erasure from every backup.

Keep privacy disclosures separate from service terms. Future subscription terms
need accurate price, renewal, cancellation and refund information. Neither
document should claim that using Apple/Google billing removes Bookclub's legal
duties, or waive mandatory consumer/LGPD rights. The [research
note](../research/2026-09-04-privacy-policy-requirements.md) explains the legal
limits and the potential role of an appropriately maintained LTDA/SLU in personal
asset separation, with primary sources and qualifications.

The current draft describes purchases as **future functionality**. Before payment
launch, inspect the actual Apple/Google transaction fields and any additional
billing provider, update retention and store disclosures, and test account
deletion separately from subscription cancellation. Never equate “no card data”
with “no purchase data.”
