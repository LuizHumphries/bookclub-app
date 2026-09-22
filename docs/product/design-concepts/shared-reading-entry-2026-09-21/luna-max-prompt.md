# Luna max implementation prompt: Shared Reading entry and management split

You are Luna (`gpt-5.6-luna`) at **max** reasoning effort. Implement the Shared
Reading entry change in the existing Bookclub repository. Work in the current
working tree after inspecting it carefully. The working tree already contains
related, intentional changes in iOS, Android, copy, tests, fixtures, and the
screen matrix. Preserve those changes and extend them; do not reset, discard,
revert, or overwrite unrelated user work.

The intended user experience is:

- The current selected-book card remains one compact editorial card with the
  book image fading across the right and bottom, a tappable book body, and a
  bottom footer that always opens the Club book collection.
- When the viewer has the exact server-returned pending Shared Reading
  participation, tapping the book body opens the existing participant choice
  sheet directly. The choice is between the eligible current personal Reading
  (primary) and Start fresh (secondary), with existing other-cycle and deadline
  behavior preserved.
- Once the viewer is linked, tapping the book body opens the existing Club book
  detail/vault route. A missing personal link is never treated as pending.
- The separate Shared Reading row currently inside the selected card is removed.
  Owner/Admin management becomes a dedicated entry outside the card on Club
  detail, available independently of the manager’s own participation and before
  the manager links a Reading. Members retain a secondary read-only round
  details entry in the Club overflow and never receive round-management
  controls.

The four generated images in this folder — `01-pending-card.png`,
`02-reading-choice.png`, `03-linked-owner.png`, and
`04-reading-management.png` — are illustrative references only. The exact
current component geometry and token contract are authoritative. The image
generation record is in [`image-generation-prompts.md`](image-generation-prompts.md).

## Read and preserve the repository authority first

Before editing, read the relevant parts of:

- `AGENTS.md`, `app-ios/AGENTS.md`, and `app-android/AGENTS.md`.
- `CONTEXT.md`, especially the task-scoped UI/product, Shared Reading/domain,
  transport, and idempotency sections.
- `docs/product/README.md` and the current working-tree rows for
  `club.detail`, `club.shared-reading`, and `club.vault` in
  `docs/product/screen-matrix.md`.
- The current working-tree sources and tests listed below.
- `design-system/design-tokens.json`, `design-system/foundations.md`, and
  `design-system/components.md` as needed for the existing card/button/sheet
  contract.

Inspect `git status` and the relevant `git diff` before making changes. Treat
the current iOS implementation as product-behavior authority, the versioned
OpenAPI contract as transport authority, and the design-system token file as
visual-token authority. Do not use generated pixels to choose spacing, font
sizes, cover fractions, masks, corner radii, or button geometry.

## Exact implementation surfaces

Start with these existing definitions rather than inventing parallel models or
routes:

- `app-ios/Bookclub/ClubsView.swift`
  - `ClubDetailView` (around the current `~3974` section), its `clubToolbar`
    (around `~4979`), and `detailContent` (around `~5179`).
  - `SharedReadingClubBooks` (around `~6013`) and
    `SharedReadingSelectedBookCard` (around `~6236`).
  - `ClubBookParticipationPresentation` (around `~5858`), including its
    current distinct `.pending` state from the working tree.
  - `ClubAccess.canManage(role:)` near the top of the file. Its current
    definition means **Owner or Admin**, and is the authority for the word
    “owner” in this task. Do not reduce this to owner-only or invent a new role
    check.
- `app-ios/Bookclub/SharedReadingSelection.swift`
  - Reuse `SharedReadingParticipantSelectionSheet` and
    `SharedReadingParticipantSelectionOptions`. Do not create a second pending
    selection sheet or a parallel `Start fresh`/`Use existing` flow.
- `app-ios/Bookclub/SharedReadingView.swift`
  - Preserve `sharedReadingRoundNeedsParticipantSelection`,
    `sharedReadingSelectionMutationKey`, `presentParticipantSelectionIfNeeded`,
    the current `select` implementation, load-generation fences, and the
    server-response installation path.
- `app-ios/Bookclub/ClubDetailLifecycle.swift`
  - Preserve coherent viewer/roster membership checks and
    `ClubDetailSurfaceCapabilities`; mutation entries must fail closed while a
    refresh is in flight and on contradictory/unknown capability data.
- `app-ios/Bookclub/ClubContractTransport.swift`
  - Preserve `APISharedReadingRound`, `SharedReadingRoundState`, and the typed
    operations `listSharedReadingRounds`, `createSharedReadingRound`, and
    `selectPendingClubReading`.
  - `ClubReadingSelection` is the existing `start_new` / `import_existing`
    contract. Do not change the OpenAPI shape.
- `app-ios/Bookclub/ClubVaultView.swift` and `app-ios/Bookclub/LibraryModels.swift`
  - Preserve the working-tree behavior that a pending ClubReading is not a
    personal library connection and that vault pending entry points use the
    existing participant flow.
- Android parity already exists in
  `app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt`,
  `SharedReadingScreen.kt`, and `PersonalBookScreen.kt`, with coverage in
  `app-android/app/src/test/java/com/bookclub/app/ui/ClubBookParticipationPresentationTest.kt`.
  Port the same information hierarchy and state semantics with native Compose
  components. Do not copy iOS chrome literally.
- Copy changes belong in `app-ios/Bookclub/AppSettings.swift`; Android reads
  the generated catalog through `ProductCopy`. Regenerate
  `fixtures/product/copy-catalog.json` from iOS copy after changing
  `BookclubCopy`, and update parity fixtures rather than editing generated
  output by hand.

## Card behavior and routing

Keep `SharedReadingSelectedBookCard` visually equivalent to the current source:

- Keep `BookclubCard(padding: 0)` and its three visual regions: tappable hero,
  divider, and full-width collection footer.
- Keep the hero title/author/timing layout, normal text colors, intrinsic
  height, Dynamic Type reflow, and the existing
  `BookclubSelectedBook` geometry (`textTrailingInset`, `coverWidthFraction`,
  `accessibleCoverHeight`, `leadingFade`, and `bottomFade`). The cover remains
  decorative, has no hit testing, and is hidden from accessibility.
- Keep the footer text from `copy.sharedReadingViewAllBooks` and its existing
  count. It must always be the collection action, regardless of pending,
  linked, scheduled, suspended, resolved, or manager state. It has no chevron.
- Remove the current separate `NavigationLink` row inside the card that opens
  `AppRoute.sharedReading`. Do not replace it with another card row, footer
  gate, or secondary chevron action.
- For an exact pending viewer, add a small in-hero localized hint such as
  “Choose your reading” / “Escolha sua leitura”. The hint is discoverability
  copy inside the hero, not a separate action row and not a replacement for the
  footer. Use a dedicated `BookclubCopy` key if the existing
  `sharedReadingLinkProgress` meaning does not match; never put literals in a
  view. Keep the hint out of linked and non-pending states.
- The hero body itself remains the tappable action. Give it an accessibility
  label/value/hint that explains the pending choice when pending and the Club
  book detail when linked. Preserve a 44pt minimum target and the existing
  press/reduced-motion behavior.

Resolve the hero action only from authoritative projections. Use this routing
table:

| Server projection | Book-body outcome |
| --- | --- |
| Current round is `.active`, the viewer membership matches, `ClubReading.lifecycle == "pending"`, and `outcome == nil` | Present the existing `SharedReadingParticipantSelectionSheet` directly from the Club detail context. Do not navigate through a management page or expose a second picker. |
| Matching viewer reading is linked (`lifecycle == "active"` or the existing linked/suspended projection) and has no terminal outcome | Call the existing Club book detail/vault route (`onOpenClubBook`). Suspended keeps the existing read-only Shared Reading guidance and never gains an activation mutation in Shared Reading mode. |
| Matching reading has a terminal/resolved outcome (`read`, `abandoned`, `withdrawn`, or `not_read`) | Preserve the existing terminal ClubBook presentation and actions. Do not offer a fresh Shared Reading link or treat it as an active personal reading. |
| No matching viewer reading, or a reading projection is missing | Open the Club book detail using the existing route. Never infer pending from a ClubBook being unlinked, from `origin == "club"`, or from a missing personal record. |
| Round is `.scheduled` | Do not auto-present participant selection. Preserve existing scheduled-round detail/management behavior; use normal ClubBook detail for the hero body unless an exact server-supported linked state says otherwise. |
| Round is `.unknown`, Club is closed/unknown, or the relevant poll/round projection is unavailable | Preserve current readable/error/retry behavior and fail closed. Do not start, select, or synthesize a pending state. |

The exact pending predicate is the one already present in
`sharedReadingRoundNeedsParticipantSelection`: active round, matching viewer
membership, pending lifecycle, and nil outcome. Keep that predicate shared by
the card, direct sheet presentation, Shared Reading route, and tests so the
card never disagrees with the route.

## Move management out of the card without creating a lockout

Add one dedicated **Manage shared reading** entry outside the selected-book card
on Club detail whenever a selected/current round exists. The visual concept
places it immediately below the card as an outlined/ghost native action; use
existing `BookclubButtonStyle` variants and tokens rather than adding a one-off
visual token. When there is no selected/current round, retain the existing
Club-detail manual/random/poll setup rows; history/details access may remain on
the current secondary route, and no duplicate management CTA is required.

Management entry rules:

- Show it to an active, coherent server-authorized Owner **or Admin** using the
  existing `ClubAccess.canManage(role:)` and the current Club open/membership
  capability rules. The entry must be available even if the manager has no
  linked personal Reading or has an exact pending reading. This prevents the
  manager from locking themselves out while waiting for their own participation
  choice.
- Route it to the existing `AppRoute.sharedReading(clubID)` and preserve the
  current `SharedReadingView` management flow. Do not create a second manager
  page or duplicate round state. The manual, random, and poll action rows for a
  no-round Club stay on Club detail in `SharedReadingClubBooks`; do not move or
  duplicate those setup CTAs onto `SharedReadingView`. Poll setup, voting, and
  manager poll cancellation remain on Club detail.
- Keep the existing Shared Reading route for round information and management:
  scheduled edit/start/cancel, active Extend/Finalize, finalized history, and
  loading/error/retry states. Do not invent a duplicate no-round setup CTA when
  the existing Club-detail action rows already provide setup.
- Members must not see manager actions. Give members a secondary **Shared
  Reading details** read-only entry in the Club toolbar overflow/menu (using
  existing native menu/navigation primitives) so round status/history remains
  reachable after the card row is removed. The route may retain the existing
  exact pending participant choice needed to link a Reading, but it must never
  expose create/edit/start/extend/finalize/cancel or manager poll controls to a
  member. If the product’s current member route is strictly read-only for a
  state, preserve that state and keep participant selection reachable only from
  the pending card body.
- Keep report/Club lifecycle/menu entries independent. Do not make a member’s
  details entry depend on personal participation, and do not hide the Owner/Admin
  manager entry because the viewer is unlinked.
- If Club or membership capability data is refreshing, contradictory, missing,
  closed, suspended, or unknown, use the existing fail-closed capabilities and
  readable content. Never enable a write based on a stale local role or on the
  absence of a personal Reading.

## Preserve all Shared Reading state semantics

`SharedReadingClubBooksPresentation.resolve` and the current route already
encode the intended state machine. Keep the precedence and presentation:

1. Active/scheduled/known current round selection.
2. Open advisory poll.
3. Loading while the first authoritative response is pending.
4. Recoverable unavailable/error with retry.
5. Manager selection (manual/random/poll) for an eligible Owner/Admin.
6. Member waiting state for a member with no selected round/poll.

Do not reinterpret “no chosen round” as “no UI”. Preserve the current manual,
random, poll, waiting, loading, and unavailable states. Preserve the existing
eligible book pool (available books absent from retained rounds), stable poll
shortlist, and server-side poll/round transaction behavior.

Apply the existing fail-closed behavior to these states:

- **Scheduled:** no automatic participant sheet; manager schedule controls stay
  on the route, and Start now continues to use the documented operation and API
  result.
- **Missing:** preserve manager selection or member waiting; no pending
  inference.
- **Unknown:** keep the state readable with the existing unavailable/retry
  treatment and suppress mutations.
- **Closed:** keep readable Club content and existing closed notice; suppress
  management/participation writes unless an exact existing capability allows a
  read-only route.
- **Suspended:** retain the existing Shared Reading notice; do not call
  `activateClubReading` in Shared Reading mode. Free Choice remains the place
  where Resume is offered.
- **Resolved/terminal:** preserve history and terminal ClubBook behavior; a
  resolved row never offers a second Club use.

The card body must not assume “unlinked” means pending. A pending reading is a
server-owned handoff that awaits `start_new` or `import_existing`; it is not a
zero-page active Reading and it is not a personal library connection. Keep the
working-tree changes in `ClubSnapshot`, `ClubBookParticipationPresentation`,
`LibraryStore.connectedClub(for:)`, `ClubVaultView`, and Android equivalents
that encode this distinction.

## Reuse the existing participant choice and transport protections

The participant sheet must keep the current product behavior from
`SharedReadingSelection.swift`:

- Show the selected book context, `sharedReadingParticipantTitle`, and
  `sharedReadingParticipantBody`.
- Prefer the matching current Reading/Paused/Completed record as the primary
  **Use my reading — {pages} of {total} pages** action. Preserve the existing
  pending-flow eligibility and deadline filtering exactly as implemented; do
  not broaden or narrow import eligibility based on an unverified assumption.
- Keep **Start fresh** as a secondary action with its explanatory detail. Do
  not add Continue, a duplicate confirmation, or a parallel sheet.
- Keep retry/error drafts in the sheet. Disable duplicate taps while the
  selection is in flight; closing remains disabled while the mutation is
  working.

Keep transport tied to the versioned OpenAPI operation IDs:

- Round creation remains `createSharedReadingRound`; schedule/lifecycle/poll
  operations remain the current typed operations.
- Pending selection remains `selectPendingClubReading` at
  `POST /v1/clubs/{clubId}/readings/{readingId}/select`, with the exact
  `start_new` or `import_existing` request shape and the server-returned
  `APIClubReading` response.
- Each new logical mutation creates a new `clientMutationId`. An ambiguous
  retry of the same intent reuses its ID; choosing a different record or
  changing the intent creates a new ID. Keep the current mutation key based on
  reading ID, selection, and record ID.
- Preserve `SharedReadingView`’s load-generation invalidation before a pending
  selection and again after the accepted response. A stale round GET must never
  restore pending after the server has accepted the link.
- Install the exact returned `APIClubReading` into the round, ClubService
  snapshot, LibraryStore refresh path, Club detail, vault, and Shared Reading
  route. Validate Club/round/reading identities before publishing. If a follow-
  up GET fails after a successful mutation, keep the accepted response visible
  and expose the existing recoverable error; never repost the accepted mutation.
- Keep server error codes mapped through localized catalog copy. Do not render
  server reason strings as product copy, and do not invent a transport fallback
  or OpenAPI operation.

## Bilingual copy, parity, and visual behavior

All new or changed product strings must live in `BookclubCopy` with English and
Portuguese values, then flow through the generated catalog and Android
`ProductCopy`. At minimum, cover the pending hero hint, Manage shared reading,
and member Shared Reading details labels. Reuse the current participant-sheet,
footer, status, retry, and deadline keys when their meaning is unchanged.

Keep Dynamic Type/font scaling, VoiceOver/TalkBack labels and hints, 44pt iOS
and 48dp Android targets, Reduce Motion, and native sheet/menu behavior. The
cover is decorative. The book body and footer must be separate accessible
actions with distinct labels. Do not let the management button collapse into
the card or replace the collection footer at large text sizes.

Port the same interaction and state contract to Android using native Compose
surfaces. Android may use Material equivalents for the outlined management
button, overflow menu, modal, and navigation, but it must preserve the same
information, action order, pending predicate, role capability, footer meaning,
and transport/idempotency semantics. Keep the existing Android pending state
and participant sheet changes in the working tree.

Update the affected `club.detail`, `club.shared-reading`, and `club.vault` rows
in `docs/product/screen-matrix.md`, the relevant
`fixtures/product/behavior-scenarios.json` cases, and copy catalog. Keep the
matrix explicit that the card footer is always collection, pending is distinct
from unlinked, and management access is independent of the manager’s own link.

## Acceptance checks

Add or update focused tests for the behavior, using existing test helpers and
without inventing an API mock that bypasses the typed transport. At minimum,
cover:

1. Exact active/pending viewer state opens participant selection from the card
   body; scheduled, missing, unknown, closed, suspended, terminal, and absent
   viewer-reading states do not infer pending.
2. A linked viewer opens Club book detail from the body, while the footer
   always opens the all-books collection and remains present in pending and
   linked states.
3. The pending hero hint appears only for the exact pending predicate and does
   not create an extra row or alter footer routing.
4. Owner and Admin with active coherent membership see the outside-card
   management entry even without a linked personal Reading; members do not see
   manager controls and retain the overflow details entry.
5. Role/state contradictions, refresh-in-flight capability, closed/unknown
   Club state, and missing server projections fail closed.
6. Existing no-round manager-selection/member-waiting/poll/loading/error state
   resolution remains unchanged.
7. Pending selection uses the primary current record, preserves other-cycle and
   deadline eligibility, prevents duplicate submissions, reuses a mutation ID
   only for the same retry intent, and installs the accepted server response
   despite a stale or failed follow-up load.
8. English and Portuguese copy/catalog parity and VoiceOver/TalkBack action
   labels cover body, footer, management, details, pending, retry, and deadline
   states.

Run the affected iOS tests/build from `app-ios/` using the commands in
`app-ios/AGENTS.md`, the affected Android checks from `app-android/`, and the
root parity audit after updating fixtures. Do not broaden checks unless a new
failure or unresolved concern justifies it. Report changed files, checks run,
and any unresolved limitation. This prompt authoring pass itself makes no
runtime changes and runs no build or test.
