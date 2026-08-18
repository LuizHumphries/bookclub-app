# Vivid Social Library — Design System

A high-energy, Gen Z-focused **social reading platform**. The system deliberately rejects the "quiet library" trope: it reads like a short-form video feed that happens to be about books. Personality: **hype-driven, expressive, communal**.

Structurally it is Modern Minimalist — paper-white surfaces, heavy whitespace, an 8px rhythm — with **vaporwave-influenced electric accents** (cobalt → orange gradients) and **tactile digital surfaces** (98% press scale, ambient tinted shadows, glassmorphic overlays). Community-generated content (covers, reviews, reaction clips) is the hero; the chrome exists to point at it.

## Sources given

- A written brand + style brief (name, colour tokens, type scale, radii, spacing, elevation, shape and component notes), pasted into chat at kickoff. **This was the only source.**
- **No codebase, no Figma file, no repo, no decks, no logo files, no cover art, no icon assets were provided.** Everything below is derived from the brief; anything not in the brief is flagged as an assumption in "Gaps & assumptions".

## Products represented

| Surface | Where |
| --- | --- |
| **Vivid app** (iOS-scale mobile, the primary product) | `ui_kits/mobile_app/` |
| **Marketing website** (desktop, 1280 max) | `ui_kits/website/` |

Both are inferred product surfaces: the brief describes mobile (4-col, 20px margins, story-style containers) and desktop (12-col, 1280 max, masonry discovery) layouts, so one kit exists per surface.

---

## CONTENT FUNDAMENTALS

**Voice: a friend texting you about a book at 1am.** Confident, fast, funny, never precious about reading.

- **Person.** Second person for instructions and CTAs ("Start your shelf", "Your story"); first person plural only for platform promises ("We'll nudge you when it starts"). Never third-person corporate ("Users can…").
- **Casing.** Sentence case everywhere — headings, buttons, dialogs. UPPERCASE is reserved for badges (`TRENDING`, `LIVE`, `NEW`) and eyebrow labels. Never Title Case A Whole Sentence.
- **Length.** Buttons 1–3 words. Toasts under ~40 characters. Feature card bodies one sentence, max two. Hero headline under 8 words.
- **Named actions are brand vocabulary and never change:** **Hype** (not Like), **Discuss** (not Comment), **Share**, **Sprint** (a timed group reading session), **Shelf**, **Club**, **Story**.
- **Numbers are social proof.** Always concrete and formatted with separators: "1,284 hypes", "412 readers are in a sprint right now", "12 readers in · starts in 8 min". Never "lots of readers".
- **Hashtag genres.** Genres and tags are written hashtag-style in title-smash form: `#Romantasy`, `#YALit`, `#Booktok`, `#ReadingSprint`.
- **Time is relative and terse:** "2h", "5h", "22 min left", "Sprint tonight at 9."
- **Empty and error states are permissive, never scolding.** "Couldn't post that review" — not "Error: submission failed". "Bail anytime — the streak forgives once."
- **Emoji: no.** The brand gets its energy from gradients, sparkle motion and Montserrat Black, not from emoji. Reaction *content* users post may contain them; product chrome never does.

Examples of on-voice copy shipped in the kits: "Reading, but at feed speed." · "Finished at 3am. No regrets." · "Unpopular take: the sequel is better. Come argue with me in the club thread." · "7-day streak. 22 pages to beat yesterday." · "Built for readers who post".

---

## VISUAL FOUNDATIONS

### Colour
- **Primary — Electric Cobalt `#2447e0`**: main actions, active nav, links, brand-critical accents ("the magic of stories").
- **Secondary — Sunset Orange `#a53b22` / container `#fe7d5e`**: hype, trending, notifications. High-energy, used sparingly.
- **Tertiary — Neon Mint `#00685c` / fixed `#62fae3`**: positive feedback, progress fills, growth and streaks.
- **Error `#ba1a1a`** is the only alert hue; success borrows Neon Mint.
- **Surfaces are never pure grey.** Page `#f8f9fa`, cards `#ffffff`, tonal containers step `#f3f4f5 → #e1e3e4`. Text `#191c1d`, secondary text `#414755` (a cobalt-leaning warm grey — never a neutral grey).
- **Gradients** are 45° cobalt → orange (`--gradient-hype`) and mean *shared journeys*: primary CTAs, sprint bands, story rings, the wordmark. Max one gradient surface per viewport; never a gradient behind body copy.
- **Imagery vibe:** user-generated and warm — saturated, high-contrast, slightly grainy phone photography and cover art. No cool corporate stock, no b&w, no duotone overlays. Cover art is never tinted or filtered.

### Type
Montserrat (700/800/900) for all headings; Be Vietnam Pro (400/500/700) for body and UI. Display sizes take Black 900 at `-0.02em` to mimic editorial social posters. Scale: display-lg 48/56, headline-lg 32/40 (28/34 mobile), headline-md 24/32, body-lg 18/28, body-md 16/24, label-bold 14/20, label-sm 12/16. Labels are always 700 — high energy holds even at 12px. Long text uses `text-wrap: pretty`; headlines `text-wrap: balance`.

### Spacing & layout
8px base. `stack-sm 12` inside components, `gutter 16` between siblings, `stack-md 24` inside cards, `stack-lg 40` between content blocks (e.g. "Currently reading" vs "Friend activity"). Mobile: 4 columns, 20px outside margins, full-width cards and story-style vertical containers. Desktop: 12 columns, centred, max 1280px, masonry for discovery. Card padding never below 16px. Fixed elements: the app's bottom nav and the site's header are both sticky/fixed and both glass; nothing else pins.

### Elevation & depth
Hierarchy comes from **ambient tinted shadow and tonal layers, never borders**. Cards: `0 10px 30px rgba(36,71,224,.08)` — the cobalt tint is what keeps shadows "vibrant". Levels 2/3 deepen blur for sheets and modals. Gradient CTAs carry a heavier `0 12px 28px rgba(36,71,224,.32)`. Pressed states *reduce* blur (`--elevation-press`) while the element scales to 98% — a tactile push. Modals sit on 72% white with **20px backdrop blur** so the feed stays legible underneath (glassmorphism); the same glass is used for the mobile bottom nav and the site header.

### Shapes & borders
Ultra-rounded. Controls and chips are full pills (999px); cards 24px (`--radius-md`); inputs 32px; checkbox 8px (the single non-pill control); **book covers stay sharp at 4px** to protect cover art integrity. Borders are exceptional: 1px `--outline-variant` hairline on inputs and chips only, 2px cobalt on ghost buttons, 2px gradient ring on live avatars. Cards get no border at all.

### Motion
Fast and springy, never floaty. `120ms` press, `200ms` colour/opacity, `360ms` layout and progress fills, `600ms` for the Hype sparkle burst. Easing: `cubic-bezier(.2,0,0,1)` standard, `cubic-bezier(.05,.7,.1,1)` for expressive entrances, `cubic-bezier(.34,1.56,.64,1)` spring for toggles and thumbs. **Hover** shifts colour/tint (cobalt text, tonal fill) and never moves layout; **press** scales to 98% and drops shadow blur. The one decorative animation in the system is the Hype sparkle burst.

### Transparency & blur
Only two uses: glass chrome (header, bottom nav) and modal scrims, both `rgba(255,255,255,.72)` + `blur(20px)`. Tints (`rgba(36,71,224,.08/.10/.16)`) are used for progress tracks, highlight backgrounds and focus glows. No frosted cards, no translucent text.

---

## ICONOGRAPHY

**No icon assets were supplied.** The system standardises on **Lucide** (CDN, `lucide@0.451.0`) — closest match to the brief's "bold strokes / friendly geometric" language: 24px grid, 2px round-cap strokes, outline-only. **This is a substitution; flag it if the real product uses a different set.**

- Every glyph goes through the `Icon` component (`components/core/Icon.jsx`) — pass a Lucide name (`flame`, `timer`, `compass`, `book-open`, `message-circle`, `share-2`, `sparkles`, `users`, `zap`).
- **Stroke width is always 2.** Icons inherit `currentColor` and sit at 12/14/18/20/24px. Never fill an outline icon; never mix an icon set.
- Semantic glyph vocabulary: `flame` = Hype/trending, `timer` = sprint, `zap` = streak, `users` = club, `radio` = live, `trending-up` = growth, `star` = rating (the one place a filled-look glyph appears, coloured `--secondary-container`).
- **No emoji, no unicode-as-icon, no hand-drawn SVG.** If a needed glyph is missing from Lucide, ask rather than draw one.
- **No logo file exists.** Wherever a mark belongs, the brand name is set in Montserrat 900 at `-0.02em` — either white on `--primary`, or gradient-clipped on paper (see `guidelines/brand-wordmark.html`). `assets/` is intentionally empty of a mark; **supply the real logo and we'll swap it in**.

---

## Gaps & assumptions

- **Fonts** load from Google Fonts (Montserrat, Be Vietnam Pro) — both are the real families named in the brief, so this is a delivery method, not a substitution. Self-host the woff2 files for production and no visual change occurs.
- **Icons** are a substitution (Lucide) — see above.
- **No logo, no cover art, no photography** were provided. `BookCover` renders a gradient type-set placeholder in its absence; hero/feature areas use colour and type rather than imagery.
- **Product surfaces are inferred** from the brief's mobile/desktop layout rules; the app kit's information architecture (Feed / Discover / Reading / You) is a proposal, not a recreation.
- No dark theme is defined in the brief; none was invented.

---

## Index

| Path | What |
| --- | --- |
| `styles.css` | Global entry — @import list only. Link this one file. |
| `tokens/colors.css` | Ramps, semantic roles, gradients, tints |
| `tokens/typography.css` | Type tokens + `.vsl-*` utility classes |
| `tokens/spacing.css` | 8px scale, margins, control heights, grid |
| `tokens/shape.css` | Radii, border widths, progress height |
| `tokens/elevation.css` | Ambient shadows, press shadow, blur, scrim |
| `tokens/motion.css` | Durations, easings, press scale |
| `tokens/fonts.css` | Google Fonts import + family tokens |
| `guidelines/*.html` | 19 specimen cards (Colors, Type, Spacing, Brand) |
| `components/core/` | Icon, Button, IconButton, Card, Badge, Chip, Avatar, Tabs |
| `components/forms/` | Input, SearchField, Select, Checkbox, Radio, Switch |
| `components/feedback/` | ProgressBar, Dialog, Toast, Tooltip |
| `components/social/` | InteractionCard, HypeButton, BookCover |
| `ui_kits/mobile_app/` | Vivid app — 4 interactive screens + shell (`index.html`) |
| `ui_kits/website/` | Marketing home page (`index.html`) |
| `thumbnail.html` | Homepage tile |
| `SKILL.md` | Agent Skills wrapper for use in Claude Code |

Each component directory also carries `<Name>.d.ts` (props contract) and `<Name>.prompt.md` (what & when + usage example), plus one `@dsCard` HTML showing its states.

### Intentional additions
- **`Icon`** — a thin Lucide wrapper. Needed because no glyph set was supplied; it keeps stroke width and sizing consistent and gives us one place to swap sets when the real icons arrive.
- **`SearchField`** — the brief's discovery/masonry feed implies a search entry point; it is Input geometry in a full pill, not a new pattern.
- **`HypeButton`, `InteractionCard`, `BookCover`, `ProgressBar`** are all named explicitly in the brief's Components section.

### Starting points
`Button` (Core), `HypeButton` + `InteractionCard` (Social), the mobile app shell (Mobile app), and the marketing home page (Website).
