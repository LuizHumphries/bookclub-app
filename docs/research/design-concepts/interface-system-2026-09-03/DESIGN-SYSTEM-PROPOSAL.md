# Approved interface system direction

This is the approved visual direction and handoff for the current Bookclub product. The canonical
cross-platform visual-token and component contract is
[`design-system/design-tokens.json`](../../../../design-system/design-tokens.json); this document
explains its intent and screen composition. It does not override the live iOS source for product
behavior, information order, copy, navigation, or state. A deliberate implementation starts in
iOS for behavior, updates the token contract for visual values, and then updates the human-readable
mirror and Android parity in the same change. If a number here differs from the JSON, the JSON is
authoritative.

## 1. Product and visual model

**Name:** quiet editorial utility  
**Purpose:** make the current reading and club tasks easier to scan without making the app busier.  
**Visual signature:** expressive Fraunces headings, disciplined opaque surfaces, one faint literary
backdrop, and cobalt navigation/action emphasis.  
**Interaction signature:** obvious rows, one primary action per decision surface, calm transitions,
and native platform navigation.

The home screen continues to answer the same two primary questions: what am I reading, and where is
my club. A future badge preview is tertiary content and appears only after the current reading and
club projections.

## 2. Shared terminology

Use these terms in design, source, fixtures, and review comments:

- **Page** — the scroll/inset/background scaffold. It must not decide the relationship between all
  of its children.
- **Page flow** — independent screen-level blocks separated by `gap-page-section` (40).
- **Section** — a heading plus one related card, group, or collection. Heading-to-content is
  `gap-section-content` (12).
- **Group** — related form fields or settings rows. Group-to-group is `gap-group` (24) inside a
  modal/form flow or `gap-page-section` (40) when each group is a page section.
- **Field group** — label, control, helper/error. Label-to-control is `gap-label-control` (8);
  field-group-to-field-group is `gap-group` (24).
- **Row** — one horizontally scannable fact or action inside a grouped surface.
- **Status badge** — the existing non-interactive 28-high pill that states a fact such as Verified
  or Read. The canonical component name is `BookclubStatusBadge`.
- **Achievement medallion** — the round illustrated object that represents one reading milestone.
  It is not a status badge and is never used inline in prose or settings metadata.
- **Achievement tile** — medallion, title, description/state, and one accessibility label.
- **Achievement preview row** — one recent achievement plus a route to the full collection.
- **Page backdrop** — noninteractive top-of-page artwork that fades fully to the semantic surface.

When achievement work begins, prefer explicit source names such as `BookclubStatusBadge`,
`BookclubAchievementMedallion`, `BookclubAchievementTile`, and `BookclubAchievementPreview`. The
user-facing destination can still be named “Badges.”

## 3. Spacing grammar

The system is based on an 8-point grid with named optical and compositional exceptions. A value is
legal because its role is named, not because it looks close.

| Primitive | Value | Only valid use |
| --- | ---: | --- |
| `zero` | 0 | Intentional joining, never a missing decision |
| `tight-gap` | 2 | Optical separation inside compact metadata only |
| `micro` | 4 | Icon-to-label or two inseparable text fragments |
| `s1` | 8 | Label-to-control and smallest grid step |
| `stack-xs` | 10 | Named compact stack where 8 fails and 12 is excessive |
| `stack-sm` | 12 | Section heading-to-content and compact component stack |
| `s2` / `gutter` | 16 | Related siblings and dense row/card inset |
| `container-margin` | 20 | Mobile page horizontal inset only |
| `s3` / `stack-md` | 24 | Default card inset, field-group gap, modal group gap |
| `s4` | 32 | Reserved component/layout constant |
| `s5` / `stack-lg` | 40 | Independent page sections |
| `s6` | 48 | End spacing and reserved large step |

Hard rules:

1. Label to its control is always 8pt/dp.
2. One field group to the next is always 24pt/dp.
3. A section heading to its card/list is always 12pt/dp.
4. Independent Home, Account, Badges, and Club-detail sections are always 40pt/dp apart.
5. Mobile page margins are always 20pt/dp.
6. Default large-card content inset is 24pt/dp; dense settings rows use 16pt/dp.
7. Feature views contain no visible numeric spacing/radius/type literals. Values resolve through the
   platform theme. Zero is still named as `zero` when it communicates joining.
8. Do not change `BookclubPage` globally from 24 to 40. Make the scaffold spacing-neutral or give it
   a semantic `PageFlow`/`FormFlow` mode, then migrate call sites intentionally.

## 4. Typography

The proposal preserves the current families and roles.

| Token | Size / line | Face | Use |
| --- | --- | --- | --- |
| `display-lg` | 48 / 56 | Fraunces 900, WONK on | Home name and rare hero display only |
| `headline-lg` | 28 / 34 | Fraunces 800 | Screen identity and major page section headings |
| `headline-md` | 24 / 32 | Fraunces 700 | Sheet-level heading |
| `headline-sm` | 20 / 28 | Fraunces 700 | Card and row title |
| `body-lg` | 18 / 28 | Plus Jakarta Sans 400 | Introductory/supporting copy |
| `body-md` | 16 / 24 | Plus Jakarta Sans 400 | Body, settings rows, input text |
| `label-bold` | 14 / 20 | Plus Jakarta Sans 700 | Actions, field labels, emphasized metadata |
| `label-sm` | 12 / 16 | Plus Jakarta Sans 500 | Metadata and noninteractive status badges |

Rules:

- No all-caps eyebrow above a heading.
- No third font family and no arbitrary font size in feature code.
- Body copy does not go below 16 on controls.
- Standard Home names use `display-lg`, wrap to two lines, and never ellipsize. At an accessibility
  category, use the platform's scaled `headline-lg` composition and allow all required lines rather
  than shrinking below the role.
- Account has no redundant “Account” title. The identity header owns the screen-heading slot.
- One screen should not use all three headline sizes at once.

## 5. Color, surfaces, and contrast

Keep the existing semantic palette. The key light values are `surface #F8F9FA`,
`surface-container-lowest #FFFFFF`, `on-surface #191C1D`, `on-surface-variant #414755`, and
`primary #2447E0`. The key dark values are `surface #121416`, card `#1C1F21`,
`on-surface #E3E2E6`, `on-surface-variant #C3C7CF`, and primary `#B3C5FF`.

Measured WCAG contrast for core pairs:

- Light on-surface/surface: 16.26:1.
- Light secondary/surface: 8.83:1.
- Light primary/surface: 6.53:1.
- White/primary: 6.88:1.
- Dark on-surface/surface: 14.32:1.
- Dark secondary/surface: 10.89:1.
- Dark primary/surface: 10.86:1.
- Dark on-primary/primary: 8.29:1.

Mint is reading progress/completion only. Sunset remains Hype only. The cobalt-to-sunset Hype
gradient remains exclusive to Hype and is not a page background, badge fill, or generic CTA.
Content cards remain opaque and borderless with the existing cobalt-tinted elevation.

## 6. Shape, controls, and interaction sizes

- Cards: radius 24.
- Inputs: radius 32.
- Floating actions: radius 20 continuous squircle.
- Book covers: radius 4.
- Checkbox: radius 8.
- Pills, chips, and buttons: radius 999.
- Buttons: painted heights 56 / 48 / 40.
- Chips: painted height 36 in a 44pt iOS or 48dp Android target.
- Status badges: painted height 28 and never interactive.
- Minimum target: 44pt iOS; 48dp Android.
- Progress is always represented by color plus numeric value/state text.

## 7. Page backdrop contract

`PageBackdrop` has exactly five modes: `none`, `home`, `clubDetail`, `literary`, and
`achievements`.

- Artwork occupies at most the upper 30% of the viewport and is fully faded by 40%.
- Perceived line/glow opacity is capped at 8% against the page surface.
- The semantic page surface remains the terminal color; imagery never changes the card surface.
- Only one backdrop is present in a viewport.
- Dense text does not sit on linework. Localization and Dynamic Type are allowed to cover only the
  clean portion of the fade.
- The image is top-aligned, aspect-filled, clipped, noninteractive, and hidden from accessibility.
- iOS Increase Contrast/Reduce Transparency must fall back to solid navigation chrome; backdrop art
  remains static and never carries meaning.
- Android uses an ordinary image/background layer, not blur or emulated glass.

Suggested use:

- Home: `home`.
- Club detail: `clubDetail`.
- Account and Shared Reading detail: `literary`.
- Badges: `achievements`.
- Forms, Library, Search, and long data lists: `none` until a screen-specific review proves benefit.

The eight supplied background images are concept masters. Implementation must make the backdrop
optional so the product still works with the semantic surface alone.

## 8. Navigation and future Badges

The shell stays at five destinations in the current order. Badges is a shared pushed route:

```text
Home ── Achievement preview row ─┐
                                ├── Badges destination
Account ── Badges settings row ──┘
```

Rules:

- Home places the preview after Reading now and Your club. It never displaces either.
- Account places the Badges row after identity and before Profile.
- The Account identity keeps the existing Verified status badge; it is not an achievement.
- Badges summarizes earned/available count, then earned items, then locked items.
- Locked state uses a lock icon, text, and semantics; lowered chroma alone is insufficient.
- A badge can celebrate reading or club participation, but cannot alter a leaderboard or imply
  another person's attention.
- No coins, loot, streak-loss or shame language, confetti loops, or pay-to-progress language. Flame
  counters and Flame Tiers are allowed (owner decision; see the API repo docs/conventions/streak.md).
- Progress and next criterion are explicit. Examples in the concept are provisional product copy,
  not backend requirements.

## 9. Adaptive rules

The same information survives every adaptation:

- Four-stat strips use four columns at standard text. At iOS accessibility categories or Android
  `fontScale >= 1.5`, switch to a deterministic 2x2 grid.
- Achievement grids use two columns at standard text and width 360pt/dp or greater. Below 360 or at
  accessibility text, use one column.
- Account identity is horizontal at standard text and stacks vertically at accessibility text.
- Shared Reading selected-book copy precedes a fixed 180pt/dp art region at accessibility text; the
  existing standard split/fade composition remains at ordinary sizes.
- Settings values may wrap or move below their labels. Email and personal names are not silently
  truncated.
- Buttons grow vertically for wrapped labels; painted height is a minimum, not a clipping box.

## 10. Verification contract

The generated PNGs establish composition only. The canonical token contract is accepted now; the
actual implemented surfaces pass when all of the following are true:

1. Feature code contains no new visual number or color literals outside the two theme files.
2. iOS and Android token values match `design-system/design-tokens.json`, except the documented 44/48 target
   difference and native chrome substitutions.
3. Deterministic goldens exist for implemented Home, Account, and Club detail in English light,
   Portuguese dark, and at least one accessibility text case with long synthetic names/values.
4. Home's current stats, reading interaction, no-book Club state, and section order remain unchanged.
5. Account's current group order and rows remain unchanged; the future Badges row is documentation
   only until that route is implemented.
6. Badges remains a pushed route and the tab count remains five.
7. When the future Badges route is implemented, VoiceOver/TalkBack announces each achievement once
   as title, state, and criterion/progress; this approval does not implement or require that route.
8. Background images are absent from the accessibility tree and all live text retains at least 4.5:1
   contrast after compositing.
9. Controls meet 44pt iOS / 48dp Android targets at all text sizes.
10. Reduce Motion and Android animator scale remove decorative travel without removing state.

Run platform builds and deterministic visual checks from their own app directories using the
commands in `app-ios/AGENTS.md`, `app-android/AGENTS.md`, and `docs/product/visual-baselines.md`.
