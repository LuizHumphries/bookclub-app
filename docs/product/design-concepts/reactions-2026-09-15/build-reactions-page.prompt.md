# Build the Bookclub Reactions page

Implement the approved page-grouped Reactions experience across iOS and Android. Work from the
repository root and carry the change through product documentation, design-system contracts,
fixtures, tests, and visual baselines. Finish with both platform checks and the root parity audit.

## Read before editing

Follow the root and platform `AGENTS.md` files. Use `CONTEXT.md`'s task-scoped reading map, then read:

- `docs/product/README.md`
- the `book.personal` and `club.vault` rows in `docs/product/screen-matrix.md`
- `design-system/design-tokens.json`
- the affected sections of `design-system/components.md` and both platform mappings
- the current annotation models, services, stores/view models, navigation, personal-book views,
  Club vault views, safety-report flow, tests, and screenshot fixtures on both platforms
- `contracts/bookclub-api-v1.openapi.json` for the four annotation operations and safety reports

Use these approved visual references:

- `docs/product/design-concepts/reactions-2026-09-15/reactions-yours-by-page.png`
- `docs/product/design-concepts/reactions-2026-09-15/reactions-club-by-page.png`
- `docs/product/design-concepts/reactions-2026-09-15/prompts.md`

The images establish hierarchy, page grouping, spacing, palette, and action placement. The current
iOS implementation remains authoritative for shell behavior: retain the existing five-tab shell
and its bottom inset even though the focused concept images omit it.

## Outcome

Add one native Reactions destination for a book with two possible scopes:

- **Yours** — reactions stored on the reader's personal `UserBook` annotations.
- **Club** — reactions authorized for one selected `ClubBook`.

Open the destination on Yours from a personal book and on Club from the Club vault. Replace the
current static Club reactions artwork card with an accessible navigation action, and add a matching
Reactions entry to the personal-book page after Annotations. Preserve the existing artwork treatment
unless the component contract deliberately changes it; update its semantics from static text to a
button/link.

Create an explicit typed route on both platforms. The route must support a personal context, a Club
context, or both without inventing IDs:

- personal entry: `userBookId`, initial scope Yours;
- Club entry: `clubId` + `clubBookId`, initial scope Club, plus `userBookId` when the book is owned;
- a route is valid when at least one scope has the identifiers it requires.

When both scopes are available, show the native Yours/Club segmented control. When only one scope is
available, show that scope without a disabled dead segment. In Club scope, show the selected Club name
as quiet context below the book title. From a personal book with multiple eligible ClubBooks, selecting
Club presents a native Club picker sourced from the existing annotation-audience options; keep the
selection only for the route lifetime. One eligible Club may be selected directly. No eligible Club
shows a localized empty state rather than an invented Club.

This task builds browsing, management, and the owned-book creation flow. An owned personal book
shows a visible Add reaction action; the composer creates one documented annotation and retains its
draft for an inline retry when the save fails.

## Contract mapping

Use only the checked-in OpenAPI contract:

- `listUserBookAnnotations`
- `listClubBookAnnotations`
- `createUserBookAnnotation` for an owned personal reaction (optional text/reaction/page/readingRecordId,
  audience, and required UUID `clientMutationId`)
- `updateUserBookAnnotation`
- `deleteUserBookAnnotation`
- `createSafetyReport` with the existing `shared_note` target for another member's reaction

A reaction is an annotation whose `reaction` is non-null. The exact known values are:

- `excited`
- `moved`
- `surprised`
- `confused`
- `sad`

The composer must provide either a known reaction or non-empty commentary, cap commentary at 2000
scalar characters, default new reactions to `private`, and omit `readingRecordId` for whole-book
reactions. A page reaction uses the selected UserBook reading record snapshot and validates the page
against that record before sending. Retry keeps the draft; a changed intent receives a new mutation ID.

Its `text` is optional commentary, `page` is optional reading context, and audience belongs to the
whole annotation. A privacy change therefore affects both reaction and attached text. Preserve that
truth in state, copy, and tests; do not model reaction privacy separately from annotation privacy.

Add a typed reaction enum with a readable unknown fallback instead of scattering raw strings through
views. Preserve `annotationId`, `readingRecordId`, `page`, `totalPagesSnapshot`, audience, timestamps,
and author/membership identity.

Extend the mutation encoders/repositories so PATCH can distinguish these states:

- field omitted — leave the server value unchanged;
- `reaction: null` — clear only the reaction;
- a reaction value — replace the reaction.

Keep the same omission/null distinction for text. Do not solve this with placeholder text.

Do not change OpenAPI or add undocumented page-filter query parameters. The current endpoints paginate
annotation records; follow their complete page chain with the existing safeguards, then derive the
page groups locally in one linear pass. `Jump to page` becomes available after the required projection
loads. Record server-side page/range filtering as a separate optimization only if measurements show it
is necessary.

## Page information architecture

Filter to annotations with a non-null reaction, then group them by `page`.

- Render only groups that contain visible reactions; never create empty groups for every book page.
- Default sort is **Book order**: numbered pages ascending; within a page, `createdAt` ascending with
  `annotationId` as the stable tie-breaker.
- The sort menu also offers **Latest first**: groups ordered by their newest reaction; rows inside the
  group descending by timestamp.
- Put `page == null` in a localized **Whole book** group after numbered pages in Book order.
- Preserve contract-valid page `0` as `Page 0`; do not silently rewrite it.
- Each header shows localized `Page {page}` and the visible reaction count, and exposes expanded/
  collapsed accessibility state.
- Expanded groups initially show at most two rows. `View {count} more` expands the remainder inline;
  the section chevron collapses the whole group back to its header.
- Use lazy native containers so deliberately expanding a large group does not eagerly construct every
  row outside the viewport.

The compact control row beneath the scope selector contains:

- a native sort menu whose current label is Book order or Latest first;
- `Jump to page`, opening a native numeric sheet/dialog bounded by the best authoritative total page
  count available for the route.

Jumping filters/focuses the exact page. If that page has no visible reactions, show a localized
`No reactions on page {page}` state with Clear/Show all; do not jump to a nearby page unexpectedly.

## Yours behavior

Load personal annotations through the personal store/service and keep the accepted projection shared
with the personal-book screen.

Each row shows:

- the mapped reaction glyph and localized reaction name;
- optional commentary text;
- an audience action using the existing audience colors and glyphs;
- delete reaction.

Audience mapping remains the annotation contract:

- all clubs — moss + globe;
- private — cobalt + lock;
- selected clubs — amber + group.

The audience action is available on every saved reaction. It offers All clubs, Everything private,
and Per club. Per club uses the existing eligible-ClubBook switch list, cannot apply zero Clubs, and
keeps its draft until Apply/Done. Every audience mutation uses a new mutation ID for a new attempt,
reuses it only for an ambiguous transport retry, preserves confirmed state on refresh failure, and
surfaces success/failure through the shared toast system.

`Delete reaction` is not always `deleteUserBookAnnotation`:

- if the annotation still has nonempty text, PATCH `reaction: null` so the attached note survives;
- if the annotation has no text, delete the annotation by stable ID;
- require the native destructive confirmation and preserve the row on failure.

The Yours privacy control filters by All, Shared, or Private. It is a local view filter, not a bulk
mutation; the same control remains in the layout as a disabled Shared value in Club scope.

## Club behavior

Load the Club annotation projection once, filter visible reactions, and identify the viewer through
the current Club snapshot's `viewerMembership.id`. Join the viewer's reactions back to the loaded
personal annotations by stable annotation ID when an owned personal book exists, because Club rows do
not carry `ownerUserBookId` or the full audience needed for owner mutations.

Honor restrictions before grouping:

- a restricted profile uses the existing neutral identity fallback;
- `notesRestricted` suppresses both reaction and commentary content for that annotation;
- stale cached identity or content must not reappear after a restriction response.

Viewer row actions:

- show the current audience cue when the personal annotation is available;
- `Delete reaction` follows the same preserve-text rule as Yours;
- `Hide from this club` changes annotation audience and removes the accepted row from the Club scope.

Compute Hide from this club exactly:

1. Explicit `club`: remove the current `clubBookId`; PATCH the remaining IDs, or use `private` when none
   remain.
2. `all_clubs`: resolve the current eligible annotation-audience options, remove the current
   `clubBookId`, then convert to explicit `club` with the remaining IDs, or `private` when none remain.
   This intentionally gives up automatic sharing to future Clubs because the present contract cannot
   represent “all clubs except this one.”
3. Unknown or incomplete owner audience: keep Hide disabled/fail closed and expose recoverable loading
   or error feedback; never guess.

Keep the accepted personal mutation visible if the follow-up Club refresh fails. Update the personal
store projection first, then refresh affected Club projections using the existing revision/fencing
patterns so stale requests cannot restore a hidden/deleted row.

Other-member rows expose only Report reaction. Reuse the current safety-report sheet and send the
existing `shared_note` target with exact Club ID, ClubBook ID, membership ID, and annotation ID. Do not
copy commentary or reaction content into the report request. The viewer cannot report their own row.

## Visual direction

Use the approved Bookclub system rather than tracing pixels from the device mockup:

- `BookclubPage`/Android equivalent with the dedicated `reactions` backdrop in both appearances;
- Fraunces display/headline roles and Plus Jakarta Sans body/control roles;
- Electric Cobalt `#2447E0` through `semantic.color.primary` for selection and primary actions;
- the approved cobalt, sunset, amber, clay, lagoon, and moss palette only—no purple or violet;
- compact, flat reaction rows with tonal hairline separators and no card elevation;
- 44pt iOS / 48dp Android minimum targets, Dynamic Type/font scaling, RTL trailing alignment,
  VoiceOver/TalkBack labels and values, Increase Contrast, Reduce Transparency, and Reduce Motion;
- loading skeletons that retain final group geometry and last-valid content during refresh;
- localized empty/error/filter states and no literal user-facing strings in views.

The visual references omit the bottom app bar to focus on content. Production keeps the current shell
and five-item tab bar on both platforms. Do not introduce a sixth tab or a parallel navigation stack.

## Exact layout specification

Treat every measurement below as pt on iOS and dp on Android. Existing semantic tokens are named in
parentheses. When a named reaction-specific measurement is absent, add it once under a
`components.reactionsPage` contract in `design-system/design-tokens.json`, mirror it in both themes,
and reference the theme value from feature code. Do not leave these values as screen literals.

Create this component-token group for geometry that is unique to this screen; tokens already supplied
by semantic roles remain references rather than duplicated numbers:

| `components.reactionsPage` token | Value | Purpose |
| --- | ---: | --- |
| `groupHeaderMinHeight` | 84 | Page/Whole-book header minimum |
| `reactionGlyphBox` | 56 | Reserved reaction illustration square |
| `reactionGlyphMark` | 32 | Maximum mark inside the glyph box |
| `yoursRowMinHeight` | 96 | Compact personal-reaction row |
| `clubRowMinHeight` | 140 | Author strip plus reaction body |
| `rowActionBox` | 48 | Cross-platform action layout slot and Android target |
| `rowActionPaint` | 44 | Visible circular action well |
| `minimumTextColumn` | 120 | Threshold before controls reflow |

### Layer order and background

Build the screen as these layers, back to front:

1. Fill the complete viewport, including safe areas and the tab-bar inset, with
   `semantic.color.surface`.
2. Place `PageBackdrop.reactions` top-aligned and aspect-filled at viewport width. The recognizable art
   remains within the upper 30% of the viewport, fades completely into the surface by 40%, and never
   exceeds 8% perceived opacity. Use the existing light/dark generated masters; do not recolor, blur,
   tile, or add another gradient over the asset.
3. Use the existing top scrim: the device top inset is covered, followed by its 12pt/dp surface-to-
   transparent fade (`stackSm`). Increase Contrast or Reduce Transparency uses solid chrome.
4. Put the single vertical scroll surface above the decorative layers. Background art does not
   participate in layout, hit testing, or accessibility.
5. Keep the existing pinned tab-bar layer above page content. Reserve the canonical 112pt/dp bottom
   content-clearance zone; use the shell/page contract so the inset is not added twice.

The header and controls sit directly on the page surface. Sort and jump controls use opaque
`surfaceContainerLowest`, so text remains legible over the backdrop. Reaction groups are flat page
content: no enclosing white card, blur, material, border radius, or shadow.

### Horizontal grid

- Page content uses exactly 20pt/dp leading and trailing insets (`pageHorizontalInset`). On a 393pt/dp
  phone this produces a 353pt/dp content column.
- Back targets may extend 12pt/dp outward within the safe area so their glyphs align
  optically with the 20pt/dp content guide; their hit regions must remain fully on screen.
- All group rules, headers, rows, and the control row use the same 20pt/dp guides.
- Reaction names, commentary, and `View N more` share one text-leading guide: page inset + 56pt/dp
  glyph box + 12pt/dp gap = 88pt/dp from the viewport edge in LTR. Mirror this in RTL.
- Page-header copy and Club author copy stay on the page inset; they are not indented to the reaction-
  text guide.

### Vertical anatomy and content order

Use this order inside the scroll view:

1. header navigation row;
2. book/Club context;
3. Yours/Club scope selector when both scopes exist;
4. compact privacy filter row;
5. Sort and Jump controls;
6. 24pt/dp gap (`s3`);
7. page groups;
8. canonical bottom content clearance.

The scroll content starts 12pt/dp (`stackSm`) below the navigation safe-area handoff. Header, scope,
and control placement is content-driven: compact spacing follows the existing page stack, and long
localized titles or accessibility text push controls downward rather than overlapping or clipping.
The dedicated backdrop supplies the quiet visual breathing space without reserving a fixed hero gap.

### Header and context block

- Navigation row: minimum 48pt/dp high. Back is leading, and the book/Club identity region remains
  reserved across Yours and Club so scope changes never upshift the tabs or title. Back uses a 44pt
  iOS / 48dp Android target and an 18pt/dp mark (`iconMd`). `Reactions` is centered independently
  of side content, uses `headlineLg` (Fraunces 28/34, extra-bold), and may wrap at accessibility sizes.
- Keep All/Shared/Private visible as a full-width privacy row above the peer Sort/Jump controls; do
  not hide it in a top ellipsis. In Club scope it remains visibly disabled and reads Shared, because
  the Club projection is inherently shared. The Add reaction action follows the Sort/Jump controls.
- Put 8pt/dp (`s1`) between the navigation row and the book title. Center the title, use `bodyLg`
  (Plus Jakarta Sans 18/28), `onSurfaceVariant`, and allow two or more lines rather than shrinking it.
- In Club scope, place the Club name 2pt/dp below the book title, centered, using `labelBold` (14/20)
  and `onSurfaceVariant`. A wrapped Club name grows the block. Yours has no placeholder Club line.
- Put 12pt/dp (`stackSm`) between the last context line and the scope selector.

### Scope selector

- Show it only when both Yours and Club are valid. It spans the complete content width and has a
  minimum height of 48pt/dp (`controlHeightMedium`) with pill geometry (`shape.pill`).
- The two segments have equal width. The selected segment uses `primary` and `onPrimary`; the other
  uses `surfaceContainerLowest` and `onSurface`. The outer hairline uses `outlineVariant`.
- Labels use `bodyMd` at medium weight. Each segment is one complete accessibility button; do not add
  separate hidden controls.
- Scope changes replace accepted content in place. They do not push another route or move the control.

### Sort and jump controls

- Use a two-column row with equal flexible widths and 12pt/dp (`stackSm`) between controls. Each control
  is at least 48pt/dp high, uses 16pt/dp (`s2`) horizontal padding, 8pt/dp (`s1`) corner radius
  (`shape.small`), a 1pt/dp `outlineVariant` hairline, and no shadow.
- Within each control: leading icon 18pt/dp (`iconMd`), 12pt/dp gap, `bodyMd` label, flexible space,
  then 14pt/dp (`iconSm`) downward chevron. Sort uses the native sort/list glyph; jump uses search.
- In LTR the row is Book order/Latest first on the left and Jump to page on the right; mirror the row
  in RTL. At accessibility sizes or when localized labels cannot retain a 120pt/dp minimum readable
  width, stack the controls vertically, sort first, with 12pt/dp between them. Preserve font size.

### Page-group header

- Start every group, including the first, with a full-width 1pt/dp `outlineVariant` hairline.
- The whole header is one expand/collapse button with an 84pt/dp minimum height. Give it 12pt/dp
  vertical padding. Its leading copy is a `VStack` with 2pt/dp spacing: localized `Page N` or
  `Whole book` in `headlineLg`, then the count in `bodyMd` using `onSurfaceVariant`.
- Put the expand/collapse chevron in the trailing 44pt iOS / 48dp Android target. Use an 18pt/dp mark.
  Expanded points up; collapsed points down. Keep the copy clear of this target by at least 12pt/dp.
- The count always describes all visible reactions in the group, not only the first two previews.
- A collapsed header is followed immediately by the next group boundary. An expanded header is
  followed by a hairline and its rows.

### Reaction glyphs

- Reserve a fixed 56pt/dp square for the reaction illustration. Center a mark no larger than
  32pt/dp inside it and keep the surrounding box transparent.
- Add a stable semantic glyph map to the component documentation: excited = sparkles/amber; moved =
  heart or caring-hands/clay; surprised = burst-star/sunset; confused = question/lagoon; sad = rain-
  cloud/cobalt; unknown = speech-bubble/`onSurfaceVariant`. Use the closest available SF Symbol and
  Material/native equivalent; keep the meaning and accent stable across platforms.
- Glyphs are decorative when the adjacent text already names the reaction. Hide only the illustration
  from assistive technology, not the reaction label.

### Yours row anatomy

- Use a flat row with 16pt/dp vertical padding and a 96pt/dp minimum height. The content grows for
  wrapped commentary and accessibility sizes.
- Layout is: 56pt/dp reaction glyph; 12pt/dp gap; flexible text column; 8pt/dp gap; audience action;
  8pt/dp gap; delete action.
- In the text column, use `headlineSm` (Fraunces 20/28) for the localized reaction name. Optional
  commentary starts 4pt/dp (`micro`) below it in `bodyMd` (16/24) and wraps without a line limit.
- Audience and delete each own a 48pt/dp interaction box. The visible circular well is 44pt/dp, centered
  inside it. Use an 18pt/dp icon. Audience uses its moss/cobalt/amber semantic accent; delete uses
  `surfaceContainer` + `onSurfaceVariant` until confirmation, with destructive red reserved for the
  destructive confirmation/action label.
- If the text column becomes too narrow at accessibility sizes, actions move to a trailing action row
  below the text with 8pt/dp spacing. They never cover, truncate, or horizontally scroll commentary.
- End every row with a full-width 1pt/dp `outlineVariant` hairline except when the following element is
  already the next group boundary.

### Club row anatomy

- Use a flat row with 16pt/dp vertical padding and a 140pt/dp minimum height. It grows with commentary.
- Author strip comes first: 44pt/dp circular avatar (`avatarDefault`), 12pt/dp gap, author name in
  `bodyMd`, flexible space, then actions. Use `You` for the viewer, and the current neutral identity
  fallback for a restricted profile.
- Viewer actions are an optional 48pt/dp audience cue followed by a 48pt/dp overflow target, separated
  by 8pt/dp. The overflow menu orders Hide from this club before Delete reaction, with Delete marked
  destructive. Other-member rows have one 48pt/dp Report target and no overflow menu.
- Put 8pt/dp (`s1`) between the author strip and reaction body. The reaction body uses the same
  56pt/dp glyph + 12pt/dp gap + flexible text column as Yours. Name/commentary typography and wrapping
  are identical to Yours.
- A restricted row whose reaction/commentary is suppressed retains only the allowed neutral identity
  and restriction treatment; it must not leave skeleton-sized blank text slots that imply content.
- End the row with the same full-width hairline rule as Yours.

### Preview, expansion, and group spacing

- Render at most two reaction rows initially. If more remain, put `View N more` immediately after the
  second row, aligned to the reaction text-leading guide.
- The affordance uses `bodyMd` medium, `primary`, and a minimum 44pt iOS / 48dp Android target. Give the
  label 4pt/dp top spacing and 8pt/dp bottom spacing inside that target. It expands inline and is
  replaced by the remaining lazy rows; collapsing the page header restores the two-row preview.
- There is no card gap between consecutive rows or groups. Rhythm comes from row padding, the `View
  more` target, and group-boundary hairlines. After the final expanded row, the next group begins with
  its boundary rule.

### Menus, dialogs, and sheets

- Use native anchored menus or popovers for sort, privacy filter, and row overflow. Menu placement
  follows the invoking control while the selector remains visible; do not reproduce the floating
  mockup manually.
- Jump to page, audience selection, delete confirmation, and safety reporting use the existing native
  sheet/dialog patterns. Sheets use `components.sheet`: content-driven height up to 90% of viewport,
  24pt/dp form-flow gaps, internal scrolling beyond the maximum, and no manufactured empty spacer.
- Preserve the triggering element's screen position after dismissal. A successful hide/delete may
  remove the row; focus then moves to the next row, the group header, or the empty state in that order.

### Empty, loading, and error geometry

- Place a full-scope empty/error state 40pt/dp (`pageSection`) below the controls and use the existing
  `emptyState` component with 16pt/dp dense inset, 48pt/dp glyph tile, 20/28 title, and 16/24 body.
- An exact-page jump with no result occupies the group region on the same guides; its Clear/Show all
  text action follows the body by 12pt/dp and has a full minimum target.
- Skeletons keep the header, content-driven controls, 84pt/dp group header, and row minimum heights
  fixed without manufacturing a blank hero region.
  Use two preview rows so loading does not move the first accepted group abruptly.
- An inline refresh error appears after the controls and before retained groups with 12pt/dp separation
  from each side; last-valid rows stay in place.

### Responsive and accessibility rules

- Dimensions above are minimum geometry, not clipping frames. Dynamic Type/font scaling may increase
  header, selector, control, group, and row heights.
- At narrow or accessibility widths, keep reaction glyph and copy together; move the trailing action
  cluster below before reducing the text column below 120pt/dp. Stack sort/jump as specified above.
- Use logical leading/trailing everywhere. RTL mirrors row order, chevrons, controls, and menu anchors;
  reaction glyph meaning and numeric page values remain unchanged.
- Keep touch targets at 44pt minimum on iOS and 48dp on Android even when the visible mark/well is
  smaller. Combine row labels and values so screen readers announce author, reaction, page, commentary
  presence, audience, and available actions without repeating decorative glyphs.
- Reduce Motion replaces expand/collapse and accepted-row-removal animation with an immediate state
  change. Increase Contrast strengthens semantic outlines through the platform mapping rather than
  changing spacing.

Add component tokens only where the existing contract has no suitable value. Update
`design-system/design-tokens.json` first, then both runtime mirrors and the human-readable component/
platform mappings together. The exact layout is complete only when screenshot tests verify the same
guides and content order at a standard phone size, a narrow phone size, and an accessibility text size.

## Implementation sequence

1. Add pure, tested reaction typing, filtering, grouping, sorting, preview-count, jump-filter, and hide-
   audience transformations.
2. Add PATCH omission/null support and the owner mutation methods on iOS, then tests proving request
   bodies preserve text while clearing reaction.
3. Add the iOS route, Reactions view/model, entry points, loading/error states, privacy/delete/hide/
   report flows, owned-book reaction composer, copy, tokens, and accessibility.
4. Update iOS tests and deterministic visual baselines using fixtures that include personal, Club,
   restricted, mixed text+reaction, page-less, and high-volume reactions.
5. Update `screen-matrix.md`, behavior scenarios, copy catalog, design-system contract/docs, and visual-
   baseline inventory to describe the accepted iOS behavior.
6. Port the same information, choices, action order, state transitions, and transport semantics to
   Android with native Material presentation.
7. Run affected platform checks from their app directories, regenerate required artifacts through
   their source pipelines, then run the root parity audit. Fix failures before completion.

Add every new Swift file to the hand-authored Xcode project. Preserve existing unrelated working-tree
changes and generated-asset boundaries.

## Required tests

Cover at least:

- reaction enum mapping, including unknown;
- filtering out text-only annotations;
- Book order, Latest first, stable tie-breaking, Page 0, and Whole book;
- 300 reactions distributed across 300 pages and many reactions on one page;
- preview counts, View more, collapse, exact-page jump, no-result jump, and Clear;
- conditional scope selector and multi-Club selection;
- all-clubs/private/per-club audience edits;
- all three Hide from this club branches, including `all_clubs` conversion;
- clearing reaction while preserving attached text versus deleting a reaction-only annotation;
- mutation-ID retry semantics and stale-response fencing;
- viewer versus other-member action availability;
- safety-report target identifiers;
- restricted profile/content suppression;
- loading, empty, last-valid refresh error, deletion failure, and privacy failure;
- Dynamic Type/font scale, screen-reader labels/values, RTL, contrast/transparency, and Reduce Motion;
- iOS and Android screenshot baselines for Yours and Club page-grouped states.

## Completion criteria

The work is complete only when:

- personal and Club entry points open the correct scope;
- hundreds of reactions remain navigable through sparse page groups, collapse/View more, sorting, and
  exact-page jump;
- privacy, hide, delete, and report actions preserve the annotation contract and confirmed state;
- attached text is never deleted merely to remove a reaction;
- restricted content is never rendered from current or stale projections;
- both platforms match the approved information hierarchy with native presentation;
- product docs, tokens, copy catalog, behavior fixtures, and visual baselines agree with iOS;
- affected iOS checks, Android checks, and root parity audit pass.

Return a concise handoff with changed files, product/transport decisions, verification evidence, and
any backend optimization explicitly deferred. Do not stop at a visual-only prototype.
