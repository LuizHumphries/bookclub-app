# iOS club capabilities — master implementation plan

Status: Ticket #00 is complete for the pinned contract, deterministic checks, and transport decision; live health remains a Ticket #08 integration blocker
Prepared: 2026-08-23
Scope: iOS only; backend changes are dependencies, not part of these implementation tickets

## Outcome

Finish the iOS club-management surface already supported by the backend:

- issue and share invitation links;
- open an invitation link and prefill the join flow;
- list and revoke invitations;
- close and reopen a club;
- transfer club ownership;
- leave a club;
- withdraw a club reading;
- archive, unarchive, and delete a club book;
- pin the OpenAPI contract, generate a Swift client or record why generation is rejected, and detect contract drift automatically.

This is not ten unrelated UI tasks. They are one capability system with four shared rules:

1. The checked-in OpenAPI snapshot defines transport shapes.
2. Server-returned `availableActions` defines what the current viewer may do.
3. Every destructive action uses one explicit confirmation and one stable mutation ID per user intent.
4. Every successful mutation updates from the server response and refreshes projections affected by side effects.

## Evidence from the current workspace

- The app is on commit `2a5d9d1` on `main`.
- There are uncommitted edits in `AppSettings.swift`, `AppShellView.swift`, `ClubsView.swift`, `ContentView.swift`, `LibraryModels.swift`, and `BookclubTests.swift`. They implement most of invitation sharing and invitation-link routing. Do not overwrite or discard them.
- Those local edits pass the documented `build-for-testing` command in the Staging configuration.
- The adjacent backend checkout is clean at deployed revision `4726b2049ec22b2beb1b27157e144e47d3ed26ed`; backend `main` remains five commits behind it.
- GitHub deployment `6054100477` in environment `Production – bookclub-api-staging` is successful and names that same full SHA.
- The deployed revision's OpenAPI SHA-256 is `cb58d7ca40f11bc002077f170f34bd98f5a22c0bd8f97dca734de4986292251b`.
- The deployed revision returns nullable `shareUrl`, serves `/invite`, and can serve `/.well-known/apple-app-site-association` when `APPLE_TEAM_ID` is configured.
- Staging `/v1/health` returned HTTP 500 on 2026-08-24; this is a live integration blocker for Ticket #08, not a blocker for deterministic contract checks.
- `app-android/` and `app-web/` are currently empty. iOS is the only implemented application, so this initiative has no parallel product surface to update; the shared contract and design-system decisions remain the future source for those platforms.
- The pinned OpenAPI from deployed revision `4726b2049ec22b2beb1b27157e144e47d3ed26ed` has 47 paths, 416 object schemas, 369 nullable schemas, and zero reusable schemas under `components.schemas` (schema-node metrics). This makes client generation a measured decision gate, not a moving-branch dependency.
- The Swift generator spike is recorded in [`docs/decisions/2026-08-24-ios-contract-transport.md`](../../decisions/2026-08-24-ios-contract-transport.md): generation and clean build succeed, but unsupported nullable schemas omit required fields such as `shareUrl`, so the generated client is deferred and the handwritten transport remains in use.
- `ClubsView.swift` is already more than 4,000 lines and contains transport models, the service, and UI. New feature views belong in focused files; do not keep growing the monolith.

## The high-leverage decision

Publish and pin the contract before adding more UI. The current local iOS changes expect `shareUrl`, but backend `main` still publishes the older response without it. Merging the iOS code first would make the app depend on an unversioned branch and would make a generated client disagree with the handwritten model.

Generated transport types must remain behind `ClubService` or an equivalent domain facade. SwiftUI views must not import or name generated OpenAPI response types. This preserves the current screen architecture even when generated names change.

## Delivery order

| Order | Ticket | Why it is here |
|---|---|---|
| 0 | [Contract publication, generation spike, and drift checks](00-contract-foundation.md) | Blocks every transport change and resolves the `shareUrl` mismatch. |
| 1 | [Finish invitation sharing and received-link routing](01-invitation-links.md) | Mostly implemented in the dirty worktree; finish and harden it before building invitation history. |
| 2 | [List and revoke invitations](02-invitation-management.md) | Reuses the invitation models and cleanly separates durable metadata from the one-time token. |
| 3 | [Close and reopen a club](03-club-lifecycle.md) | Establishes server-action gating and the refresh pattern for mutations with broad side effects. |
| 4 | [Transfer ownership](04-ownership-transfer.md) | Must exist before the owner can complete the leave journey. |
| 5 | [Leave a club](05-leave-club.md) | Uses the ownership flow as the owner's prerequisite and must also work for blocked non-owners. |
| 6 | [Withdraw a club reading](06-reading-withdrawal.md) | Completes the reader-owned lifecycle while preserving the personal ReadingRecord. |
| 7 | [Archive, unarchive, and delete a club book](07-club-book-management.md) | Handles `CLUB_BOOK_IN_USE` honestly: any ClubReading reference blocks deletion, even after withdrawal, so archive is the supported fallback. |
| 8 | [Cross-feature verification and release gate](08-verification.md) | Verifies role, state, link, security, contract, and side-effect matrices together. |

Do not execute tickets out of order unless every listed blocker in that ticket is already satisfied.

## Current area status

| Area | Current status | Completion ticket |
|---|---|---|
| Share invitation | Partially implemented and compiling; consumes `shareUrl` with token fallback | #01 |
| Open received invitation | Parser and pending-token flow partially implemented and compiling; Associated Domains and full state matrix remain | #01 |
| List invitations | Not implemented | #02 |
| Revoke invitation | Not implemented | #02 |
| Close club | Endpoint only | #03 |
| Reopen club | Endpoint only | #03 |
| Transfer ownership | Endpoints only | #04 |
| Leave club | Endpoint only | #05 |
| Withdraw club reading | Endpoint only | #06 |
| Archive/unarchive ClubBook | Endpoints only | #07 |
| Delete ClubBook | Endpoint only | #07 |
| Versioned contract/client drift | Missing from app repository | #00 and #08 |

## Rules every executor must follow

1. Read `AGENTS.md`, `CONTEXT.md`, `app-ios/AGENTS.md`, `design-system/CLAUDE.md`, `design-system/foundations.md`, `design-system/components.md`, and `design-system/platforms/ios.md` before touching product code.
2. Run all Xcode commands from `app-ios/`.
3. Inspect `git status --short` before editing. Preserve unrelated and pre-existing changes.
4. Never manufacture a request or response shape from this prose. Open `contracts/bookclub-api-v1.openapi.json` and find the operation by `operationId`.
5. Stop immediately if the checked-in contract disagrees with the endpoint deployed to Staging. Fix or republish the contract first.
6. Use `availableActions` as the UI authorization hint. Role and state may be used only where the contract exposes no action list. The server remains authoritative after a race.
7. Branch on stable API error `code`, never on human-readable `message`.
8. Preserve unknown action, status, outcome, and error raw values. A new backend value must not make an entire response undecodable.
9. Generate one `clientMutationId` for one confirmed user intent. Retain it across connectivity retries with the identical payload. Do not generate a new ID inside every retry.
10. Do not optimistically remove or mutate destructive resources. Wait for a successful response, then update from that response or refresh.
11. Treat invitation and authentication tokens as secrets. Never log, persist, add to analytics, include in test screenshots, or store in navigation restoration.
12. Put all visible copy in `BookclubCopy`, in English and Brazilian Portuguese. Put no string literal in a view.
13. Use existing design tokens and components. Destructive confirmation is a `Sheet`, names the object, and explains the real consequence.
14. Add every new `.swift` file to `Bookclub.xcodeproj/project.pbxproj`; the project is hand-authored and does not discover Swift files automatically.
15. After each small step, run the narrow unit tests. At the end of every ticket, run both documented build commands.

## Required mutation behavior

| Mutation | Immediate server result | Required client refresh |
|---|---|---|
| Revoke invitation | Updated Invitation | Replace that list row; no full club reload is normally needed. |
| Close club | Updated Club | Reload Club, memberships, ClubBooks, and ClubReadings; reload `LibraryStore` because active ClubReadings become withdrawn. |
| Reopen club | Updated Club | Reload Club detail and `LibraryStore` to refresh actions and summaries. |
| Transfer ownership | Club plus previous/new owner Memberships | Apply returned objects, then reload detail because many `availableActions` arrays changed. |
| Leave club | `204` | Forget the snapshot, remove the club from `LibraryStore`, dismiss detail. |
| Withdraw ClubReading | Updated ClubReading | Replace reading, refresh club snapshot and summaries; do not alter the personal ReadingRecord. |
| Archive/unarchive ClubBook | Updated ClubBook | Replace it, then refresh snapshot and policy counts. |
| Delete ClubBook | `204` | Remove it, dismiss its vault if open, then refresh snapshot and summaries. |

## Definition of done for the complete initiative

- Every operation in the scope is traceable to an OpenAPI `operationId`.
- Owner, admin, active member, and blocked member see only server-supported actions.
- Open and closed club states render coherent, race-safe controls.
- The one-time invitation token exists only in ephemeral memory and only the issue/replay response can be shared.
- A received link works when the app is cold, warm, signed in, signed out, and after session restoration.
- Ownership transfer unlocks the old owner's leave action without fabricating local permissions.
- ClubBook deletion explains and survives `CLUB_BOOK_IN_USE`.
- Withdrawing a ClubReading leaves personal progress, notes, and rating intact.
- The checked-in OpenAPI snapshot is reproducible, generated output is deterministic if adopted, and CI detects both stale generated code and upstream contract drift.
- `build` and `build-for-testing` pass in Staging.
- Manual Staging QA in ticket #08 passes without tokens appearing in logs or persisted state.

## Principal risk

Raw action strings have already changed (`close` versus `close_club`), and the invitation response changed shape between backend branches. Beginning with the pinned snapshot and facade makes those mismatches explicit before later screens depend on them.
