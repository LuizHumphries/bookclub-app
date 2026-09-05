# Live legal document review — 2026-09-05

Status: **blocked for publication and store use**.

This review covers the legal pages added at backend
`9f6b18057d4f026d88dd4d9d9c99154e12bdf086`, verified as deployment
`dpl_FUyWbgXXXazJvXdTmn49afhqs6dj` (READY). It uses the repository's current implementation evidence and does
not add new legal conclusions. The supplied operator facts are:

- Public operator: **Luiz Gustavo Humphries de Araujo Frota**.
- Monitored contact: **bookclub.global.contact@gmail.com**.
- Moderation owner: **the user/operator**.

Those facts can replace the operator, support/privacy, deletion, and moderation
owner placeholders. The backend pages still contain explicit draft banners and
unresolved facts, so the safest next action is to keep the routes as preview
only until the blockers below are resolved and the exact deployed URLs are
verified from outside the app. Unauthenticated HTTPS verification completed:

| Page | Staging status | Unresolved `PENDENTE` occurrences |
| --- | --- | --- |
| `/privacy` | 200 HTML | 16 |
| `/terms` | 200 HTML | 18 |
| `/delete-account` | 200 HTML | 4 |

All three pages on `https://bookclub-api.vercel.app` returned 404. The usable
hosting origin for the staging build is `https://bookclub-api-staging.vercel.app`.
The current source copies in this mobile repository now include the operator name,
email, and proposed canonical paths; those edits have not changed the live backend.


## Publication blockers

1. **The served pages explicitly say not to publish.** `privacy.content.ts:7`,
   `terms.content.ts:7`, and `deletion.content.ts:7` each render
   `MINUTA — NÃO PUBLICAR AINDA`; the shared renderer adds `MINUTA PARA
   REVISÃO` at `src/modules/legal/legal.views.ts:66` and labels the document
   title with `Minuta` at line 9. The routes also use `noindex`/`nofollow`
   (`legal.routes.ts:21-23`, `legal.views.ts:8-9`); search indexing is not the blocker. Replace the preview shell,
   remove all editorial warnings, set the effective date, and verify the final
   HTTPS origin before using any route as a store URL.

2. **Operator identity and contact are still visibly missing.** The privacy
   controller identity, business/address details, and contact remain
   `PENDENTE` at `privacy.content.ts:11-12`; terms repeats operator, contact,
   canonical URL, legal address, and jurisdiction placeholders at
   `terms.content.ts:8,31-33`; deletion still has a placeholder email and no
   `mailto:` at `deletion.content.ts:12-14`. Insert the supplied name and
   `bookclub.global.contact@gmail.com`, then confirm whether a company/CNPJ,
   postal address, and jurisdiction are applicable rather than inventing them.
   Test that mailbox from outside the app and retain an operational owner and
   backup/escalation arrangement.

3. **Privacy facts needed for a final version remain unverified.** The database
   vendor and backups are explicitly pending at `privacy.content.ts:33-34`;
   cross-border destinations and transfer mechanism are pending at line 44;
   retention for sessions, logs/events, support, and backups is pending at line
   45. The implementation evidence confirms only PostgreSQL with a runtime
   configured origin and does not establish a managed vendor or country
   (`docs/legal/data-inventory.md:48`), and warns that Inngest step results may
   be retained (`:49`). Resolve these against the deployed configuration and
   vendor contracts before replacing the placeholders.

4. **The Firebase disclosure cannot be finalized from source alone.** The
   policy correctly leaves verification pending at `privacy.content.ts:35`.
   Android includes Firebase Messaging and declares notification permission, but
   `PushTokenSynchronizer.kt:11-29` defers Bookclub server upload while
   `BookclubMessagingService.kt:16-20` still receives and stores token changes
   locally. The repository explicitly says the final configured artifact and
   SDK behavior must be inspected (`docs/legal/data-inventory.md:50`). Verify
   the release build/configuration and update the policy and store disclosures
   to match what Firebase and Bookclub actually receive.

5. **The age/audience position is unresolved.** The privacy policy leaves the
   audience and minor-data handling pending at `privacy.content.ts:58-59`, and
   terms leaves the same decision unresolved at `terms.content.ts:10-11`.
   Choose wording that matches the actual signup controls and likely access;
   do not publish an unsupported 18+ restriction.

6. **Terms acceptance is described as future behavior.** Terms says users
   “deverá confirmar” the current terms but states that recording version and
   acceptance time is still pending (`terms.content.ts:9-11`). The page cannot
   represent this as an existing acceptance flow until the service and clients
   implement and verify it, or the text is rewritten to describe the current
   product accurately.

7. **The public UGC moderation controls are not complete.** The supplied user
   can be named as the moderation owner, but ownership alone does not create the
   missing controls. The terms document itself says the current contract has no
   general user/content report flow, moderation queue, content filter, or
   protection against abusive owners/admins (`terms.content.ts:19-26`). It also
   leaves response targets, escalation, appeal channel, retention criteria, and
   contact process pending (`terms.content.ts:28-33`). Current code only exposes
   owner/admin membership actions such as block, unblock, and remove
   (`src/modules/v1/clubs/club-memberships.policy.ts:10-15`); the runbook records
   the same readiness hold and missing report/queue controls
   (`docs/legal/moderation-runbook.md:8-22`). Do not publish a beta/community
   standard that implies these protections exist. Finalizing accurate legal text does not implement those controls. They remain
   a separate app-distribution readiness issue; implement and test the required
   reporting, blocking and moderation paths before external review.

8. **Deletion page operation and retention are not publication-ready.** The
   page accurately documents the in-app owner transfer/delete restriction, but
   email fulfillment timing, backup expiry, logs/events/support/provider
   retention, and the privacy URL remain pending (`deletion.content.ts:10-20`).
   The repository guidance also warns that token expiry is not deletion and that
   backup/provider behavior is unverified (`docs/legal/data-inventory.md:64-86`).
   Verify an external deletion request, owner-club exception handling, and the
   actual retention exceptions before using the deletion URL in store forms.

## Safest next action

Keep `/privacy`, `/terms`, and `/delete-account` marked as preview routes. Fill
the supplied name and email, resolve the deployment/provider/retention/audience
facts, decide whether the current UGC product is eligible for the intended beta,
and run one signed-out external verification of all three final URLs. Only then
remove the draft shell and update the mobile store/legal links to the same
version.
