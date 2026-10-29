# iOS product mirror

The current SwiftUI implementation under `app-ios/Bookclub/` is the source of truth for
Bookclub behavior, information order, copy, navigation, and state. The canonical visual-token and
component contract is [`../design-tokens.json`](../design-tokens.json); this document maps that
contract to native SwiftUI. It does not overrule a view's product behavior. The exhaustive route,
state, action, permission, and modal inventory lives in `docs/product/screen-matrix.md`.

## Source map

| Concern | Canonical iOS implementation |
| --- | --- |
| App lifecycle and dependency construction | `BookclubApp.swift` |
| Session restoration and auth gate | `ContentView.swift`, `AuthSession.swift` |
| Tabs and navigation paths | `AppShellView.swift` |
| Product copy, language, and theme settings | `AppSettings.swift` (`BookclubCopy`) |
| Runtime token mirror and shared components | `BookclubTheme.swift` (mirrors `design-tokens.json`) |
| Home | `HomeView.swift` |
| Library and search | `LibraryView.swift`, `SearchView.swift`, `LibraryModels.swift` |
| Personal book and reading records | `UserBookView.swift` |
| Clubs, invitations, members, readings, Shared Reading, and vault | `ClubsView.swift`, `SharedReadingView.swift`, `SharedReadingSelection.swift` |
| Account and destructive account actions | `AccountView.swift` |
| HTTP semantics | `APIClient.swift`, `APIModels.swift`, `APIContract.swift` |
| Secure bearer token | `KeychainTokenStore.swift` |
| Runtime environment and app-link host | `AppConfiguration.swift` |

When two sources appear to disagree, use this order:

1. The rendered/stateful behavior in the current iOS view and its model/service.
2. The iOS tests that exercise that behavior.
3. The versioned OpenAPI contract for transport shapes and operation IDs.
4. `docs/product/` and this design mirror.

Documentation and Android are defects when they disagree with steps 1–3.

## Theme mirror

`design-tokens.json` owns every cross-platform visual value. `BookclubTheme.swift` contains the
iOS runtime realization in one place; Android mirrors the rendered values, including both color
schemes. No feature view may add a competing visual literal.

| Primitive | Swift symbol |
| --- | --- |
| Semantic colors and fixed brand gradient | `BookclubColor`, `LinearGradient.bookclubHype` |
| Stable content accents | `BookclubAccent` |
| Inactive Club-tape saturation | `BookclubEmphasis.clubTapeInactiveSaturation` = `0.45` |
| Five-rung rating colors | `BookclubGrade` |
| Reading milestone fill using existing semantic/accent colors | `BookclubReadingProgress` |
| In-progress achievement art | `BookclubMotion.badgeInProgressSaturation` = `0.30`, `badgeInProgressOpacity` = `0.80`; no earned sheen |
| Locked achievement art | grayscale, `BookclubMotion.badgeLockedOpacity` = `0.64` |
| Spacing, sizes, radii, and icon sizes | `BookclubSpace`, `BookclubRadius`, `BookclubIcon` |
| Typography | `BookclubTextStyle`; Fraunces for display/headlines and Plus Jakarta Sans elsewhere, including `bodyMdStrong` for same-size inline emphasis |
| Motion | `BookclubMotion` |
| Shadows | `BookclubShadow` |

The exact values are documented in `design-system/foundations.md` and owned by the JSON contract.
For a deliberate visual change, update the contract and `BookclubTheme.swift` together, then
update this mirror, foundations/components, and Android's one theme file. For a product
behavior change, iOS remains the first implementation and behavior authority.

Single-choice chips and selected mats use the shared `primary-fixed` /
`on-primary-fixed-variant` pair. In dark appearance the selected fill resolves to cobalt
`#0d3392`; the light `#dde1ff` value remains unchanged.

`PageBackdrop` has exactly `none`, `home`, `clubDetail`, `literary`, `achievements`, and `reactions` modes. It is top-aligned,
aspect-filled, clipped, noninteractive, hidden from VoiceOver, limited to the upper 30% of the
viewport, fully faded by 40%, and capped at 8% perceived opacity. The semantic page surface remains
terminal and cards remain opaque. The approved masters in `assets/illustration/page-backdrop-*.png`
emit as `PageBackdropHomeLight/Dark`, `PageBackdropClubDetailLight/Dark`,
`PageBackdropLiteraryLight/Dark`, `PageBackdropAchievementsLight/Dark`, and `PageBackdropReactionsLight/Dark`; an iOS-led
implementation opts into a mode per screen and verifies real compositing before release. Home uses
`home`, Club detail uses `clubDetail`, Account plus Shared Reading detail use `literary`, and the
pushed Badges destination uses `achievements`, and Reactions uses `reactions`.

Form composition uses the existing 8pt label/control and 24pt field-group tokens. Empty validation
rows do not reserve space. Club create/settings use the same label style for image, name,
description, rules, policies, and duration. `BookclubLibraryCardMetric` maps the canonical
two-column/12pt rhythm, 2:3 cover slot, shared 18pt base footer, and 8pt progress track.
`LibraryMetadataSlot` frames title and author with their scaled token line heights; SwiftUI
`lineLimit(_:reservesSpace:)` is not the geometry authority because one-line and wrapped text can
round to different heights.
`BookclubCoverMetric` fixes the slot before `BookclubCachedRemoteImage` resolves; remote artwork
aspect-fills and clips without contributing intrinsic geometry. List covers retain their size.
Club list cards have no trailing chevron. An empty collection uses the localized plan-next-read
prompt; a nonempty collection with no viewer reading uses a localized prompt that invites the viewer
to open the Club collection.
Library list progress keeps its compact 56pt metric independently from the status label, so
Finished/Concluído remains complete at Dynamic Type sizes. Genre/date query-empty states offer a
localized Clear filters action while preserving the selected status and sort. The filter menu carries the
same action in a trailing section of its first level, shown only while a genre or date filter is set.

On the initial Library resolution, the selected status follows Reading, Want to read, Paused,
Finished, then All; an empty library resolves to All so the whole-library empty state remains
visible. The page editor keeps “I finished it” on the right side of the page counter and offers
the bounded jump row -10, -5, -1, +1, +5, +10 with 44pt targets.

Personal-book completion uses `BookclubFinishCard` inside the centered native overlay, with the
bounded `BookclubCompletionBurst` fully fading away. Reduce Motion shows the completed card
immediately. The completed-book actions are full-width medium solid/outlined buttons. Note deletion
attaches one `confirmationDialog` to the notes card and announces the save result through the shared
toast center; failure retains the note. Snapshot validation protects the confirmed note occurrence
if the notes change while the dialog is open.

When available, the finish card also shows a centered stat row for pages read and elapsed days,
with an optional day-streak cell only when a personal streak value exists. It reuses Home's stat
cells and keeps `space.s3` (24pt) above the row rather than inferring unavailable data.

Personal notes render as repeated `NoteSurface` rows filled with the audience accent. There is no
global privacy menu: a ghost "Create your note" button opens a sheet with a text area, the "Show on
the book page" switch and Save (new notes use all_clubs; the switch sets `sharedWithCommunity`). Each
row shows one quiet text audience chip that opens the audience editor, and an accent-ink trash
icon. Notes from readers show 3 with a "See more notes" row that opens a sheet, and the page history
is a closed quiet row (no background) that opens a sheet. "View more details" under the badges pushes `BookSearchDetailView`, which owns the
anonymous Notes from readers. Audience edits use the shared toast center for success and failure.

`ClubVaultView` places the `ClubReactionsCard` artwork once in its own `Reactions` section,
immediately after the Club book's complete Notes/Annotations feed. It uses the shared page-section
spacing, section heading, and heading-to-content gap. The artwork and localized `See all` / `Ver
todas` capsule form one accessible navigation target to the typed `ReactionsRoute`; the destination
loads the complete ClubBook annotation chain and groups sparse page records. The image is decorative,
uses the approved 30% focal crop and neutral fades, and the capsule becomes opaque for Increase
Contrast or Reduce Transparency. The personal-book Reactions section uses this same card and
capsule, with a visible Add reaction action below it that opens the private-default composer.

`ReactionsFeature.swift` is the iOS behavior authority for the page: typed reaction values with an
unknown fallback, Yours privacy filters, ClubBook selection, page-zero jump, merged collapsed-by-default
accordion groups,
restriction suppression, stable annotation-ID joins, viewer-membership fencing, hide/delete/report
actions, the owned-book private-default composer, and omission-versus-null PATCH fields. The native
composer is a large-first four-step sheet (Audience, single Page, Compose, Review/publish). Its
Personalized branch opens a separate native picker containing only eligible ClubBooks; temporary
selection is applied by Done and discarded by Cancel, and loading/errors or stale IDs fail closed.
Text and Unicode emoji are entered directly in the system keyboard; image and GIF imports retain
their local validation, caption/alt limits, draft preservation, and retry behavior. The composer
uses only the documented PageReaction fields plus a UUID `clientMutationId`; Club reporting uses
the existing `shared_note` identifiers and no undocumented server-side filtering query is introduced.
Page fields use a blank numeric input with a small external purpose label, book/page icon, and one
warm shadowed card; historical ranges remain readable in feed sections. Scope tabs are content-sized
and centered inside native hit targets, utility pills use compact control typography, and eligible owned rows align
their content and Club identity to the trailing edge before opening native privacy/hide/remove options.
Each reaction is one 12pt continuous member message card containing the avatar, name, report
action, glyph, and text/media. Its lighter message fill and ink use the same stable `BookclubAccent.forKey(name)`
mapping as ClubVault member annotations, including the viewer. Page-group headers carry both
separators; individual reaction rows have no borders. The compact card inset is at least 4pt and
uses the approved 8pt runtime value.

## Navigation

The signed-out gate owns launch, account landing, sign in, create account, password reset request,
email verification, and inbound auth-link confirmation. A restored bearer token bypasses the
landing flow only after the current-user request succeeds.

The signed-in shell has five tabs in this exact order:

1. Home
2. Library
3. Clubs
4. Search
5. Account

The Badges destination is a shared pushed route entered from Home's achievement preview or
Account's Badges row; it is not a sixth tab. Keep the existing Verified `BookclubStatusBadge`
concept separate from the round `BookclubAchievementMedallion` and its earned/in-progress/locked
tile states. The destination is a session-owned, read-only `GET /v1/badges` projection: it keeps
server catalogue order, localizes known IDs, preserves unknown API copy, and clears on logout.
The compact grid uses four columns at standard width, three when content width is below
`360 - 2 × 20`pt, and three at accessibility text. The counter is a zero-padded earned/total
value such as `00/38`; coins are 72pt in the collection, 96pt for the single Home feature, and
200pt in the native detail surface. The surface places localized copy around the selected coin and
has a fixed close action; touch/drag and the accessibility Spin action turn the coin without a
visible Spin button or hint. It is content-sized to the copy on iOS 18 and later, with an internal
scroll boundary when accessibility text or long server copy reaches the available height. It runs
a bounded vertical-axis turn only while the detail is visible and motion is allowed; drag settles
to a front-facing whole turn. With zero earned or an empty catalogue, Home uses a full-color
decorative asset cycle and invitation without implying an award. Every authenticated
`GET /v1/badges` queues each item with `earnedAt` set and `seenAt` null once, including awards earned
before the current launch; a visible page POSTs its `/seen` acknowledgement and the server's durable
`seenAt` suppresses later launches. The modal is bounded to 420pt, uses the 200pt interactive coin,
and honors the shared 144pt rise, 0.64 initial scale, 0.08 settle overshoot, 0.24 perspective, and
120ms sparkle delay tokens. Pending awards appear as a swipeable carousel with arrows and a page
count. The full-screen scrim remains stationary and fades independently from the card exit; Done or
background dismissal acknowledges the batch after the exit, while View all acknowledges it and then
opens the unselected collection. Reduce Motion and backgrounding leave the coin settled.

Badge detail uses the existing `headline-sm` title in `on-surface`, `label-bold` state, and `body-md`
description roles. In-progress state text stays in `on-surface-variant`, while earned state keeps
the earned semantic color. The award modal uses `label-bold` for its earned heading, `headline-sm`
for the badge title, and `body-md` for its supporting copy; no new type sizes are introduced. Its
page dots are one `accessibilityAdjustableAction` element labelled with the page count, and the
paged `TabView` scroll view has bouncing disabled so the first and last awards stop flush.

The shell owns one shared `NavigationStack` path across the five roots. The shared pushed routes are personal book, create club,
club detail, Shared Reading, club book vault, and club invitations. Opening a club selects the
Clubs tab before pushing it. Shared Reading remains nested under its Club and is removed with the
other Club routes after departure. Opening a personal book keeps the originating tab. Every tab-bar
press runs `AppShellNavigationState.selectTab`; it clears the pushed path even when the pressed tab
is already selected, returning that tab to its root.

Supported inbound links are:

- `bookclub://auth/verify-email?token=…`
- `bookclub://auth/password-reset?token=…`
- `bookclub://invite?token=…`
- HTTPS equivalents on the configured API-link host at `/verify-email`,
  `/auth/verify-email`, `/password-reset`, `/auth/password-reset`, and `/invite`.

Only the `token` query item is accepted. Invitation tokens are URL-safe and 32–256 characters.
Auth links are consumed by the signed-out gate; invite links are queued until a signed-in shell can
present them.

## State and persistence

- The bearer token is the only credential persisted in Keychain. It is never logged.
- Language and appearance are user defaults. Copy is English or Portuguese; locale variants fall
  back through the app's language resolver. The selected Nookling icon is read from and changed by
  UIKit's alternate-icon state; A1 is the primary icon and A2–A6 are named alternates.
- `LibraryStore` is the local projection of user books, reading records, and Club connections.
  Initial load is distinct from refresh so the first frame is a skeleton, never a false empty state.
- Image caching is in-memory because the API has no invalidation contract for image URLs.
- Club mutations are deduplicated by semantic action/target key; a duplicate within 1.2 seconds is
  silently dropped.
- Optimistic UI is used only where the model/service can restore the prior value after a failed
  request. Server errors are normalized through `APIClientError`.

## Current behavior that ports must preserve

- Library filters are All, Reading, Paused, Want to read, and Finished. “Reading” means exactly a
  live `reading` record; paused is not folded into it.
- Personal reading history is chronological and shows month/year, state, duration, and pages. An
  unconnected record can be deleted only after a native confirmation dialog.
- Every eligible personal Club book carries the Club reading tape. Matching uses catalogue ID or
  provider ID and includes open, paused, resolved, and Club-origin pre-reading states. Only a
  personal `reading` record animates at full saturation. Other eligible states are static at 45%
  saturation; Reduce Motion always stops the tape.
- Shared Reading is the default new Club mode with a 30-day duration, Join current, Count from
  import, and Does not count. The rules section stays expanded; Create Club sends the selected
  reading mode, duration, late-join rule, import rule, and point rule in the same atomic command.
  Settings edits the same rule set.
- In Free Choice, starting a Club reading exposes exactly one valid move based on the personal
  record: use an open reading or start a fresh one. In Shared Reading, a pending row instead offers
  start fresh or an eligible explicit Reading/Paused/Completed import. A suspended row remains
  read-only in the round; after the Club returns to Free Choice, its ClubBook card offers Resume
  through the activation operation. Both mutation paths reload the personal shelf because the
  server can pause other records as a side effect.
- Club detail integrates Shared Reading into Books rather than adding another section. A selected
  active/scheduled book uses the editorial split card and all-books drawer; no-selection Owner/Admin
  gets three spacious icon-led method rows. Manual opens a one-book card picker; random opens the
  animated cover carousel and winner reveal, with Draw again below Use this book to repeat the draw.
  Both advance to a separate pace step with illustrated
  duration presets. Poll setup only previews its 2–4 candidate cards and Open voting; a Member votes
  for one book, with manager controls in the ballot overflow. Books, Leaderboard, Members, and
  reading history retain the original 28/34 Fraunces 800 heading scale, now shared by sections
  across Home, personal books, vault, and Account with header semantics. There is no
  collection-only Books ellipsis. The selected card uses a
  neutral surface and normal text, with a 28/34 title, 16pt vertical padding, content-driven height,
  and large unframed cover art fading into its right and lower edges. Active rounds have no
  redundant reading label. Its collection footer has no chevron and retains a 44pt target. The top Club menu supplies collection access only
  when the selected footer or Free Choice deck is absent, including zero/single collections.
  Delete is also offered directly in that menu when the server returns `delete_club`; an Owner
  remains unable to Leave until ownership transfer succeeds.
  The detailed route retains participation/lifecycle/history, and only the final book/timing/duration
  confirmation creates a round.
- A member contributes to one active-reader count at a time: their most recently started
  lifecycle-`active` Club reading. Pending and suspended rows never count. The most-active book and
  leaderboard rows derive from the same projection. Leaderboard
  filter chips are independent: All books is followed by every ClubBook in collection order, even
  when a book currently has no reader. Selecting a book with no active reader keeps the normal card
  without an explanatory message and shows every active member at zero pages with `0` beside every
  avatar. The first row gets no winner artwork, gold treatment, or emphasized rank while the rows are
  placeholders.
- Terminal ClubReading outcomes are presented exactly as `read`, `abandoned`, `withdrawn`, or
  Shared Reading's `not_read`; a resolved reading never exposes a second Club use for the same
  ClubBook.
- Club roles and server-provided available actions gate management UI. Do not reconstruct
  permissions from labels or local guesses.
- Blocking and removing are confirmed; unblocking is immediate. Blocking can withdraw readings and
  close invitations, so its confirmation copy names those effects.
- Open Club books can be managed in the vault. A viewer-owned book uses the same personal progress
  editor as the personal-book screen; private reading state and shared Club verdicts remain separate.
- The vault average includes the viewer's own rating even though the shared-viewer endpoint omits it.
- Club invitations do not reserve member capacity. Capacity is enforced when an invitation is
  accepted.
- Closed Clubs are read-only. Actions that mutate membership, books, invitations, or readings are
  absent rather than merely disabled when iOS omits them. Closing preserves active ClubReadings,
  their personal ReadingRecord links, pages, notes, and outcomes; reopening exposes those same rows.
- Home statistics remain computed locally from the loaded library, through the same status
  predicate the Library filters use, so a tapped stat card lands on exactly that many books.
  `BookclubStatTile` (`components.statCard`, mirrored by `BookclubStatCardMetric`) is the only
  stat tile; it is a button with a combined VoiceOver label (“Want to read, 12”) and a hint only
  when it has a destination. The versioned reading-stats
  operation is registered for transport completeness but is not integrated by this product change.
- Home Reading now and Club sections use native horizontal paging when they have multiple items.
  The page is the complete card, including the personal update strip or Club progress row; the
  right-aligned 6pt page-dot indicator uses 4pt gaps, ink for the selected dot, and the muted label
  color at 0.90 opacity for the others. It is hidden for zero or one item and has a localized accessibility value
  plus increment/decrement action. Selection is retained by stable book/Club ID through refreshes,
  with the first remaining item as the removal fallback.
- There are no product-screen entrance animations. Skeleton shimmer, the active Club tape, the
  explicit finish celebration, native Club books sheet transition, and deliberate random-book
  carousel/winner reveal are the bounded motion exceptions, all honoring Reduce Motion. The cover-led drawer button appears only for two or more
  books; zero uses the composed empty card and one preserves the existing full row.

## Native presentation

iOS uses platform-native `Menu`, `confirmationDialog`, navigation bars, keyboard behavior,
share/activity presentation, and sheets. A confirmation dialog is attached to the triggering
control or its single enclosing container; never attach the same state flag to every row in a
`ForEach`. Destructive menu rows use `role: .destructive`.

Android should reproduce the decision and information hierarchy with Material-native equivalents;
it should not imitate an iOS arrow, grabber, back glyph, or SF Symbol shape. The behavior, ordering,
copy, semantic color, visible state, and accessibility meaning remain 1:1.

SF Symbols are the only current icon substitution. Android uses one coherent Material/vector icon
family with the closest semantic glyph and records any non-obvious substitution in
`design-system/platforms/android.md`.

## Accessibility

- Dynamic Type is applied through `UIFontMetrics` using the SwiftUI environment’s actual content
  size category; text and skeleton line boxes scale together, including in previews. Layouts wrap
  rather than clip.
- Every icon-only action has a localized accessibility label and a hit target of at least 44pt.
- Rating readouts are exposed as one value, not five focus stops. Rating controls keep five large
  targets.
- Color never carries a state alone; text, shape, or symbol repeats it.
- Reduce Motion removes repeating, matched-geometry, bounce, and celebration animation while
  preserving the final state.
- Skeletons are not announced as content. Loading, errors, and successful mutation feedback use
  meaningful text.

## Build and verification

The project is `app-ios/Bookclub.xcodeproj`, scheme `Bookclub`, minimum iOS 17. Bundle identifiers
are `com.bookclub.app.debug`, `com.bookclub.app.staging`, and `com.bookclub.app`.

Run build and tests from `app-ios/` (or through the configured Xcode runner). Product parity view
tests live in `BookclubTests/ParityViewTests.swift`; they assert layout and presentation behavior
and do not compare stored images.
