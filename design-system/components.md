# Components

Twenty-four shared contracts currently exist in iOS. This catalog mirrors their rendered behavior
for Android; the SwiftUI component and the view that uses it settle any ambiguity.

Each entry is a porting contract. Geometry, states and token usage are binding for parity, while
platform-native presentation may differ where this file records it. Values live in
`foundations.md`, which itself mirrors the iOS theme.

---

## Button

The only action affordance. Pill, always.

| Variant | Fill | Foreground | Shadow | Use |
| --- | --- | --- | --- | --- |
| `solid` | `primary` | `on-primary` | `level-1` | **The default.** One per screen carries the main action. |
| `ghost` | none, 2px `primary` border | `primary` | none | The alternative next to a solid. |
| `tonal` | `primary-fixed` | `on-primary-fixed-variant` | none | Quiet actions inside cards and empty states. |
| `text` | none | `primary` | none | Inline and tertiary. No minimum width. |
| `danger` | `error-container` | `on-error-container` | none | Delete, leave, sign out. |
| `hype` | `gradient-hype` | white | `cta` | **Hype only.** See `foundations.md`. |

Sizes: `lg` 56 / 28 horizontal padding · `md` 48 / 24 · `sm` 40 / 18. Labels 1–3 words, sentence
case, never uppercase. Press is scale `.98` and reduced blur — no colour change, no ripple.
Loading replaces the label with a spinner in the foreground colour and keeps the width. Disabled
is 38% opacity, no shadow.

**Never** a full-width gradient pill. **Never** two solid buttons stacked.

## Floating action

A continuous-squircle, bottom-right action for the screen's primary creation or addition task. A
compact secondary action is 50px with a 20px glyph, about 10% smaller than the standard 56px action; it
uses the tonal primary-fixed fill so it does not carry the same weight as the main action. It may
stack above the standard action when the two actions share one thumb zone. The prominent Create
action is 64px. All use a 44px or larger hit area, level-2 ambient shadow, and a visible VoiceOver
label. The standard action uses a 24px glyph. The prominent Create action uses a 30px glyph,
exactly 25% larger. Press is the normal `.98` scale.

---

## Card

A content surface: `surface-container-lowest`, `radius-card`, `level-1`, no border. Padding 24
(16 in dense lists).

A card exists to **group things that belong together and are separable from the page** — a book
in a list, a club, a settings group. A card that wraps the entire content of a screen is not a
card, it is a page with a rectangle drawn on it. Form fields sit on the page, not in a card.

`interactive` adds the press effect and requires the whole card to be the target.

**One card may take an accent fill** instead of `surface-container-lowest`: the card that *is*
one book or one club, coloured from that book or club (see Accents in `foundations.md`). It stays
a card — same radius, same shadow, still no border. Two tinted cards in one viewport is one too
many, and a tinted card never carries body copy longer than a couple of lines.

### Home Club card

The Home Club card has three mutually exclusive content states. An open Club with a current
reading shows its real cover and progress. An open Club without one shows only “No book chosen
yet”; it does not synthesize a cover or broken-image placeholder. A closed Club always replaces
either state with a primary lock and “This club is closed.”

The Club identity/header still opens Club detail. A closed card adds a solid “Reopen club” action
only for an active owner whose server projection includes `reopen_club`; every other viewer sees
the lock state without a lifecycle action. Reopen presents a native confirmation surface before
the request. Because this card can contain that second action, its identity and content regions
own the detail tap instead of making the enclosing card one nested interactive target.

### Reading progress card

The personal-book and owned Club-vault page editor is one continuous
`tertiary-tint-10` card. The prompt, page total, progress control and disclosure indicator do not
split into independently coloured bands. Mint is semantic here: this surface edits reading
progress, so the disclosure indicator uses `tertiary` too. Home stat values and their labels are
centered inside equal-width cells.

---

## Field

Text input. Height 56, `radius-input`, `surface-container-lowest`, 1px `outline-variant`
hairline. The **hairline is the only border allowed** — no leading accent stripe, no coloured
left edge.

Label above at `label-bold`. Placeholder is an example, never a restatement of the label.
Focused: 2px `primary`. Error: 2px `error` plus one line of `label-sm` in `error` naming the
fix. Helper text occupies the same line, so validating never shifts the layout.

Password fields carry a visibility toggle. Grouped fields separate with a `surface-container-high`
hairline, no gap.

---

## Chip

Pill painted at height 36 inside a 44pt hit area, `label-bold`, with 16pt horizontal padding.
Unselected: `surface-container-lowest` + hairline. Selected: `primary` fill with `on-primary`
label. Selection never changes font weight, so the row does not reflow.

Chips are for **filtering and single-choice selection**. Not decoration, not tags on a card, not
hashtag genres.

---

## View mode toggle

A compact pill with two icon-only buttons for switching between grid and list presentation. Each
button keeps a 44pt hit area; the selected button uses `primary-fixed` with
`on-primary-fixed-variant`, while the unselected button stays quiet on `surface-container-low`.
The two buttons have distinct accessibility labels and expose selection to assistive technology.
The toggle changes layout only and never changes the list's filter or sort.

---

## Switch

Track 52×32, thumb 26, 3px inset. Off `surface-container-high`, on `primary`. The thumb springs
across in 360ms; the track colour crossfades in 200ms. Label leading, control trailing, whole row
tappable.

Binary and instant. If a setting needs confirming, it is a Sheet, not a switch.

---

## Checkbox

20×20, `radius-sm` — the one non-pill control, so it reads as a checkbox at a glance. Unchecked:
hairline. Checked: `primary` fill with a white check. Multi-select only; single choice is a Chip
or a list row.

---

## Avatar

Circle, default 44. Photo, else initials on an accent pair picked from the name — fill behind,
ink for the letters — at `label-bold`. One initial under 40, two above.

No gradient ring. The ring meant "live story" and there are no stories.

---

## Badge

A non-interactive status mark: pill, `label-sm`, 12px icon optional. Tones map to the colour
roles — `primary`, `tertiary` (progress), `error`, `neutral` — or to an accent pair for a fact
that is not a status: a rating is `amber`, a step still to be taken is `sunset`. An accent badge
is ink on its own fill at 100%, never a role colour at low opacity.

Badges state facts ("3 capítulos", "Lido"). They do not count other people's attention.
A warning that something is *wrong* is `error`; "one thing left to do" is not an error.
The verified-account fact uses the `primary` tone with a filled verification-seal icon. It must not
fall back to the low-emphasis neutral badge used for unverified state.

## Club reading tape

A full-width, non-interactive strip at the top of a personal book screen when the library book
belongs to one of the viewer's Club readings. Eligibility covers every matching ClubBook in the
library, not only the Club's current Home reading: open, paused and resolved viewer readings count,
and a Club-origin want-to-read book counts while its reading projection is still absent.

The strip uses the Club's content accent pair and repeats `star · Club name · star` at one exact
`stack-sm` interval, including the animation seam. Its gap to the navigation-control row below is
`s1` (8). It is not a status badge and does not carry page progress. A `reading` personal record
runs the transform-only loop at full saturation; every other eligible state is static with the
pair at 45% saturation. Reduce Motion always stops the loop.

## Club book activity signals

Club book activity is a compact inline metadata row, not a stack of badges. It may show the
reader's own active reading, the number of readers currently on the book, and the single
`flame.fill` signal for the most active book. Signals use `label-sm`, no filled background, and
fall back from one horizontal row to a short vertical stack when the language needs more room.
They communicate shared activity, never a private score or a page target. The signals stay still
on product screens. If a future live-momentum treatment is restored, it must stop under Reduce Motion.

## Club book collection

The Club detail Books section changes presentation by collection size without changing the books,
their order, or their actions:

- Zero books uses the shared composed empty-state card with the books mark, a direct title, and copy
  explaining that the first book still needs to be added. It does not invent a broken cover or add a
  second Add-book action beside the existing floating action.
- One book renders the existing full `ClubBookRow` directly. Its cover, status, activity, Start
  reading action, most-active signal, and per-book vault route are unchanged.
- Two or more books render one cover-led button. Every Club book contributes one real `lg` cover;
  the fan grows with the collection instead of truncating after an arbitrary preview count. Every
  cover is anchored directly to the card's bottom edge and remains in collection order from left to
  right. Four-book decks form a continuous `82° / 86° / 94° / 98°` fan. Their outer covers stay
  at 90% while the two inner covers rise equally to 95%, creating a central pair without a single
  lead cover.
  Odd counts rise symmetrically from 90% at the outside to 100% at the center; five books therefore
  resolve to 90 / 95 / 100 / 95 / 90. Two covers span 64px, three span 88px, and larger collections
  distribute evenly across a 108px radius with restrained symmetric rotation.

The lower 132px of the button progressively blurs the covers, then dissolves into the card surface
with the same 55% and 80% fade stops as the launch artwork. Only the localized book count and the
plain `View books` action sit over that blend. There is no duplicated section title or branded name
inside the card.

The button opens a native bottom drawer at medium or large height. The drawer contains the exact
existing book rows at `gutter` spacing, with stable book IDs and all original navigation and mutation
behavior. It never expands rows into Club detail, so following sections do not move. Motion is limited
to press feedback and the platform sheet transition, both of which inherit the system reduced-motion
setting.

## Club reading leaderboard

With two or more ClubBooks, a horizontal chip row starts with All books and then includes every
ClubBook in collection order. Filter availability describes the Club collection, not current reader
activity. A selected book with no active reader stays selectable and uses the same leaderboard card,
without an explanatory message. Every active member remains visible at zero pages and the rank marker
beside every avatar reads `0`, not an ordinal position. Those placeholder rows are neutral: no winner
artwork, gold treatment, or first-place background appears. Blocked and inactive memberships are
omitted. One-book Clubs omit the redundant chips and name that book inside the ranking card.

Non-placeholder rows remain an activity projection. Each member contributes only their most recently
started lifecycle-`active` ClubReading, so counts, the most-active signal, and standings stay
consistent while the filters remain complete. Pending and suspended Shared Reading rows never
contribute. If the All books projection has no active reader, it uses the same zeroed leaderboard
card without an additional message.

## Mode-aware Club books

The Books section owns the Club's reading mode presentation. Shared Reading is transport/domain
logic, not another visual section. Never add a second “Shared Reading” heading or a generic route
card below Books.

Free Choice retains its composed empty card, full single-book row, and multi-book cover deck.
Books, Leaderboard, and Members use 28/34 Fraunces headers. The Books ellipsis and the Club's top
overflow both expose View all club books for every collection size, including zero and one.

When an active or scheduled round selects a book, Books renders one editorial split card:

- an Active book or Up next badge, title, author, and deadline/start fact on the left;
- the selected cover on the right, optically blended into the accent field rather than framed as a
  detached thumbnail;
- a full-width footer with the localized Club-book count and View all club books, opening the
  unchanged rows in the native bottom drawer;
- the card body opens the detailed round schedule, participation, and retained history route.

At accessibility text sizes the information and a smaller cover reflow without clipping. An open
advisory poll may coexist below the selected card because the poll concerns the next selection; it
does not displace the current/scheduled round.

With no active or scheduled selection, active Owner/Admin sees three 88pt-minimum action rows in
an inset tray: Choose manually, Pick randomly, Start poll. Each pairs a tinted light glyph, short
explanation, and trailing arrow island. Manual choice is one tap on one cover card, then a separate
reading-pace step. It never includes random controls. Random opens a 4.8s slow/fast/slow carousel,
lands on its preselected local winner, and celebrates before Use this book advances to reading pace.
Only the final confirmation creates a round; closing either selection screen makes no request.

Reading pace uses illustrated 14/30/60-day calendar cards with large numerals, single-choice
indicators, descriptive copy, and a custom 1–365-day stepper. Cards use a 4pt inset rim and 28pt inner
radius inside a 32pt shell; at large text sizes they become a vertical stack.

Poll setup previews the first four distinct eligible books in collection order (or all if fewer)
and has one Open voting footer action. It has no multi-selection controls. The existing API requires
2–4 options. The open ballot gives every reader one replaceable vote, with a radio indicator on each
book. Owner/Admin's manual override and cancel actions move into the ballot overflow menu.

Without a poll, an active Member sees the “Next book still not selected” waiting card. Its restrained
hourglass and the random draw both honor Reduce Motion/system animation settings. Random reveals
its final result immediately in that mode; no motion or confetti is required to understand it.
Unknown or partial state remains readable and fails closed with a retry.

The detailed Shared Reading destination continues to own round lifecycle controls, viewer pending
selection, suspended guidance, and finalized history. A suspended row exposes Resume only from the
Club book card after the Club returns to Free Choice.

## Club book illustration

A non-interactive trailing background treatment for the first-place reading leaderboard row. It
uses the text-free `club-reading-book` illustration at low opacity, stays behind the row's own
padding and content, and is clipped to that row so it never crosses its separator. It never
competes with the reader name, rank, avatar or page count. It is used once per Club detail
surface, not as a repeated decoration on every book.

---

## Notice

An inline message block, full width, `radius-card`, tonal fill of its role, 16 padding, one
semantic leading icon (or a progress indicator), `body-md` text. The tone is explicit: an
informational state must never inherit success styling.

| Tone | Fill / foreground / icon | Use |
| --- | --- | --- |
| `info` | `primary-fixed` / `on-primary-fixed-variant` / `info.circle` | Context the reader needs before acting. |
| `error` | `error-container` / `on-error-container` / `exclamationmark.circle` | A failure that is not tied to one field. |
| `success` | `tertiary` container / `on-tertiary` / `checkmark.circle` | Confirmation that persists. |

`leading: progress` is the Notice's accessible loading variation: it uses the info/primary
surface and foreground, replaces the icon with a `ProgressView`, hides the spinner from VoiceOver,
and exposes the Notice text as one progress element. `automatic` selects the tone's icon and
`none` omits the leading mark.

Field-level errors belong on the Field. Transient confirmation is a Toast. A Notice is for
something that stays on screen.

## Toast

A transient confirmation capsule with `checkmark.circle.fill`, shown above the tab bar for the
canonical short duration and replaced when a newer confirmation arrives. Each `show` is one
semantic event: the shared toast center both renders it and sends one VoiceOver announcement
through the platform announcer seam. The transient visual is not a second accessibility
element. Screens do not announce the same success separately.

---

## Sheet

The primary modal surface. Bottom-anchored, `radius-card` on the top corners only,
`level-2`, drag handle, scrim at 32% `on-surface`.

Two native surfaces are sanctioned alongside it and must be used where they fit:

- **Confirmation dialog** — the native platform confirmation, for a single destructive
  decision with no input. On iOS this is `.confirmationDialog`. **Attach it to the
  control that triggers it**, so the platform anchors it there; one attachment per
  presentation flag, and for a trigger repeated in a list, attach to the enclosing card
  rather than to every row. The platform decides the presentation — a bottom action
  sheet on older systems, an anchored bubble from iOS 26 — and it decides whether a
  Cancel row is drawn; do not fight either. Use it when the choice is "do this
  irreversible thing, or don't". Never use it when the user must type, choose from a
  list, or read more than two lines of explanation — that is a Sheet.
- **Overflow menu** — a native platform menu anchored to its trigger. On iOS this is
  `Menu`. Use it for 3–8 navigational or state-changing actions hanging off a single
  `ellipsis` control. Destructive items use the platform destructive role so the whole
  row goes red, not just the icon.

A **hand-built card presented in a popover is not a sanctioned surface.** It cannot
anchor reliably, it double-draws chrome and shadow, and it clips at the screen edge.
If you find one, replace it with `Menu`.

Content is a title at `headline-md`, body, then actions stacked full-width — solid first,
`text` cancel below. A utility-only dismissal may instead be an accessible X in the header, as in
Club reading setup. Height is content-driven up to 90% of the screen, then it scrolls internally;
layout spacers never manufacture empty height between copy and its action. A sheet whose content
grows after an async result expands to reveal that result. Slides in over 360ms; instant under
reduce motion.

The member-action sheet is the compact exception with a fixed/content-sized presentation. Its
title and member name have safe top spacing, all available actions share one card, and Remove is a
full-width `error-container` row with `on-error-container` icon and label. It does not scroll or
bounce while the content fits, while real overflow remains reachable at accessibility text sizes.

Destructive confirmation always names the object: "Excluir sua conta?" — not "Tem certeza?".

---

## Tab bar

Pinned bottom chrome: solid `surface-container-lowest`, a hairline top edge, and five equal items.
Each item uses a 22pt symbol in a 24pt slot above `label-sm`. Active is `primary`; inactive is
`on-surface-variant`. The active item has a `primary-tint-10` capsule and swaps to the filled SF
Symbol twin. A matched-geometry spring moves the capsule and the symbol receives the platform
bounce; both transitions disappear under Reduce Motion. Selection produces light haptic feedback.

The destinations, in order, are Home, Library, Clubs, Search, and Account. Switching tabs resets
that tab's navigation path when the already-selected item is tapped; cross-tab routing first
selects the owning tab and then pushes its destination.

---

## Progress bar

Track 8 tall, pill, `surface-container-high`. Fill `tertiary` — reading progress is the one place
mint appears. Optional `label-bold` label and a right-aligned `%` in tabular figures so the number
never shifts the row.

Fill animates over 360ms on change and never loops. No gradient fill: that variant existed for
Sprints, which do not ship.

---

## Book cover

The one place art beats layout. `radius-cover` 4 — sharp corners, because rounding someone's
cover art crops the design. Ratio 1.5, `level-1`, and one of four widths: **lg 136** (the book's
own screen), **hero 116** (the focused reading card), **md 84** (library grid and club rows), and
**sm 56** (inline lists). A screen shows at most one lg or hero cover.

Cover art runs to its own edge, so a pale cover would dissolve into the card behind it: the cover
carries a 0.5px `on-surface` 10% edge. That is the art exception to "cards never get a border",
and it applies to nothing else.

Without art: an accent fill with the title typeset in that pair's ink at `label-bold`, wrapped,
clipped at four lines. The pair comes from the title, so a book keeps its colour across screens
and launches, and a shelf of art-less books reads as a shelf instead of a spreadsheet. **Not** a
gradient placeholder — a gradient placeholder in a grid of real covers is the most visible
generated-looking surface in a reading app.

A surface **behind** a typeset cover takes the next pair, never the cover's own — see Accents.

For a book that does not exist yet — a club that has not chosen one — the slot is still drawn, as
`surface-container-high` with a single 20px glyph and no shadow. An absent cover that collapses to
nothing drags the row's text left and makes a list of clubs look broken.

Title and author render as caption text under the cover, never over it.

---

## Section header

A title over a group of content: `label-bold`, `on-surface-variant`, sentence case, sitting 12
above what it labels. Optional trailing `text` button, and nothing else — a section header is not
a toolbar.

**Never uppercase and never tracked out.** That device belongs to marketing pages; see
`foundations.md`.

---

## Empty state

What a surface says when it holds nothing yet: a `Card`, an optional glyph tile, a title at
`headline-sm`, one or two lines of `body-md` in `on-surface-variant`, and at most two actions —
one `solid`, one `text`.

The glyph tile is 48 square at `radius-sm`, an accent fill with the glyph in that pair's ink at
22pt. It is the one decorative mark in the system, and it exists because a screen of grey cards
saying "nothing here yet" is the most joyless thing a reading app can show a teenager. One tile
per empty state, and the glyph names the missing thing — books for a library, people for a club.

The title says what is missing, the body says what the feature is for, the action starts it. No
illustration, no apology, and never a full-width gradient pill. An empty state that cannot be
acted on is a Notice instead.

---

## Settings group

A titled group of rows on one `Card`: `Section header` above, rows inside, separated by an
`outline-variant` hairline at 60%, inset to the row's leading padding. No gap between rows, no
card per row.

A settings screen is a list of facts and switches. Drawing each one as its own panel makes finding
anything harder, so grouping is the component and the group's title is the only heading.

---

## Settings row

One row inside a `Settings group`. Minimum height 44. Title at `body-md` medium leading, an
optional note under it at `label-sm` in `on-surface-variant`, and a trailing slot: a value at
`body-md` in `on-surface-variant`, a control, or a spinner.

| Role | Title colour | Chevron |
| --- | --- | --- |
| `normal` | `on-surface` | Only when the row opens something. |
| `action` | `primary` | Never — the title *is* the action. |
| `destructive` | `error` | Never. |

The note carries the truth the row cannot: what deleting removes, or what has to happen before
this row will work. It is **not** a place to explain the product's own gaps — "you cannot edit
this yet" and "this is stored locally" are notes about the build, not about the reader's account,
and they do not ship. A row with nothing true to add carries no note. A row that is not tappable gets no chevron. Choices — language, theme —
put their options **under** the title rather than squeezing chips onto the trailing edge.

---

## Search field

A `Field` in one line: pill, height 56, leading 17px glyph in `on-surface-variant`, hairline. No label above it — the placeholder names what is searchable ("Título ou
autor"), and a clear button appears only once there is text.

Search is a destination, not a filter: within a list, that is a `Chip` row.

---

## Removed

For the record, so nobody re-adds them:

- **InteractionCard** — a feed post. There is no feed.
- **Tooltip**, **Select** — pointer and desktop patterns. Native uses a Sheet or a Field.
- **Tabs** (segmented, in-content) — folded into Chip.
- **IconButton** — a Button with no label; use `text`/`tonal` at `sm` with an accessibility label.
- **Icon** — belongs to whatever icon set lands. See `foundations.md`.
