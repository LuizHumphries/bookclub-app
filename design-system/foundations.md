# Foundations

The canonical values. Every platform mirrors this file in exactly one place
(`app-ios/Bookclub/BookclubTheme.swift`, later `app-android/.../Theme.kt`). When a platform
disagrees with this file, the platform is the defect.

---

## Colour

Two ramps per role: light first, dark second. Dark is a Bookclub addition — the source brief
defined none, and these values are **derived, not authored**. See `PROVENANCE.md`.

| Role | Light | Dark | Use |
| --- | --- | --- | --- |
| `primary` | `#2447e0` | `#5c7cff` | Every action, active state, link. |
| `on-primary` | `#ffffff` | `#001a4d` | Text on a filled primary surface. |
| `primary-container` | `#3f63ff` | `#7b95ff` | Pressed / hovered primary fill. Brighter than `primary` in **both** themes — pressing lifts, it never sinks. |
| `primary-fixed` | `#dde1ff` | `#28324a` | Tonal buttons, selected chips, avatar fill. |
| `on-primary-fixed-variant` | `#0a2bb3` | `#c8d3ff` | Text on `primary-fixed`. |
| `secondary` | `#a53b22` | `#ffb59f` | Hype only. Never a general accent. |
| `secondary-container` | `#fe7d5e` | `#7a2c14` | Hype gradient end, trending marks. |
| `tertiary` | `#00685c` | `#62fae3` | Reading progress and streaks only. |
| `error` | `#ba1a1a` | `#ffb4ab` | The only alert hue. |
| `error-container` | `#ffdad6` | `#5c0f0c` | Destructive tonal surfaces. |
| `on-error-container` | `#410002` | `#ffdad6` | Text on `error-container`. |
| `surface` | `#f8f9fa` | `#121416` | The page. |
| `surface-container-lowest` | `#ffffff` | `#1c1f21` | **Cards.** In dark this rises above the page instead of dropping below it, so "lowest" keeps meaning "the card". |
| `surface-container-high` | `#e1e3e4` | `#2b2f31` | Hairlines, separators, inert fills. |
| `on-surface` | `#191c1d` | `#e3e2e6` | Primary text. |
| `on-surface-variant` | `#414755` | `#c3c7cf` | Secondary text. Cobalt-leaning grey — never neutral. |
| `outline-variant` | `#c6cad8` | `#43474e` | Input and chip hairlines. |

**Why the dark primary is `#5c7cff` and not a pale tint.** The dark ramp previously
carried `#b3c5ff` — hue 225.8°, so never actually violet, but **85% lightness**. That is
the Material convention, where `primary` in a dark scheme is an *ink* laid on a dark
surface. Bookclub does not use it that way: `primary` is a **solid fill** for the CTA
pill and for active states, with `on-primary` as its label. A 85%-light fill under a
navy label renders as a pale periwinkle pill, which is the reading `CLAUDE.md` rule 1
exists to prevent. `#5c7cff` holds the same hue family (228.2°, against Electric
Cobalt's 228.8°) at full saturation and 68% lightness, so it stays unmistakably cobalt
whether it is filled or inked: 5.08:1 on the page, 4.56:1 on a card, and 4.61:1 against
`on-primary`. **Hue alone is not the test** — a value can sit in the cobalt band and
still read lavender if its lightness is wrong.

**Surfaces are never pure grey.** Every neutral leans cobalt.

### The gradient

`gradient-hype` — 45°, `#2447e0 → #fe7d5e`, bottom-leading to top-trailing. Its hues are **fixed
in both schemes**: it is brand identity, not a surface role, so it must not shift in dark.
Foreground on it is always `#ffffff`.

It belongs to **the Hype action and nothing else.** Not to primary buttons, not to headers, not
to empty states. At most one gradient surface exists in a viewport, and most viewports have none.

---

## Accents

Six fill/ink pairs. **A Bookclub addition** — the source brief has none, and a reading app for
teenagers that is nothing but cobalt on white reads as a bank. Derived, not authored; see
`PROVENANCE.md`.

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
| `stack-sm` | 12 | Inside one component. |
| `gutter` | 16 | Between siblings. |
| `stack-md` | 24 | Inside cards, between form fields. |
| `stack-lg` | 40 | Between content blocks. |
| `container-margin` | 20 | Page margin on mobile. |
| `club-artwork-width` | 180 | Trailing illustration slot on the first-place reading leaderboard row. |
| `floating-action-compact` | 50 | Secondary bottom-right action, about 10% smaller than the standard action. |
| `floating-action` | 56 | Standard bottom-right floating action. |
| `floating-action-prominent` | 64 | Create action, with a 30px icon. |
| `tap-target` | 44 | Minimum. Applies to the hit area, not the paint. |

Control heights 56 / 48 / 40. Card padding never below 16. A screen breathes at `stack-lg`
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

Glass is for pinned chrome only — tab bar, sheet scrims: 72% surface + 20px blur. Never a
frosted card, never blurred body text. On iOS that is `.ultraThinMaterial`.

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

- **Press is scale `.98` plus reduced shadow blur.** That is the whole tactile vocabulary.
- Animate **transform and opacity only**. Never height, width, or position.
- Nothing loops except the auth backdrop, and that is one 48s linear drift. Product screens have
  two explicit exceptions: the small fire mark on the Club book with the most active readers,
  which is a restrained symbol pulse for live Club momentum, and the Club reading tape on the
  book screen, which keeps the shared reading identity visible. Both stop under Reduce Motion.
- Every animation respects **reduce motion**: the state still changes, it just arrives instantly.
- No entrance animation on product screens. A reader who opens the library forty times a day does
  not want it staged for them each time.

---

## Icons

**No icon set was ever supplied.** The brief named Lucide as a substitution; nothing was
delivered, and iOS currently draws SF Symbols instead. Both are placeholders — see
`PROVENANCE.md`.

Whatever set lands: outline only, one family across the whole product, stroke width fixed
globally, sizes 12 / 14 / 18 / 20 / 24, `currentColor`. A floating Create action may use a 30px
glyph, exactly 25% larger than the standard 24px floating action glyph. Never fill an outline
glyph, never mix sets, never hand-draw an SVG path, never use an emoji or a unicode symbol as an
icon.

---

## Voice

**A friend telling you about a book — not a platform announcing a feature.**

- Second person. Sentence case. Buttons 1–3 words. One sentence per idea.
- Concrete over enthusiastic: "Continue de onde você parou" beats "Bem-vindo de volta!".
- Errors name the next move and never blame: "Confira sua conexão e tente de novo."
- No hashtag genres, no follower counts, no "join the squad", no exclamation marks in chrome.
  That voice belonged to the social-feed product that was cancelled.
- Every string exists in Portuguese and English in one place per platform.
