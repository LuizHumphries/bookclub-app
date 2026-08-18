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
| `primary` | `#2447e0` | `#b3c5ff` | Every action, active state, link. |
| `on-primary` | `#ffffff` | `#00256e` | Text on a filled primary surface. |
| `primary-container` | `#3f63ff` | `#0d3392` | Pressed / hovered primary fill. |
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

**Surfaces are never pure grey.** Every neutral leans cobalt.

### The gradient

`gradient-hype` — 45°, `#2447e0 → #fe7d5e`, bottom-leading to top-trailing. Its hues are **fixed
in both schemes**: it is brand identity, not a surface role, so it must not shift in dark.
Foreground on it is always `#ffffff`.

It belongs to **the Hype action and nothing else.** Not to primary buttons, not to headers, not
to empty states. At most one gradient surface exists in a viewport, and most viewports have none.

---

## Type

| Token | Size / line | Family & weight | Tracking |
| --- | --- | --- | --- |
| `display-lg` | 48 / 56 | Montserrat 900 | `-0.02em` |
| `headline-lg` | 32 / 40 (28 / 34 mobile) | Montserrat 800 | `-0.01em` |
| `headline-md` | 24 / 32 | Montserrat 700 | — |
| `body-lg` | 18 / 28 | Be Vietnam Pro 400 | — |
| `body-md` | 16 / 24 | Be Vietnam Pro 400 | — |
| `label-bold` | 14 / 20 | Be Vietnam Pro 700 | — |
| `label-sm` | 12 / 16 | Be Vietnam Pro 500 | — |

- Body text never goes below 16 on a control — smaller text zooms the viewport on iOS Safari and
  reads as dense on a phone.
- Headlines balance; body text wraps pretty. Never centre a paragraph longer than one line.
- **Emphasis inside a headline uses weight or italic of the same family.** Never a second family.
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
- Nothing loops except the auth backdrop, and that is one 48s linear drift.
- Every animation respects **reduce motion**: the state still changes, it just arrives instantly.
- No entrance animation on product screens. A reader who opens the library forty times a day does
  not want it staged for them each time.

---

## Icons

**No icon set was ever supplied.** The brief named Lucide as a substitution; nothing was
delivered, and iOS currently draws SF Symbols instead. Both are placeholders — see
`PROVENANCE.md`.

Whatever set lands: outline only, one family across the whole product, stroke width fixed
globally, sizes 12 / 14 / 18 / 20 / 24, `currentColor`. Never fill an outline glyph, never mix
sets, never hand-draw an SVG path, never use an emoji or a unicode symbol as an icon.

---

## Voice

**A friend telling you about a book — not a platform announcing a feature.**

- Second person. Sentence case. Buttons 1–3 words. One sentence per idea.
- Concrete over enthusiastic: "Continue de onde você parou" beats "Bem-vindo de volta!".
- Errors name the next move and never blame: "Confira sua conexão e tente de novo."
- No hashtag genres, no follower counts, no "join the squad", no exclamation marks in chrome.
  That voice belonged to the social-feed product that was cancelled.
- Every string exists in Portuguese and English in one place per platform.
