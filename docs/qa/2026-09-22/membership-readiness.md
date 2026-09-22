# Membership and store-payment readiness

This document is a decision and dependency gate for a possible paid Club
membership. It describes work that must happen before implementation. It does
not describe a live subscription, entitlement, purchase flow, or billing
integration.

## Current product and API boundary

The current release supports private Clubs, Club Books, invitations,
Memberships, Club Readings, Shared Reading, and Past Reads. The checked-in
OpenAPI contract contains Club membership operations, but no purchase,
subscription, receipt, entitlement, restore, or store-notification operation.
Neither native client contains StoreKit, Play Billing, Stripe, purchase, or
entitlement code. The future `Pro` concept in the backend context is explicitly
not a current plan, entitlement, authorization source, or dormant MVP field
(`bookclub-api/CONTEXT.md:305-311`).

The authoritative current free-policy values come from the adjacent API policy
at commit `465e362`, the separate local source file
`bookclub-api/src/modules/v1/clubs/clubs.policy.ts` (lines 14-22). That adjacent
checkout is outside this repository and this QA pack; recapture or verify it
before relying on the historical policy values.

| Scope | Current policy | Consequence for a future paid design |
| --- | --- | --- |
| User-owned Open Clubs | At most 2 | The paid-capacity direction belongs to the Club owner; decide whether and how paid owner capacity changes this limit. |
| Total Memberships per User | At most 2 | Decide whether paid capacity changes joining capacity, owning capacity, or both. |
| Membership seats per Club | 5, including Owner and blocked Memberships | Decide whether a paid owner increases seats and how a downgrade behaves when occupied seats exceed the free limit. |
| Available Club Books | 4; Archived and Past Read books do not consume this space | Decide whether paid value includes collection capacity, and preserve the existing archive/Past Read semantics. |

An Invitation does not reserve a seat. A Closed Club stops consuming the Open
owned-Club limit while its Owner Membership continues to consume one total
Membership place. An Owner cannot leave, be removed, or be blocked; ownership
must be transferred or the Club must be deleted. These rules come from the
backend domain context and must be part of any downgrade or account-deletion
design (`bookclub-api/CONTEXT.md:262-310`).

The client context still contains older five-Club/ten-Membership figures
(`CONTEXT.md:497-507`), and the current iOS teaser says that the free limit
includes two Clubs whether created or joined (`app-ios/Bookclub/AppSettings.swift:879-893`).
Neither is an entitlement contract. Before paid work starts, reconcile that
copy and documentation with the server policy and the final product decision.

## Store and rights boundary

For digital access delivered inside an app, classify the product against the
current store rules before choosing an implementation. Apple in-app purchase
and Apple Pay are different products: Apple Pay is not a substitute for the
App Store digital-purchase path. Android's corresponding digital-purchase
rail is Google Play Billing. This is a product and store-review decision, not a
blanket statement about every payment use case.

The audit references to review are Apple’s [App Store Review
Guidelines](https://developer.apple.com/app-store/review/guidelines/#in-app-purchase),
[Apple in-app purchase resources](https://developer.apple.com/in-app-purchase/),
Google Play’s [Payments policy](https://support.google.com/googleplay/android-developer/answer/9858738?hl=en),
[Play Billing security](https://developer.android.com/google/play/billing/security),
and the [subscription lifecycle](https://developer.android.com/google/play/billing/lifecycle/subscriptions).
They are review inputs; this document does not make a legal determination.

Google Books also requires a separate prepayment review. Its [Fees
terms](https://developers.google.com/books/terms) describe a separate
agreement or written permission before charging for access, and its [branding
guidance](https://developers.google.com/books/branding) describes attribution
and prominent links. The audit found no verified attribution in the native
Search source/assets. That is an approval and rights gate, not proof that
permission is absent or that a legal violation exists.

## Decisions required before contract design

1. **Capacity and payer.** The backend establishes the commercial direction:
   future paid capacity belongs to the Club Owner. Decide the exact account and
   per-Club scope, how a payer maps to an Owner, and which limits it changes:
   Open owned Clubs, total joined Memberships, seats, available Club Books, or
   a deliberately smaller set.
2. **Tier and value.** Define the free and paid limits, price/display currency,
   trial or no trial, eligible regions, renewal period, and whether the paid
   value is per account, per owner, or per Club. Do not encode “more Clubs” as
   the product definition until this decision is recorded.
3. **Downgrade and ownership.** Decide what happens when renewal fails,
   cancellation takes effect, a refund arrives, or a paid owner changes
   accounts. Existing Clubs, active rounds, Invitations, occupied seats,
   available books, and reading history must remain explainable. Decide whether
   an over-limit Club becomes read-only, remains usable until a cleanup action,
   or follows another server policy. Preserve the current Owner-transfer and
   account-deletion constraints.
4. **Account linking and restore.** Define how a store transaction maps to a
   Bookclub account, how same-store Restore Purchases works after reinstall,
   and how server-authoritative access is refreshed after Bookclub login on the
   other platform. A StoreKit restore cannot restore a Google Play transaction,
   and Play Billing restore cannot restore an App Store transaction. Define how
   an account switch prevents one reader's entitlement from appearing on
   another account. The server must remain authoritative after verification.
5. **Lifecycle authority.** Define the states needed for pending, active,
   grace, hold, expired, refunded, revoked, and disputed purchases, plus the
   source and ordering rules for store notifications. Define how duplicate and
   out-of-order events converge to one entitlement state. For Google Play,
   acknowledge the purchase only after server verification and entitlement
   grant according to the approved integration; do not treat local purchase
   callbacks as permanent access.
6. **Privacy, legal, and release.** Confirm the final privacy/terms language,
   transaction data and retention, support/refund route, tax and merchant
   responsibilities, production API origin, store accounts, signing, and
   release configuration. Account deletion must define how paid access is
   represented and provide manage-subscription guidance; deleting a Bookclub
   account is not automatically the same action as cancelling a store
   subscription. The current iOS release boundary still points at staging and
   is not a production distribution configuration
   (`app-ios/AGENTS.md`).

## Dependency order

| Stage | Required output | Exit condition |
| --- | --- | --- |
| 0. Existing release quality | Resolve the current P1 client bugs, privacy/terms URL gate, and payment-adjacent transport/recovery blockers recorded in this QA pack | The existing product release gate is green before collecting payment or presenting a paid upgrade. |
| 1. Product decision | Capacity matrix, tier/value, payer subject, downgrade and ownership rules | Product owner signs the cases in the decision list above. |
| 2. Rights and store review | Store classification, merchant/store configuration, Google Books rights and attribution disposition, privacy/terms updates | Review records identify the allowed rails and required disclosures. |
| 3. Backend contract | Versioned purchase/verification, entitlement, restore, lifecycle, and capability projections with idempotency and authorization | OpenAPI and API policy define every state and error; no client guesses entitlement. |
| 4. Server implementation | Verified transaction processing, account linking, notification reconciliation, acknowledgment, audit/retention rules | Replay, out-of-order, refund, account-switch, and downgrade probes converge deterministically. |
| 5. iOS-first client | StoreKit adapter, server refresh, capability projection, purchase/restore/pending/error UI, copy catalog | iOS tests and native English/Portuguese flows pass against the versioned contract. |
| 6. Android parity | Play Billing adapter and native equivalent states | Android mirrors iOS meaning, transport, accessibility, and lifecycle outcomes. |
| 7. Release verification | Store sandbox tracks, production-like API, legal URLs, deletion/manage-subscription paths, localized pricing | Store review and release checks pass without staging or test grants leaking into production. |

## Required lifecycle acceptance cases

The eventual implementation plan must cover these cases against a stateful
server contract. A successful store callback alone is insufficient evidence of
an entitlement.

| Area | Acceptance cases |
| --- | --- |
| Purchase | Success, user cancellation, pending/deferred purchase, invalid product, duplicate purchase, and app termination during purchase. |
| Transport | Network loss before receipt submission, after receipt submission, retry with the same idempotency key, timeout with unknown outcome, and a server error that leaves local state recoverable. |
| Restore and identity | Same-store restore after reinstall, server-authoritative access after Bookclub login on the other platform, account switch before/after refresh, signed-out purchase result, and no entitlement leakage between accounts. |
| Lifecycle | Renewal, grace period, billing hold, expiry, refund, revoke, dispute, duplicate notification, out-of-order notification, notification replay, and Google purchase acknowledgement only after verification/grant. |
| Capacity | Free-to-paid, paid-to-free, occupied Club at the free cap, active round/poll, open Invitation, Closed Club, available-book cap, ownership transfer, account deletion, and manage-subscription guidance without implying that deletion cancels a store subscription. |
| User experience | Localized price and status, accessibility labels/actions, pending and retry states, receipt/support handoff, and copy that distinguishes payment state from Club capability state. |

## External prerequisites versus local implementation gaps

| Classification | Current item | Owner/next step |
| --- | --- | --- |
| External decision | Tier, price, payer, capacity, downgrade, and ownership policy | Product decision before OpenAPI design. |
| External approval | Apple/Google store classification and merchant configuration | Release/product owner with current store review. |
| External rights | Google Books fees permission/agreement and attribution links | Rights/product review before charging for access. |
| External release | Production origin, signing, legal URLs, support/refund process, and store sandbox/production setup | Release/operator work. |
| Local contract gap | No purchase, entitlement, restore, or store-notification operations in OpenAPI | Backend contract and policy work. |
| Local client gap | No StoreKit, Play Billing, purchase UI, entitlement projection, or lifecycle tests | iOS-first implementation after the contract. |
| Local verification gap | No native purchase lifecycle run against a stateful verified backend | Platform sandbox and integration test work after implementation. |

The companion implementation prompts are in
[`future-feature-prompts.md`](future-feature-prompts.md). Until the decisions,
rights review, and versioned contract exist, preserve the current free policy
and do not add purchase UI or test-only entitlement branches to either client.
