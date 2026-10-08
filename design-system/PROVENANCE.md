# Provenance

Where this system came from, what was removed from it, what is still missing, and how to change
it.

## Origin

| | |
| --- | --- |
| Source | `https://claude.ai/design/p/958712cd-05c0-4236-b038-cf3839c390f7` |
| Project name | Vivid Social Library Design System |
| Imported | 2026-08-17, 125 files, byte-identical to the remote project |
| Restructured | 2026-08-18 — **this directory is now repo-owned** |

The approved interface-system package dated 2026-09-03 promoted its visual direction into
[`design-tokens.json`](design-tokens.json) on 2026-09-03. That file is now the single source of
truth for portable visual values, aliases, component contracts, adaptive rules, backdrop behavior,
and verification requirements. It does not replace the iOS source of truth for product behavior.

The original brief was a written brand + style document pasted into chat. **There was no codebase,
no Figma file, no logo, no cover art and no icon set** — everything in the import was derived from
that one document.

## What was cut, and why

The import described a **Gen Z social reading feed** plus a marketing website. The product owner
cancelled that product: Bookclub is clubs and a personal library, with no feed, no messaging and
no follower graph. Most of the import was therefore spec for software nobody is building.

| Removed | Why |
| --- | --- |
| `ui_kits/website/` | No marketing site in scope. |
| `ui_kits/mobile_app/` | A React prototype of the cancelled feed product, including a Feed / Discover / Reading / You tab bar that was never adopted. |
| `components/**/*.jsx`, `*.d.ts`, `*.card.html` | A React reference implementation for a product that ships SwiftUI and Compose. The contracts survive in `components.md`. |
| `guidelines/*.html` | 19 rendered specimen cards. Their content is the tables in `foundations.md`. |
| `tokens/*.css` | Web custom properties nothing consumed. The approved portable contract is now `design-tokens.json`; iOS and Android theme files are runtime mirrors. |
| `styles.css`, `_ds_bundle.js`, `_ds_manifest.json`, `_adherence.oxlintrc.json`, `thumbnail.html`, `.thumbnail` | Web delivery and Claude Design tooling. |
| `uploads/` (2.2 MB) | Reference screenshots of the cancelled product. |
| `SKILL.md` | Superseded by `.claude/skills/bookclub-design/`. |
| `INTEGRATION.md` | Absorbed into `platforms/ios.md` and this file. |
| `InteractionCard` | A feed post. |
| `Tooltip`, `Select`, `Dialog`, `Tabs`, `IconButton`, `Icon` | Pointer and web patterns, or wrappers around things a native platform already has. See "Removed" in `components.md`. |
| Hashtag genres, social-proof counts, Sprints, social or competitive streak mechanics (the personal reading-streak counter and Flame Tiers are approved; see `components.md`), Squad / Nook / Shelf vocabulary | Voice and features belonging to the cancelled product. |

**`design-tokens.json` is the only canonical visual-token document.** `BookclubTheme.swift` and
`Theme.kt` are the runtime mirrors; `foundations.md` is the human-readable explanation and
`components.md` is the component/state handoff. Parity automation should compare both platform
themes against the JSON wherever values can be compared mechanically. Do not create a second
`tokens.json`, CSS token file, or proposal contract with copied values.

The old machine-readable proposal contract was removed after promotion. The approved concept
package links directly to `design-system/design-tokens.json`; there is no second editable token
file to drift from it.

The original four generated page-backdrop masters were promoted from that approved concept
package to `assets/illustration/page-backdrop-*.png`. The approved Home and Club-detail scenes were
later recovered as their own light/dark masters because collapsing those screen concepts into the
generic `literary` pair erased their visual identity. `assets/scripts/build-app-assets.swift` emits
stable `PageBackdropHome*`, `PageBackdropClubDetail*`, `PageBackdropLiterary*`, and
`PageBackdropAchievements*` iOS names plus snake_case Android names. They remain optional
decorative layers; a screen must opt into them through the `PageBackdrop` contract and preserve
its fade/opacity/accessibility rules.

## Known gaps — ask, do not invent

| Gap | What happens today | What would close it |
| --- | --- | --- |
| **No icon set.** The brief substituted Lucide; nothing was ever delivered. | iOS draws SF Symbols. | An SVG set in `assets/icons/`, generated into platform families. |
| **No cover art, no photography.** | Book covers render as typeset placeholders. | Cover images from the API, plus a real placeholder treatment. |
| **The dark theme was not in the original brief.** | The current iOS view palette is authoritative: dark primary is `#b3c5ff`, on-primary is `#00256e`, and primary-container is `#0d3392`. The portable and Android mirrors use those exact values. | A deliberate iOS redesign followed by regenerated mirrors. |
| **The reading-room artwork is a 1320px re-export**, not the original. | Used near full-bleed on auth, where the softness is visible. | The original at 2048px or wider in `assets/illustration/`, then re-run the generator. |
| **No logo file.** | The product owner's illustrated artwork stands in as `BrandMark`. | A real mark, or a decision that the artwork *is* the mark. |
| **No image host.** A club image and a book cover both travel as a *string field* on the resource, and the API rejects one much over 2KB. | `AppSettings.imageReference` has to squeeze a picked club photo to a **64×64 JPEG at quality 0.2** to make it fit — the smallest of three sizes and three qualities it tries. There is nothing wrong with the reader's photo; that is simply the largest thing the field can hold. The iOS club header therefore stopped drawing it at 240pt (where it was visibly blocky) and draws it at 48–72pt in `ClubMark`, with typeset initials on an accent pair when there is none. `ClubImageCache` also keeps the full local selection in memory, so it looks right on the picking device until relaunch and nowhere else. | An upload endpoint returning a URL — for club images and cover art both. Until then the header must not promise a photograph. |

## Closed gaps

| Was | Now |
| --- | --- |
| **No brand fonts bundled** — Montserrat and Be Vietnam Pro were named but never shipped, so every style fell back to the system face. | Neither family was ever supplied. The families were replaced with **Fraunces** (display) and **Plus Jakarta Sans** (body), both OFL, both bundled as variable TTFs in `/assets/fonts` and registered through `UIAppFonts`. `foundations.md` states the axes; `BookclubTextStyle` is the single mirror. |

## Changing this system

This is no longer a vendored mirror. **Edit these files directly**; there is nothing upstream to
round-trip to, and re-importing the Claude Design project would restore the cancelled feed
product. If a product behavior or information-order decision changes, change the iOS
implementation first. If a visual token changes, update `design-tokens.json` first, then
`BookclubTheme.swift`, `foundations.md`, `components.md`, visual baselines, and `Theme.kt` in the
same change. Update the screen matrix for behavior and record any platform-native substitution in
the corresponding platform document. A platform-native substitution is complete only once its
platform document records it.
