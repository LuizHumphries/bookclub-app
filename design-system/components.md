# Components

Thirteen. Every screen is built from these — if a screen needs a fourteenth, that is a
conversation, not a local decision.

Each entry is a **contract**, not an implementation. Geometry, states and token usage are binding;
how a platform draws it is up to the platform. Values referenced here live in `foundations.md`.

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
| `hype` | `gradient-hype` | white | `level-2` | **Hype only.** See `foundations.md`. |

Sizes: `lg` 56 / 28 horizontal padding · `md` 48 / 24 · `sm` 40 / 18. Labels 1–3 words, sentence
case, never uppercase. Press is scale `.98` and reduced blur — no colour change, no ripple.
Loading replaces the label with a spinner in the foreground colour and keeps the width. Disabled
is 38% opacity, no shadow.

**Never** a full-width gradient pill. **Never** two solid buttons stacked.

---

## Card

A content surface: `surface-container-lowest`, `radius-card`, `level-1`, no border. Padding 24
(16 in dense lists).

A card exists to **group things that belong together and are separable from the page** — a book
in a list, a club, a settings group. A card that wraps the entire content of a screen is not a
card, it is a page with a rectangle drawn on it. Form fields sit on the page, not in a card.

`interactive` adds the press effect and requires the whole card to be the target.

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

Pill, height 32/28, `label-sm`. Unselected: `surface-container-lowest` + hairline. Selected:
`primary` fill, white label. Optional leading icon at 14, optional trailing dismiss.

Chips are for **filtering and single-choice selection**. Not decoration, not tags on a card, not
hashtag genres.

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

Circle, default 44. Photo, else initials on `primary-fixed` in `on-primary-fixed-variant` at
`label-bold`. One initial under 40, two above.

No gradient ring. The ring meant "live story" and there are no stories.

---

## Badge

A non-interactive status mark: pill, `label-sm`, 12px icon optional. Tones map to the colour
roles — `primary`, `tertiary` (progress), `error`, `neutral`.

Badges state facts ("3 capítulos", "Lido"). They never count other people's attention.

---

## Notice

An inline message block, full width, `radius-card`, tonal fill of its role, 16 padding, one
optional leading icon, `body-md` text.

| Tone | Fill | Use |
| --- | --- | --- |
| `info` | `primary-fixed` | Context the reader needs before acting. |
| `error` | `error-container` | A failure that is not tied to one field. |
| `success` | `tertiary` container | Confirmation that persists. |

Field-level errors belong on the Field. Transient confirmation is a Toast. A Notice is for
something that stays on screen.

---

## Sheet

The modal surface, and **the only one** — this system has no dialog and no popover. Bottom-anchored,
`radius-card` on the top corners only, `level-2`, drag handle, scrim at 32% `on-surface`.

Content is a title at `headline-md`, body, then actions stacked full-width — solid first,
`text` cancel below. Height is content-driven up to 90% of the screen, then it scrolls internally.
Slides in over 360ms; instant under reduce motion.

Destructive confirmation always names the object: "Excluir sua conta?" — not "Tem certeza?".

---

## Tab bar

Pinned bottom chrome: 72% surface with 20px blur, hairline top edge, one hairline-free row of
items. Icon 24 above `label-sm`. Active is `primary`, inactive `on-surface-variant`. No pill
behind the active item, no badge dots unless a count is real.

Two to five destinations, each a noun. Switching tabs never animates.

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
cover art crops the design. Default width 104, ratio 1.5, `level-1`.

Without art: `primary-fixed` fill with the title typeset at `label-bold`, wrapped, clipped at
four lines. **Not** a gradient placeholder — a gradient placeholder in a grid of real covers is
the most visible generated-looking surface in a reading app.

Title and author render as caption text under the cover, never over it.

---

## Removed

For the record, so nobody re-adds them:

- **InteractionCard** — a feed post. There is no feed.
- **Tooltip**, **Select** — pointer and desktop patterns. Native uses a Sheet or a Field.
- **Dialog** — replaced by Sheet; a centred modal on a phone is a web habit.
- **Tabs** (segmented, in-content) — folded into Chip.
- **IconButton** — a Button with no label; use `text`/`tonal` at `sm` with an accessibility label.
- **Icon** — belongs to whatever icon set lands. See `foundations.md`.
