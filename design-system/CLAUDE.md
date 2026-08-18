# Bookclub / Vivid Social Library — design system rules

This project **is** the design system. Anything built here or against it must follow these rules.

## Non-negotiables
- **No purple or violet anywhere.** Primary is **Electric Cobalt `#2447e0`** (`--primary`). Gradients are 45° cobalt → sunset orange (`--gradient-hype`).
- **Never hardcode colours, radii, spacing, shadows or type sizes.** Use the CSS custom properties from `styles.css` (`var(--primary)`, `var(--radius-card)`, `var(--stack-md)`, `var(--elevation-1)`, …).
- **Fonts:** Montserrat (700/800/900) for headings, Be Vietnam Pro (400/500/700) for body and UI. Nothing else.
- **Icons:** Lucide only, stroke width 2, via the `Icon` component. Never hand-roll SVG paths.
- **Shapes:** pills for controls and chips, 24px cards, 4px book covers (deliberately sharp). No borders on cards — depth comes from cobalt-tinted ambient shadows.
- **Press = scale 98% + reduced shadow blur.** Hover changes colour/tint only, never layout.
- **Emoji:** allowed sparingly in chips, genre labels and playful headings (🔥 ✨ 🚀), matching the product screens. Never in errors, settings or legal copy.
- **Brand vocabulary is fixed:** Hype (never "Like"), Discuss, Share, Sprint, Shelf, Squad, Nook, Club.
- Copy is sentence case, second person, short. UPPERCASE only for badges (`TRENDING`, `LIVE`) and eyebrows.

## Where things live
- `styles.css` — the only stylesheet to link. It `@import`s everything in `tokens/`.
- `components/{core,forms,feedback,social}/` — the 21 React primitives. Read the matching `<Name>.prompt.md` before using one.
- `ui_kits/mobile_app/` — Bookclub app screens (login, signup, home, discover, library, clubs, account).
- `ui_kits/website/` — marketing site.
- `guidelines/*.html` — foundation specimen cards.
- `readme.md` — full brand guide: content fundamentals, visual foundations, iconography, gaps.
- `SKILL.md` — Agent Skills wrapper for Claude Code.

## Building new surfaces
Compose from the existing components; do not re-implement Button, Card, Chip, ProgressBar etc. New screens should mirror the app kit's structure and density. If a needed component does not exist, ask before inventing one.

## Known gaps — ask, don't invent
No logo file (wordmark is set in Montserrat 900), no real cover art (`BookCover` renders a gradient placeholder), no dark theme, no photography.
