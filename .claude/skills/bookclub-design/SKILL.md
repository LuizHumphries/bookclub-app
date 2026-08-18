---
name: bookclub-design
description: The Bookclub / Vivid Social Library design system — the source of truth for every Bookclub surface (iOS, Android, web). Use whenever designing, building, reviewing or critiquing any UI, screen, component, colour, type, spacing, icon or copy decision in this repo, and whenever producing mocks, prototypes or screenshots of Bookclub.
user-invocable: true
---

The design system is vendored in this repo at `design-system/`. It is the single source of
truth for all Bookclub surfaces. When product code and `design-system/` disagree, the design
system wins.

## Read in this order

1. `design-system/CLAUDE.md` — the non-negotiables. Short. Read it every time.
2. `design-system/INTEGRATION.md` — how this repo consumes it: token→platform mapping, the
   recorded iOS drift, and the re-import procedure. **Repo-owned; the rest is vendored.**
3. `design-system/readme.md` — full brand guide: content voice, visual foundations,
   iconography, gaps and assumptions.
4. `design-system/guidelines/*.html` — 19 rendered specimen cards.
5. `design-system/components/<group>/<Name>.prompt.md` then `<Name>.d.ts` — what a component is
   for, when to use it, and its props contract.

## The three that get broken most

- **No purple or violet.** Primary is Electric Cobalt `#2447e0`. The existing iOS code violates
  this; do not copy it.
- **Never hardcode** a colour, radius, spacing, shadow or type size — resolve it from
  `design-system/tokens/`.
- **Brand vocabulary is fixed:** Hype (never "Like"), Discuss, Share, Sprint, Shelf, Club, Story.

## Working rules

- The React sources in `components/` and `ui_kits/` are a **reference implementation**, not a
  dependency. Bookclub ships native SwiftUI. Match their geometry, states and token usage — not
  their code.
- Compose from existing components. Do not re-implement Button, Card, Chip, ProgressBar.
- If a needed component or asset does not exist, **ask — do not invent one.** Known gaps: no
  logo file, no cover art, no photography, no dark theme.
- For throwaway mocks and prototypes, copy assets out and emit static HTML linking
  `design-system/styles.css`. For production code, read the rules and apply them natively.
- Never hand-edit anything under `design-system/` except `INTEGRATION.md` — it is a mirror of
  the upstream Claude Design project and re-import overwrites it.
