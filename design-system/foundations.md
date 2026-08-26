# Foundations mirror

This is the human-readable mirror of the values currently implemented by
`app-ios/Bookclub/BookclubTheme.swift`. The iOS implementation is the product source of truth.
Android mirrors this file in `app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt`.
If this document or Android disagrees with iOS, update the mirror; do not reinterpret the value.

---

## Colour

Two ramps per role: light first, dark second. These are the exact values in the live iOS theme.

| Role | Light | Dark | Use |
| --- | --- | --- | --- |
| `primary` | `#2447e0` | `#b3c5ff` | Every action, active state, link. |
| `on-primary` | `#ffffff` | `#00256e` | Text on a filled primary surface. |
| `primary-container` | `#3f63ff` | `#0d3392` | Tonal primary container. |
| `primary-fixed` | `#dde1ff` | `#28324a` | Tonal buttons, selected chips, avatar fill. |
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

The dark primary is intentionally the pale `#b3c5ff` used by the current iOS views. Its paired
foreground is `#00256e`. This mirror records that behavior; a future visual change begins in iOS.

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
| `headline-lg` | 32 / 40 (28 / 34 mobile) | Fraunces 800 | `-0.01em` |
| `headline-md` | 24 / 32 | Fraunces 700 | — |
| `headline-sm` | 20 / 28 | Fraunces 700 | — |
| `body-lg` | 18 / 28 | Plus Jakarta Sans 400 | — |
| `body-md` | 16 / 24 | Plus Jakarta Sans 400 | — |
| `label-bold` | 14 / 20 | Plus Jakarta Sans 700 | — |
| `label-sm` | 12 / 16 | Plus Jakarta Sans 500 | — |

- `headline-sm` is the card and row title. `headline-md` is a screen-level heading inside a
  sheet; `headline-lg` is the screen title. Three headline sizes on one screen is one too many.

- Body text never goes below 16 on a control — smaller text zooms the viewport on iOS Safari and
  reads as dense on a phone.
- Headlines balance; body text wraps pretty. Never centre a paragraph longer than one line.
- **Emphasis inside a headline uses weight or italic of the same family.** Never a second family.
- Leaderboard rank numerals are the one structural display exception: `headline-md` may render at
  120% as a low-contrast background mark behind the avatar, matching the artwork's atmospheric
  role rather than competing with the reader name.
- **No all-caps eyebrow labels.** A tiny uppercase tracked-out label above a heading is a
  marketing-page device; on a native screen use a plain section header at `label-bold`.

---

## Space

8px base.

| Token | Value | Use |
| --- | --- | --- |
| `s1` | 8 | Smallest grid unit. |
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
| `club-artwork-width` | 180 | Trailing illustration slot on the first-place reading leaderboard row. |
| `floating-action-compact` | 50 | Secondary bottom-right action, about 10% smaller than the standard action. |
| `floating-action` | 56 | Standard bottom-right floating action. |
| `floating-action-prominent` | 64 | Create action, with a 30px icon. |
| `control-height` | 56 | Standard input and large control. |
| `control-height-sm` | 40 | Small button/control. |
| `badge-height` | 28 | Non-interactive badge paint. |
| `tap-target` | 44 | Minimum. Applies to the hit area, not the paint. |
| `action-menu-width` | 208 | Compact member/action sheet content width. |

Button heights are 56 / 48 / 40. Card padding never goes below 16. A screen breathes at `stack-lg`
between blocks — cramming blocks at `gutter` is what makes a layout look like a form.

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
| `press` | `0 4px 12px rgba(36,71,224,.10)` | Any pressed element |

The current iOS tab bar is a solid `surface-container-lowest` band with a hairline. Sheets use
native presentation chrome over `surface`. There is no frosted body card and no blurred text.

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
| Finish burst | 600ms | `cubic-bezier(.05,.7,.1,1)` |
| Club tape pass | 18s | `cubic-bezier(.37,0,.63,1)`, linear seam, repeats |
| Auth backdrop drift | 48s | linear, repeats |

- **Press is scale `.98` plus reduced shadow blur.** That is the whole tactile vocabulary.
- Animate **transform and opacity only**. Never height, width, or position.
- Nothing loops except the auth backdrop, and that is one 48s linear drift. Product screens have
  two explicit exceptions: the small fire mark on the Club book with the most active readers,
  which is a restrained symbol pulse for live Club momentum, and the Club reading tape while its
  personal ReadingRecord is `reading`, which keeps the live shared-reading identity visible.
  Paused and other connected book states keep the tape still. Both loops stop under Reduce Motion.
- Every animation respects **reduce motion**: the state still changes, it just arrives instantly.
- No entrance animation on product screens. A reader who opens the library forty times a day does
  not want it staged for them each time.

---

## Icons

**No icon set was ever supplied.** The brief named Lucide as a substitution; nothing was
delivered, and iOS currently draws SF Symbols instead. Both are placeholders — see
`PROVENANCE.md`.

The shared size ramp is 12 / 14 / 18 / 20 / 24. Current iOS view-specific exceptions are a 17pt
search glyph, 22pt tab glyphs, and the 30pt prominent floating-action glyph. Android must preserve
the rendered proportions even when its icon font or vector bounds differ. Use one icon family,
inherit the semantic foreground, and never substitute emoji or Unicode symbols for icons.

---

## Voice

**A friend telling you about a book — not a platform announcing a feature.**

- Second person. Sentence case. Buttons 1–3 words. One sentence per idea.
- Concrete over enthusiastic: "Continue de onde você parou" beats "Bem-vindo de volta!".
- Errors name the next move and never blame: "Confira sua conexão e tente de novo."
- No hashtag genres, no follower counts, no "join the squad", no exclamation marks in chrome.
  That voice belonged to the social-feed product that was cancelled.
- Every string exists in Portuguese and English in one place per platform.
