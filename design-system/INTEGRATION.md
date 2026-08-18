# Design system — repo integration

> This file is **repo-owned**. Everything else in `design-system/` is **vendored** from the
> Claude Design project and must not be hand-edited. See "Re-importing" below.

## Provenance

| | |
| --- | --- |
| Source | `https://claude.ai/design/p/958712cd-05c0-4236-b038-cf3839c390f7` |
| Project name | Vivid Social Library Design System |
| Project type | `PROJECT_TYPE_DESIGN_SYSTEM` |
| Imported | 2026-08-17 |
| Files | 125, byte-identical to the remote project |

## Authority

This directory is the **single source of truth for all Bookclub surfaces** — iOS, Android and
web. When product code and this directory disagree, this directory wins and the product code is
the defect.

Read in this order before designing or reviewing any UI:

1. `CLAUDE.md` — the non-negotiables (short; read it every time).
2. `readme.md` — the full brand guide: content voice, visual foundations, iconography, gaps.
3. `guidelines/*.html` — 19 rendered specimen cards for colour, type, spacing, elevation, shape, motion.
4. `components/<group>/<Name>.prompt.md` — what a component is for and when to use it.
5. `components/<group>/<Name>.d.ts` — its props contract.

The React sources in `components/` and `ui_kits/` are the **reference implementation**, not a
dependency. Bookclub ships native iOS (SwiftUI) and has empty `app-android/` and `app-web/`
trees. Treat the JSX as an executable spec: match its geometry, states and token usage, not its
code.

## The non-negotiables, condensed

Full list in `CLAUDE.md`. The ones most often broken:

- **No purple or violet anywhere.** Primary is Electric Cobalt `#2447e0`.
- **Never hardcode** a colour, radius, spacing, shadow or type size. Resolve it from `tokens/`.
- **Montserrat** (700/800/900) headings, **Be Vietnam Pro** (400/500/700) body/UI. No serif.
- **Lucide icons only**, stroke width 2. No SF Symbols substitutions without flagging it.
- Pills for controls and chips, **24px cards**, **4px book covers**, 32px inputs, 8px checkbox.
- **No borders on cards.** Depth is cobalt-tinted ambient shadow.
- **Press = scale 98% + reduced shadow blur.** Hover changes colour only, never layout.
- **No emoji in product chrome.** (Note: `CLAUDE.md` permits sparing emoji in chips and playful
  headings; `readme.md` forbids it outright. `readme.md` is the later, fuller statement —
  **treat emoji as not allowed in chrome** and raise it with the design owner if a case comes up.)
- Brand vocabulary is fixed: **Hype** (never "Like"), Discuss, Share, Sprint, Shelf, Club, Story.

## Token mapping

`tokens/*.css` is canonical. Each platform mirrors these values exactly — same numbers, platform
naming. Nothing below is implemented yet; this table is the contract for when it is.

### Colour — `tokens/colors.css`

| Role | Value | SwiftUI | Compose |
| --- | --- | --- | --- |
| `--primary` | `#2447e0` | `Color.bookclubPrimary` | `colorScheme.primary` |
| `--on-primary` | `#ffffff` | `.bookclubOnPrimary` | `onPrimary` |
| `--primary-container` | `#3f63ff` | `.bookclubPrimaryContainer` | `primaryContainer` |
| `--secondary` | `#a53b22` | `.bookclubSecondary` | `secondary` |
| `--secondary-container` | `#fe7d5e` | `.bookclubSecondaryContainer` | `secondaryContainer` |
| `--tertiary` | `#00685c` | `.bookclubTertiary` | `tertiary` |
| `--error` | `#ba1a1a` | `.bookclubError` | `error` |
| `--surface` / `--background` | `#f8f9fa` | `.bookclubSurface` | `surface` |
| `--surface-container-lowest` | `#ffffff` | `.bookclubSurfaceCard` | `surfaceContainerLowest` |
| `--on-surface` | `#191c1d` | `.bookclubOnSurface` | `onSurface` |
| `--on-surface-variant` | `#414755` | `.bookclubOnSurfaceVariant` | `onSurfaceVariant` |
| `--outline-variant` | `#c6cad8` | `.bookclubOutlineVariant` | `outlineVariant` |

Gradients are **45°**, not horizontal: `--gradient-hype` is `#2447e0 → #fe7d5e`. In SwiftUI that
is `startPoint: .bottomLeading, endPoint: .topTrailing`.

### Shape — `tokens/shape.css`

`--radius-card` 24px · `--radius-input` 32px · `--radius-pill` 999px · `--radius-cover` **4px**
· `--radius-sm` 8px (checkbox only) · ghost border 2px · avatar ring 2px · progress height 12px.

Use `RoundedRectangle(cornerRadius:style: .continuous)` on iOS.

### Spacing — `tokens/spacing.css`

8px base. `stack-sm` 12 (inside a component) · `gutter` 16 (between siblings) · `stack-md` 24
(inside cards) · `stack-lg` 40 (between content blocks). Outside margin 20px on mobile. Control
heights 56/40. Tap target 44 minimum. Card padding never below 16.

### Type — `tokens/typography.css`

| Token | Size / line-height | Weight |
| --- | --- | --- |
| `display-lg` | 48 / 56, `-0.02em` | Montserrat 900 |
| `headline-lg` | 32 / 40 (28 / 34 mobile), `-0.01em` | Montserrat 800 |
| `headline-md` | 24 / 32 | Montserrat 700 |
| `body-lg` | 18 / 28 | Be Vietnam Pro 400 |
| `body-md` | 16 / 24 | Be Vietnam Pro 400 |
| `label-bold` | 14 / 20 | Be Vietnam Pro 700 |
| `label-sm` | 12 / 16 | Be Vietnam Pro 500 |

Both families load from Google Fonts in `tokens/fonts.css`. **Native apps must bundle the woff2
/ ttf files** — self-hosting is a delivery change only, no visual difference.

### Elevation — `tokens/elevation.css`

Shadows are **cobalt-tinted**, never neutral black:

- `--elevation-1` `0 10px 30px rgba(36,71,224,.08)` — cards
- `--elevation-2` `0 14px 40px rgba(36,71,224,.12)` — sheets
- `--elevation-3` `0 20px 56px rgba(36,71,224,.16)` — modals
- `--elevation-cta` `0 12px 28px rgba(36,71,224,.32)` — gradient CTAs
- `--elevation-press` `0 4px 12px rgba(36,71,224,.10)` — pressed
- Glass chrome: `rgba(255,255,255,.72)` + 20px blur (`.ultraThinMaterial` is the iOS approximation)

### Motion — `tokens/motion.css`

120ms press · 200ms colour/opacity · 360ms layout and progress · 600ms Hype sparkle burst.
Standard easing `cubic-bezier(.2,0,0,1)`; spring `cubic-bezier(.34,1.56,.64,1)` for toggles and
thumbs. Press scale `.98`.

## Current drift — iOS

### Reconciled — auth flow (2026-08-17)

`BookclubTheme.swift` was rebuilt as a token layer (`BookclubColor`, `BookclubSpace`,
`BookclubRadius`, `BookclubShadow`, `BookclubMotion`, `BookclubTextStyle`) plus native
equivalents of `Button`, `Card`, `Input` and the auth-kit scaffold. `AccountViews.swift` was
rewritten on top of it. The violet primary, the "Archival" parchment theme, the serif faces,
the off-scale radii, the neutral-black shadows and the `.985` press scale are **gone** —
nothing outside `BookclubTheme.swift` hardcodes a colour, radius, spacing, shadow or type size.

Screens conforming: landing, sign in, create account, password reset, email verification, home, account.

### Deliberate deviations — product decisions that outrank the vendored files

| Deviation | Where | Why |
| --- | --- | --- |
| The reader's own collection is a **library** (`biblioteca`), never a "Shelf" | `AppSettings.swift` (`BookclubCopy`), all product copy | The DS lists Shelf in its fixed brand vocabulary. The product owner rejected it: Bookclub is for teens, and "estante"/"shelf" reads as furniture, not as a collection. Club, Hype, Discuss, Share, Sprint and Story are unchanged. |
| `BookclubButtonStyle` takes `fullWidth` (default `true`) | `BookclubTheme.swift` | Mirrors the `fullWidth` prop on `components/core/Button.jsx`. Inline buttons pad `28/24/18pt` horizontally by size instead of stretching. |
| `BookclubTabBar` — the authenticated shell's bottom navigation | `BookclubTheme.swift`, `AppShellView.swift` | Ported from `ui_kits/mobile_app/AppShell.jsx` (`BottomNav`), which is a kit fixture rather than a `components/` entry: equal-width items, `--tap-target` minimum height, `--surface-container-lowest` over a `--surface-container-high` hairline, selected item in `--primary` at label weight 700. The kit's four-tab IA (Feed / Discover / Reading / You) is **not** adopted — Bookclub has Home and Account. |
| `BookclubButtonStyle.Variant.danger` | `BookclubTheme.swift` | `Button.d.ts` lists no destructive variant. This is the tonal geometry with `--error-container` / `--on-error-container`, used only for account deletion, so the one gradient surface per viewport is never spent on a destructive action. |
| `ReadingRoom` artwork as the auth backdrop | `Resources/Assets.xcassets/ReadingRoom.imageset`, `BookclubPatternBackground` | The DS ships no photography or illustration for backgrounds. The product owner supplied the isometric reading-room artwork; it repeats vertically at 5% opacity with faded tile edges, so it reads as texture over `--surface` rather than as a picture. |
| `BookclubPatternBackground` — a book-spine texture that drifts upward behind the auth and home surfaces | `BookclubTheme.swift` | Not in the DS. Three rows of rounded spines at 2.4–3.0% opacity on `--surface`, one 34s linear loop, `transform`-only, disabled under Reduce Motion. Below the DS's ambient-shadow threshold, so it never competes with the one allowed gradient surface. |
| `BrandMark` image asset in place of the Montserrat 900 wordmark | `Resources/Assets.xcassets/BrandMark.imageset`, `BookclubBrandTile` | The product owner supplied illustrated app artwork. `BookclubBrandTile` renders it when present and falls back to the wordmark tile when the imageset is empty. |

### Outstanding

| Violation | Where | Notes |
| --- | --- | --- |
| Neither brand family is bundled — every style falls back to the system face | `BookclubTheme.swift` | Sizes, weights, tracking and line heights are already the token values, so bundling Montserrat + Be Vietnam Pro changes letterforms only. `BookclubTextStyle.font` is the single swap point. The target has no `PBXFileSystemSynchronizedRootGroup`, so adding the files needs manual `pbxproj` + `UIAppFonts` edits. |
| SF Symbols instead of Lucide | `BookclubTheme.swift`, `AccountViews.swift` | `book.closed`, `envelope`, `lock`, `eye`, `arrow.left`, `exclamationmark.circle`, `checkmark.circle`. Lucide ships as SVG/webfont; no iOS asset was supplied. |
| No screens exist beyond auth and home | `app-ios/` | The library, clubs, reading tracking and notes are unbuilt. `HomeView`'s two actions are wired to a no-op `onNavigate` closure that is the seam they hang off. |

Anything built outside the auth flow starts from the token layer, not from the old theme.

## Known gaps — ask, do not invent

Carried from `readme.md`:

- **No logo file in the DS.** The wordmark is Montserrat 900 type — see `guidelines/brand-wordmark.html`.
  Bookclub supplies its own artwork through `BrandMark` (see deviations above).
- **No cover art or photography.** `BookCover` renders a gradient type-set placeholder.
- **No dark theme** is defined. Do not invent one.
- **Icons are a substitution** (Lucide, not a supplied set). Flag if the real product differs.
- The app kit's information architecture (Feed / Discover / Reading / You) is a **proposal**,
  inferred from the brief — not a recreation of a shipped product.

If a needed component does not exist, ask before inventing one.

## Re-importing

The vendored files are a mirror. To refresh them, re-download the project and replace the
directory wholesale — do not merge by hand:

```bash
diff -rq <fresh-export>/project design-system --exclude='.DS_Store' --exclude='INTEGRATION.md'
```

`INTEGRATION.md` is the only file in here that is ours. Everything else round-trips.
