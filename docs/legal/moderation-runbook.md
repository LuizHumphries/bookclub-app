# Moderation runbook — Bookclub beta

> **OPERATIONAL DRAFT — DO NOT PUBLISH.** This runbook describes the minimum
> human process for a beta that exposes member content. It does not establish
> that any control is implemented, staffed, or automated. Replace every
> `PENDING` value with an owner-approved fact before enabling external testing.

## Readiness hold

External TestFlight submission is blocked until the app and service provide:

- contextual reporting for visible content and users;
- effective blocking, including protection from abusive owners or administrators;
- a restricted moderation queue with removal/quarantine and suspension actions;
- a published, monitored contact channel and an appeal path; and
- tested account deletion and evidence-retention behavior.

The current client has owner/admin member actions (block, unblock, remove) and
password-confirmed account deletion. It does not establish general member
reporting, a moderation queue, automated filtering, or protection from abusive
owners/admins. Do not describe any of those as available until separately
implemented and verified.

## People, access, and targets

- **Operational owner:** `Luiz Gustavo Humphries de Araujo Frota`.
- **Backup owner:** `PENDING — named person or team`.
- **Urgent safety escalation:** `PENDING — monitored channel and escalation
  recipient`.
- **Normal first response target:** `PENDING — achievable hours/business days`.
- **Urgent first response target:** `PENDING — achievable target`.
- **Removal/suspension target after confirmation:** `PENDING — target`.
- **Appeal response target:** `PENDING — target`.
- **Coverage and timezone:** `PENDING — operating hours and out-of-hours plan`.

Grant queue access only to the named moderators. Record grants and removals in
the operator's access log. Never place passwords, bearer tokens, invitation
tokens, authentication links, or raw user credentials in a report or ticket.

Public contact confirmed by the operator on September 5: `bookclub.global.contact@gmail.com`.
No test message has been sent by this agent; delivery and response coverage remain unverified.

## Intake and triage

Every report should receive a stable report ID and record, at minimum:

1. reporter account ID and contact route, separately from any public content;
2. target user/content ID, club ID where relevant, and the exact product
   surface;
3. category and free-text reason;
4. report creation time, current status, assigned moderator, and all decisions;
5. a minimal evidence reference or snapshot with access restrictions; and
6. deletion/retention status and appeal linkage.

The intake service should acknowledge receipt without exposing the reporter to
the target. A failed request must be retryable without creating a duplicate.
The API schema, duplicate key, abuse rate limit, and acknowledgement copy are
`PENDING — implement and verify`.

Triage statuses:

`new` → `assigned` → `needs-review` → `actioned` or `no-action` → `appeal`
(`closed` after appeal or expiry).

For each report, the moderator should:

1. confirm the reporter can access the target and that the evidence is relevant;
2. assess immediate risk and preserve only the minimum evidence needed;
3. apply an interim restriction when necessary to prevent ongoing harm;
4. compare the content and behavior with the published community standards;
5. record the decision, reason, scope, moderator, and timestamp; and
6. notify the reporter of the outcome or status when safe and appropriate.

Threats, suspected child sexual exploitation, credible imminent harm, or other
legally urgent material follow **PENDING — legal/safety escalation procedure**.
Do not investigate beyond the access needed to make the immediate safety
decision.

## Actions

Available actions must be explicit and reversible where practical:

- no action with a recorded reason;
- content visibility restriction or quarantine;
- content removal;
- interaction or invitation restriction;
- user block;
- time-limited or indefinite account/club suspension; and
- escalation to the operator, counsel, or emergency channel.

The service must enforce actions server-side and refresh cached client
projections. A mail link, keyword blacklist, or moderator promise is not a
replacement for an in-product report/block path. **No automated content filter
is currently established.** If a future classifier or pre-publication filter is
added, its scope, false-positive handling, human review, and disclosure require
a separate decision; this runbook must not imply that one exists.

## Appeals

The person affected by a removal, restriction, or suspension should receive a
clear appeal route unless disclosure would create a safety or abuse risk. The
appeal must have its own ID, identify the original decision, accept new context,
and be reviewed by a different moderator when staffing permits.

- Appeal channel: `PENDING — URL or in-app route`.
- Appeal eligibility and deadline: `PENDING`.
- Independent reviewer: `PENDING`.
- Decision notice and finality rules: `PENDING`.

Do not disclose reporter identity or protected evidence in an appeal response.

## Evidence, retention, and account deletion

Collect the minimum content needed to decide a report. Define separate schedules
for open reports, closed reports, removed-content references, suspension history,
appeals, audit records, backups, and provider logs:

- Evidence retention: `PENDING — duration/criteria and legal basis`.
- Closed report retention: `PENDING`.
- Audit record retention: `PENDING`.
- Backup expiry and restore handling: `PENDING`.
- Service/provider regions and subprocessors: `PENDING`.

When an account deletion request is accepted, remove or anonymize report fields
that are no longer needed and unlink personal content where the product contract
permits. Preserve only the minimum evidence required for safety, fraud,
security, legal obligation, or an unresolved appeal, and document the reason and
expiry. Do not promise immediate deletion from backups, logs, email, job
history, or moderation records until those systems have been verified.

The account-deletion flow must remain distinct from report closure and must not
erase another member's lawful safety record without an approved retention rule.
The exact deletion job, vendor propagation, and requester notice are
`PENDING — implement, test, and align with the privacy policy`.

## Drill before external submission

Run a disposable staging drill with two ordinary accounts and one owner/admin:

1. report visible objectionable content and a user;
2. confirm receipt, deduplication, restricted queue access, and evidence limits;
3. triage, quarantine/remove, block, and suspend according to the standards;
4. verify the server response and client refresh across another device/session;
5. submit and resolve an appeal with a separate reviewer;
6. delete the reporter and target test accounts, then verify the documented
   retention exceptions; and
7. record build, API deployment, timestamps, outcomes, and unresolved defects.

Do not invite friends or submit the external TestFlight build if this drill
cannot be completed with the published controls and the named operational
owners.
