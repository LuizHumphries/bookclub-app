# Foundations mirror

This is the human-readable explanation of the canonical three-layer contract in
[`design-tokens.json`](design-tokens.json). That JSON owns cross-platform visual values; the iOS
`BookclubTheme.swift` and Android `Theme.kt` files are runtime mirrors. The current iOS
implementation remains authoritative for product behavior, information order, copy, navigation,
and state. Platform-native geometry is documented alongside shared tokens so it remains reviewable,
but it does not redefine a shared token.

---

## Colour

Two ramps per role: light first, dark second. These are the exact values in the live iOS theme.

| Role | Light | Dark | Use |
| --- | --- | --- | --- |
| `primary` | `#2447e0` | `#b3c5ff` | Every action, active state, link. |
| `on-primary` | `#ffffff` | `#00256e` | Text on a filled primary surface. |
| `primary-container` | `#3f63ff` | `#0d3392` | Tonal primary container. |
| `primary-fixed` | `#dde1ff` | `#0d3392` | Tonal buttons, selected chips/mats, avatar fill. |
| `on-primary-fixed-variant` | `#0a2bb3` | `#c8d3ff` | Text on `primary-fixed`. |
| `secondary` | `#a53b22` | `#ffb59f` | Hype only. Never a general accent. |
| `secondary-container` | `#fe7d5e` | `#7a2c14` | Hype gradient end, trending marks. |
| `tertiary` | `#00685c` | `#62fae3` | Reading progress and streaks only. |
| `on-tertiary` | `#ffffff` | `#003731` | Text and symbols on a filled tertiary surface. |
| `tertiary-container` | `#008375` | `#008375` | Success notices and progress containers. |
| `error` | `#ba1a1a` | `#ffb4ab` | The only alert hue. |
| `error-container` | `#ffdad6` | `#5c0f0c` | Destructive tonal surfaces. |
| `on-error-container` | `#410002` | `#ffdad6` | Text on `error-container`. |
| `surface` | `#f8f9fa` | `#121416` | The page. |
| `surface-container-lowest` | `#ffffff` | `#1c1f21` | **Cards.** In dark this rises above the page instead of dropping below it, so "lowest" keeps meaning "the card". |
| `surface-container-low` | `#f3f4f5` | `#17191b` | Quiet controls and inset backgrounds. |
| `surface-container` | `#edeeef` | `#212426` | Mid-emphasis surface. |
| `surface-container-high` | `#e1e3e4` | `#2b2f31` | Hairlines, separators, inert fills. |
| `on-surface` | `#191c1d` | `#e3e2e6` | Primary text. |
| `on-surface-variant` | `#414755` | `#c3c7cf` | Secondary text. Cobalt-leaning grey — never neutral. |
| `outline` | `#757a8a` | `#8d91a0` | Strong outline and disabled foreground. |
| `outline-variant` | `#c6cad8` | `#43474e` | Input and chip hairlines. |

The dark primary remains the pale `#b3c5ff` action color, with paired foreground `#00256e`.
Selected chips and mats use the darker cobalt `primary-fixed` value `#0d3392` with
`on-primary-fixed-variant`, so their state stays unmistakably blue on dark surfaces. These values
are owned by `design-tokens.json`; a future product behavior change still begins in iOS, while a
deliberate visual-token change updates the JSON and both runtime mirrors together.

Low-opacity semantic tints are derived from the active palette, never stored as independent hues:
`primary-tint-10`, `tertiary-tint-10`, `tertiary-tint-16`, and `on-surface-tint-10`. The last is
reserved for the subtle 0.5px edge that keeps a book cover visible against a matching surface.
Personal-note controls additionally use `note-action-tint` (12%) behind their audience glyphs;
the note row border uses the active audience ink at `note-surface-border` (28%).

**Surfaces are never pure grey.** Every neutral leans cobalt.

### The gradient

`gradient-hype` — 45°, `#2447e0 → #fe7d5e`, bottom-leading to top-trailing. Its hues are **fixed
in both schemes**: it is brand identity, not a surface role, so it must not shift in dark.
Foreground on it is always `#ffffff`.

It belongs to **the Hype action and nothing else.** Not to primary buttons, not to headers, not
to empty states. At most one gradient surface exists in a viewport, and most viewports have none.

---

## Accents

Six fill/ink pairs from the current iOS theme. A reading app that is nothing but cobalt on white
reads as a bank; these pairs give content a stable identity without assigning status meaning.

| Pair | Fill light | Ink light | Fill dark | Ink dark |
| --- | --- | --- | --- | --- |
| `cobalt` | `#dde3ff` | `#1636b8` | `#1d2c62` | `#c7d3ff` |
| `sunset` | `#ffdcd0` | `#9c3418` | `#5b2416` | `#ffcbb8` |
| `amber` | `#ffe5b3` | `#744c00` | `#4d3200` | `#ffd591` |
| `clay` | `#ffd9de` | `#9d2f48` | `#5c1f2c` | `#ffc9d1` |
| `lagoon` | `#c9e7f5` | `#0d4f6c` | `#0d3c51` | `#b6dff2` |
| `moss` | `#dcecc4` | `#3e5a1e` | `#2c3d16` | `#cfe3b3` |

Personal note surfaces use these pairs semantically: all-club notes use `moss`, private notes use
`cobalt`, and explicit per-club notes use `amber`. This is the one compact collection surface
allowed to repeat per saved note; it is not a raised Card and carries no elevation. The notes header
policy is UI-only; it does not replace an annotation's persisted audience.

Rules:

- **No purple, no violet, no mint.** Purple is banned outright; mint is `tertiary` and belongs to
  reading progress alone, so it cannot also be decoration.
- An accent is **always the whole pair.** Ink never appears on a surface that is not its own fill.
- A pair is **picked from content, never chosen by hand** — hash the book title, the club name,
  the reader's name. The same book is the same colour on every screen and after every launch, so
  the hash must not be `String.hashValue` (seeded per process on Apple platforms).
- Accents **never carry meaning.** Status is `primary` / `error` / `tertiary`; an accent says
  "this is a different thing", never "this is a good thing".
- Where a surface sits **behind** a typeset cover of the same book, it takes the *next* pair
  rather than the same one — otherwise the cover dissolves into the card.
- A Club reading tape whose personal ReadingRecord is not `reading` renders its entire content
  accent pair at **45% saturation**. This state-emphasis token removes energy without replacing
  the pair with neutral grey; the actively reading state keeps the authored pair at full saturation.

### Rating grade ramp

Ratings use a five-step warm ramp. One through four are flat stops; five uses the two gold stops
as a diagonal sheen.

| Token | Light | Dark |
| --- | --- | --- |
| `grade-one` | `#8f6b52` | `#d2ab8d` |
| `grade-two` | `#a87a2c` | `#e2b76a` |
| `grade-three` | `#bb8a12` | `#f0c64a` |
| `grade-four` | `#c99404` | `#f8d045` |
| `grade-gold-deep` | `#c98f00` | `#f5c020` |
| `grade-gold-light` | `#f3c53f` | `#ffe392` |

---

## Type

Two families, both variable, both bundled from `/assets/fonts`:

- **Fraunces** — display and headlines only. A weight is a coordinate on `wght`; `opsz`
  always tracks the point size, `SOFT` is held at 22 (the unsoftened face is a sharp
  Victorian serif and this is a reading app for teenagers), and `WONK` is on at
  `display-lg` alone — its angled terminals are charm at 48pt and noise at 24.
- **Plus Jakarta Sans** — body, labels and every control. `wght` only.

| Token | Size / line | Family & weight | Tracking |
| --- | --- | --- | --- |
| `display-lg` | 48 / 56 | Fraunces 900, `WONK 1` | `-0.02em` |
| `headline-lg` | 28 / 34 | Fraunces 800 | `-0.01em` |
| `headline-md` | 24 / 32 | Fraunces 700 | — |
| `headline-sm` | 20 / 28 | Fraunces 700 | — |
| `body-lg` | 18 / 28 | Plus Jakarta Sans 400 | — |
| `body-md` | 16 / 24 | Plus Jakarta Sans 400 | — |
| `body-md-strong` | 16 / 24 | Plus Jakarta Sans 700 | — |
| `label-bold` | 14 / 20 | Plus Jakarta Sans 700 | — |
| `label-sm` | 12 / 16 | Plus Jakarta Sans 500 | — |

- `headline-sm` is the card and row title. `headline-md` is a screen-level heading inside a
  sheet; `headline-lg` is the screen title. Three headline sizes on one screen is one too many.

- Body copy and input/control values never go below 16 on a control — smaller text zooms the
  viewport on iOS Safari and reads as dense on a phone. `label-bold` (14) is the minimum interactive
  label; `label-sm` (12) is allowed only for noninteractive metadata and status badges.
- `body-md-strong` is the same 16 / 24 body role at weight 700. Use it for an inline topic label
  when emphasis must survive a surrounding body style; it does not introduce a smaller label size.
- Headlines balance; body text wraps pretty. Never centre a paragraph longer than one line.
- **Emphasis inside a headline uses weight or italic of the same family.** Never a second family.
- Leaderboard rank numerals are the one structural display exception: `headline-md` may render at
  120% as a low-contrast background mark behind the avatar, matching the artwork's atmospheric
  role rather than competing with the reader name.
- **No all-caps eyebrow labels.** A tiny uppercase tracked-out label above a heading is a
  marketing-page device; use a plain section header at `headline-lg` in `on-surface`. This is
  the original Club heading scale applied across the app; field labels remain `label-bold`.

---

## Space

8px base.

| Token | Value | Use |
| --- | --- | --- |
| `tight-gap` | 2 | Optical separation inside compact metadata. |
| `micro` | 4 | Tightly related text and icon-label pairs. |
| `s1` | 8 | Smallest grid unit. |
| `page-jump-gap` | 7 | Compact separation between the six bounded page-adjustment controls. |
| `stack-xs` | 10 | Compact vertical stack where 8 is too tight and 12 is too loose. |
| `s2` | 16 | Two grid units. |
| `s3` | 24 | Three grid units. |
| `s4` | 32 | Four grid units. |
| `s5` | 40 | Five grid units. |
| `s6` | 48 | Six grid units. |
| `stack-sm` | 12 | Inside one component. |
| `gutter` | 16 | Between siblings. |
| `stack-md` | 24 | Inside cards, between form fields. |
| `stack-lg` | 40 | Between content blocks. |
| `container-margin` | 20 | Page margin on mobile. |
| `card-padding` | 16 | Dense card inset. |
| `card-padding-lg` | 24 | Default card inset. |
| `bottom-content-inset` | 112 | Clears the persistent bottom navigation and floating actions. |
| `library-card-footer-base-height` | 18 | Base status/progress slot; every Library card resolves the same scaled height. |
| `avatar-profile` | 84 | Account identity avatar. |
| `avatar-default` | 44 | Default avatar in rows and lists. |
| `reading-dial` | 56 | Compact Home reading-progress dial. |
| `reading-dial-lg` | 76 | Large reading-progress dial. |
| `cover-lg` | 136 | Large detail cover. |
| `cover-hero` | 116 | Home hero cover. |
| `cover-md` | 84 | Standard list/detail cover. |
| `cover-sm` | 56 | Compact list cover. |
| `cover-inset` | 10 | Placeholder title inset on standard covers. |
| `cover-inset-sm` | 6 | Placeholder title inset on compact covers. |
| `divider-height` | 1 | List and settings separator. |
| `progress-bar-height` | 8 | Reading-progress track. |
| `home-club-min-height` | 126 | Stable Home Club card body. |
| `detail-metadata-gap` | 6 | Compact detail metadata stack. |
| `club-artwork-width` | 180 | Trailing illustration slot on the first-place reading leaderboard row. |
| `floating-action-compact` | 50 | Secondary bottom-right action, about 10% smaller than the standard action. |
| `floating-action` | 56 | Standard bottom-right floating action. |
| `floating-action-prominent` | 64 | Create action, with a 30px icon. |
| `control-height` | 56 | Standard input and large control. |
| `control-height-md` | 48 | Medium button/control. |
| `control-height-sm` | 40 | Small button/control. |
| `club-mark-lg` | 72 | Large circular Club identity mark. |
| `chip-height` | 36 | Interactive chip paint. |
| `badge-height` | 28 | Non-interactive badge paint. |
| `minimum-touch-target` | 44 iOS / 48 Android | Native minimum hit area; it does not enlarge the paint. |
| `action-menu-width` | 208 | Compact member/action sheet content width. |
| `tab-bar-height` | 76 | Android bottom-tab band. |
| `tab-indicator` | 56 × 36 | Android selected-tab pill. |
| `hero-height` | 340–520 | Android auth hero clamp across compact and tall screens. |
| `empty-artwork` | 48 | Shared empty-state artwork frame. |
| `empty-illustration` | 160 | Height of the optional empty-state illustration band at the top of the card. |
| `empty-icon` | 22 | Shared empty-state symbol. |

Button heights are 56 / 48 / 40. Card padding never goes below 16. A screen breathes at `stack-lg`
between blocks — cramming blocks at `gutter` is what makes a layout look like a form.

### Composition spacing rules

The token name describes the relationship; do not substitute a nearby value:

- `label-control` is **exactly 8pt/dp** (`s1`) between a field label and its control.
- `field-group` is **exactly 24pt/dp** (`s3` / `stack-md`) between one field group and the next,
  including form and modal flows.
- `section-content` is **exactly 12pt/dp** (`stack-sm`) between a section heading and its card or
  list.
- `page-jump-gap` is **exactly 7pt/dp** between the six bounded page-adjustment controls; it is a
  deliberate compact exception to the base rhythm so the row fits standard phone widths.
- `page-section` is **exactly 40pt/dp** (`s5` / `stack-lg`) between independent screen-level
  sections on Home, Account, Badges, and Club detail. A page scaffold must not silently replace
  this with form spacing.
- `page-horizontal-inset` is **exactly 20pt/dp** on mobile. `card-padding-lg` is 24pt/dp and dense
  cards/settings rows use 16pt/dp.

These are semantic aliases in `design-tokens.json`, not new primitive values. Feature code must
resolve spacing through the platform theme and may not introduce visible numeric spacing literals.

### Library card geometry

The `LibraryBookCard` component owns a two-column grid, 12pt/dp grid gap, 12pt/dp card inset,
12pt/dp horizontal cover inset, and an exact metadata grid: resolved `label-bold` line height × 2,
`micro` (4), then resolved `label-sm` line height × 1. A renderer must not approximate those rows
with minimum-line or reserve-space behavior. Accessibility text resolves the same scaled metadata
and footer heights for every card rather than letting content or status grow independently. Its
18pt/dp base footer contains the 8pt/dp progress track. Its cover slot is 2:3 (height-to-width 1.5)
for remote art, fallback art, and skeletons alike. Title length, image source, loading state, and
reading status may not change alignment or card height within a grid row.

---

## Page backdrop

`PageBackdrop` is a named, optional decorative layer with exactly five modes: `none`, `home`,
`clubDetail`, `literary`, and `achievements`. It is defined in the semantic and component layers of
[`design-tokens.json`](design-tokens.json), not assembled ad hoc by each screen.

- Art is top-aligned, aspect-filled, clipped, and occupies at most the upper 30% of the viewport;
  it is fully faded by 40% of the viewport.
- Perceived line/glow opacity is capped at 8% against the page surface. The semantic page surface
  remains the terminal color; imagery never changes an opaque card surface.
- In light appearance, the upper 22% is a title-safe zone. Keep its leading and center regions near
  `surface`; recognizable library linework belongs at the outer edges and stays under the same 8%
  ceiling. This rule is encoded in the master rather than approximated per screen.
- Only one backdrop may exist in a viewport. Dense text sits on the clean, faded portion rather
  than on linework. Localization and Dynamic Type may cover only that clean portion.
- The image is noninteractive and hidden from VoiceOver/TalkBack. Increase Contrast/Reduce
  Transparency use solid iOS navigation/control chrome; Android uses a normal image layer and does
  not emulate iOS glass.
- Suggested modes: `home` on Home; `clubDetail` on Club detail; `literary` on Account and the
  pushed Shared Reading detail; `achievements` on the Badges route; `none` on forms,
  Library, Search, and long data lists until a screen review says otherwise.
- The eight approved masters live under `assets/illustration/page-backdrop-*.png` and emit through
  `assets/scripts/build-app-assets.swift` as named iOS/Android mirrors. Adoption remains opt-in per
  screen and requires an iOS-led implementation plus post-compositing contrast verification.

---

## Adaptive composition

Adaptive behavior preserves the same information, action order, and semantic roles:

- Four-stat strips use four columns at standard text and a deterministic 2×2 grid at iOS
  accessibility sizes or Android `fontScale >= 1.5`.
- A stat card with a destination is one button whose accessible name is its label and value
  together, with a hint naming where it opens, at least 44pt/48dp tall; a stat card without one is
  plain text with no button trait. Pages and Days are never tappable.
- Achievement grids use four columns at standard width, three columns when the content width is
  below `360 - 2 × 20`pt/dp, and three columns at accessibility text. Coins are 72pt/dp in the
  collection, 96pt/dp for the single Home feature, and 200pt/dp in the detail sheet; hit targets
  remain 44pt/48dp.
- Account identity is horizontal at standard text and stacks vertically at accessibility text.
- Shared Reading selected-book copy precedes a fixed 180pt/dp art region at accessibility text;
  the standard split/fade composition remains at ordinary sizes.
- Settings values may wrap or move below labels. Email and personal names are never silently
  truncated. Buttons grow vertically for wrapped labels; painted height is a minimum, not a clipping
  box.

### Layout and state constants

These constants keep platform-native compositions deterministic without creating new colour or
spacing roles.

| Token | Value | Use |
| --- | --- | --- |
| `auth-hero-fraction` | `.58` | Auth screen hero share. |
| `launch-hero-fraction` | `.68` | Launch screen hero share. |
| `auth-hero-top-crop` | `.16` | Auth artwork top crop. |
| `reading-room-aspect` | `1402 / 1122` | Auth/reading-room artwork ratio. |
| `auth-pattern-tint` | `.06` | Decorative auth pattern opacity. |
| `auth-pattern-fade` | `.32 → .68` | Decorative pattern fade interval. |
| `hero-fade` | `.34 → .66` | Hero-to-surface fade interval. |
| `auth-hero-gradient-height` | `.68` | Auth hero gradient coverage. |
| `auth-hero-fade` | `.55 → .80` | Auth hero artwork fade interval. |
| `auth-hero-surface-alpha` | `.90` | Auth hero terminal surface opacity. |
| `inactive-tab-icon-scale` | `.94` | Android inactive tab glyph scale. |
| `sheet-scrim-alpha` | `.32` | Android modal sheet scrim. |
| `sheet-max-height-fraction` | `.90` | Content-sized sheets cap their detent at 90% of the active window height. |
| `disabled-alpha` | `.38` | Disabled control content. |
| `notification-categories-disabled-opacity` | `.70` | Whole subordinate notification rows when global consent is off; values remain visible and touch is blocked. |
| `home-carousel-inactive-dot-opacity` | `.90` | Inactive Home Reading now and Club page dots; the selected dot remains full-strength ink. |
| `badge-light-alpha` | `.16` | Primary medallion highlight foreground. |
| `badge-secondary-light-alpha` | `.088` | Primary medallion highlight accent. |
| `badge-in-progress-saturation` | `.30` | Restrained chroma for the next unearned milestone. |
| `badge-in-progress-opacity` | `.80` | Reduced emphasis for the next unearned milestone. |
| `accessibility-stack-font-scale` | `1.5` | Switch from side-by-side to stacked layouts. |
| `book-deck-visible-covers` | Club book count | One visible fan slot for every real Club book. |
| `book-deck-card-height` | `214` | Full-width cover-led drawer button. |
| `book-deck-blend-height` | `132` | Progressive blur and launch-style surface fade. |
| `book-deck-blur-radius` | `12` Android | Blur applied to the lower cover duplicate; iOS uses native material. |
| `book-deck-spread` | `88` for 3 / `108` for 4+ | Horizontal fan radius; larger collections divide it evenly. |
| `book-deck-two-cover-spread` | `64` | Symmetric two-cover separation. |
| `book-deck-scale` | `.90` base → `.95` four-cover inner pair → `1` odd center | Emphasis rises symmetrically without inventing a single lead in even decks. |
| `book-deck-side-rotation` | `6°` | Restrained default side-cover fan angle; four covers use `82° / 86° / 94° / 98°`. |
| `selected-book-body-padding` | `16` vertical / `24` leading | Compact body; its text determines height. |
| `selected-book-text-trailing-inset` | `124` | Space reserved for the trailing artwork at standard text sizes. |
| `selected-book-cover-width-fraction` | `.60` | Unframed artwork spans the right 60% of the card. |
| `selected-book-accessible-cover-height` | `180` | Artwork height below full-width accessibility copy. |
| `selected-book-leading-fade` | `0 → .12 → 1` opacity at `0 / .25 / .78` | Broad image mask; Android uses the inverse neutral-surface scrim. |
| `selected-book-bottom-fade` | `1 → 0` opacity from `.72 → 1` | Artwork fades into the neutral card above its footer. |
| `leaderboard-rank-alpha` | `.18` | Atmospheric rank numeral. |
| `leaderboard-first-rank-alpha` | `.24` | First-place rank numeral. |
| `badge-award-max-width` | `420` | Bounded native award-modal content width. |
| `badge-award-rise-distance` | `144` | Award medallion entrance travel. |
| `badge-perspective` | `.24` | Vertical-axis medallion perspective. |
| `badge-award-initial-scale` | `.64` | Award medallion entrance scale. |
| `badge-award-zoom-overshoot` | `.08` | Award medallion settle overshoot. |
| `badge-award-sparkles-delay` | `120ms` | Delay before decorative award sparkles. |
| `opacity-endpoints` | `0 / 1` | Shared transparent and fully opaque endpoints. |

---

## Shape

| Token | Value |
| --- | --- |
| `radius-pill` | 999 — controls, chips, buttons |
| `radius-card` | 24 |
| `radius-input` | 32 |
| `radius-floating-action` | 20 — icon-only bottom-right actions, rendered as continuous squircles |
| `radius-cover` | **4** — book covers stay sharp to protect the art |
| `radius-sm` | 8 — checkbox, the one non-pill control |
| `hairline` | 1 |
| `ghost-border` | 2 |
| `squircle` | 36 — the changelog modal's oversized corner |
| `avatar-ring` | 2 |

Use continuous (squircle) curvature where the platform offers it — `.continuous` on iOS.

---

## Elevation

Ambient, cobalt-tinted, **never neutral black**. Cards get shadow, never a border.

| Token | Value | Use |
| --- | --- | --- |
| `level-1` | `0 10px 30px rgba(36,71,224,.08)` | Cards |
| `level-2` | `0 14px 40px rgba(36,71,224,.12)` | Sheets |
| `level-3` | `0 20px 56px rgba(36,71,224,.16)` | Modals |
| `cta` | `0 12px 28px rgba(36,71,224,.32)` | Gradient Hype actions |
| `press` | `0 4px 12px rgba(36,71,224,.10)` | Any pressed element |

The iOS tab bar uses native material under a 72% `surface-container-lowest` overlay and a hairline;
Reduce Transparency or increased contrast replaces it with the opaque surface. Android keeps the
equivalent band opaque. Sheets use native presentation chrome over `surface`. There is no frosted
body card and no blurred text.

The single most-active Club book may carry the `primary` role as a 2px outline, in addition to
its ambient shadow. This is the one status-driven card outline; every other card remains borderless.

---

## Motion

| What | Duration | Curve |
| --- | --- | --- |
| Press | 120ms | `cubic-bezier(.2,0,0,1)` |
| Colour / opacity | 200ms | `cubic-bezier(.2,0,0,1)` |
| Layout, progress fill | 360ms | `cubic-bezier(.05,.7,.1,1)` |
| Toggle thumb | 360ms | spring `cubic-bezier(.34,1.56,.64,1)` |
| Finish / selected-book burst | 600ms | `cubic-bezier(.05,.7,.1,1)` |
| Random-book carousel | 4.8s after 420ms modal settle | `cubic-bezier(.76,0,.18,1)`, one pass sequence |
| Shared Reading waiting turn | 2.4s | `cubic-bezier(.2,0,0,1)`, repeats |
| Club tape pass | 18s | `cubic-bezier(.37,0,.63,1)`, linear seam, repeats |
| Auth backdrop drift | 48s | linear, repeats |
| What's new modal entrance | 900ms, staged in 80ms steps | `cubic-bezier(.05,.7,.1,1)`, one pass |

- Android's inactive tab glyph uses its own `.94` scale constant. It is not an alias for the
  `.98` press scale, which remains reserved for an active press gesture.
- **Press is scale `.98` plus reduced shadow blur.** That is the whole tactile vocabulary.
- Feature motion targets **transform and opacity only**. The Club book deck does not animate layout;
  its button delegates presentation to the native bottom sheet, so the sections below never move.
- Nothing loops except the auth backdrop, and that is one 48s linear drift. Product screens have
  three explicit exceptions: the small fire mark on the Club book with the most active readers;
  the Club reading tape while its personal ReadingRecord is `reading`; and the restrained 2.4s
  hourglass half-turn while a Shared Reading member waits for the next-book decision. Paused and
  other connected book states keep the tape still. Every product loop stops under Reduce Motion or
  the platform's disabled-animation setting.
- Every animation respects **reduce motion**: the state still changes, it just arrives instantly.
- No entrance animation on product screens. A reader who opens the library forty times a day does
  not want it staged for them each time. Opening the Club book drawer uses the platform sheet
  transition. The explicit random-book draw is a bounded exception: horizontal cover translation,
  followed by cover scale/opacity and confetti transforms. It never runs as page-entry decoration.
- The **What's new release modal** is the second bounded exception, and it earns it by appearing
  exactly once per release rather than forty times a day. The scrim fades first, the card rises and
  settles under it, the page art pulls into focus a beat later, and the copy and footer follow in
  80ms steps — one 900ms pass, transform and opacity only, nothing repeating. Advancing a page
  replays only the art's 620ms settle, so each feature arrives rather than snapping in. Reduce
  motion and the platform's disabled-animation setting skip the whole sequence: the modal is simply
  already there, fully composed.

---

## Icons

**No icon set was ever supplied.** The brief named Lucide as a substitution; nothing was
delivered, and iOS currently draws SF Symbols instead. Both are placeholders — see
`PROVENANCE.md`.

The shared size ramp is 12 / 14 / 18 / 20 / 24. Named exceptions are the 15pt compact cover
placeholder, 17pt search glyph, 22pt tab and empty-state glyphs, 30pt prominent floating-action
and rating glyphs, and 42pt celebration glyph. Android must preserve the rendered proportions even
when its icon font or vector bounds differ. Use one icon family, inherit the semantic foreground,
and never substitute emoji or Unicode symbols for icons.

---

## Voice

**A friend telling you about a book — not a platform announcing a feature.**

- Second person. Sentence case. Buttons 1–3 words. One sentence per idea.
- Concrete over enthusiastic: "Continue de onde você parou" beats "Bem-vindo de volta!".
- Errors name the next move and never blame: "Confira sua conexão e tente de novo."
- No hashtag genres, no follower counts, no "join the squad", no exclamation marks in chrome.
  That voice belonged to the social-feed product that was cancelled.
- Every string exists in Portuguese and English in one place per platform.

## Book-selection geometry

`BookclubSelection` mirrors across platforms: 4pt inset rim, 28pt inner radius inside the 32pt input
shell; 88pt minimum action rows; 272pt carousel stage with 24pt cover gaps; cover scale 0.92 → 1 and
neighbor opacity 0.18 on selection. Confetti uses 12 small 8pt marks at a 112pt radius. Duration-card
calendar rhythm uses a 7×4 grid, 3pt gaps, and 32pt height. Draw motion is local and cancellable, and
Reduce Motion skips travel and decorative confetti. Native SF Symbols use a light weight in the new
action rows; Android mirrors them with 1.25dp outline vectors on a 24-unit grid.
