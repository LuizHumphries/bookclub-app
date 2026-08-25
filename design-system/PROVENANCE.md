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
| `tokens/*.css` | Web custom properties nothing consumed. `foundations.md` is now canonical; each platform mirrors it in one file. |
| `styles.css`, `_ds_bundle.js`, `_ds_manifest.json`, `_adherence.oxlintrc.json`, `thumbnail.html`, `.thumbnail` | Web delivery and Claude Design tooling. |
| `uploads/` (2.2 MB) | Reference screenshots of the cancelled product. |
| `SKILL.md` | Superseded by `.claude/skills/bookclub-design/`. |
| `INTEGRATION.md` | Absorbed into `platforms/ios.md` and this file. |
| `InteractionCard` | A feed post. |
| `Tooltip`, `Select`, `Dialog`, `Tabs`, `IconButton`, `Icon` | Pointer and web patterns, or wrappers around things a native platform already has. See "Removed" in `components.md`. |
| Hashtag genres, social-proof counts, Sprints, streaks, Squad / Nook / Shelf vocabulary | Voice and features belonging to the cancelled product. |

**There is no `tokens.json`.** A machine-readable token file that no build step reads is exactly
the kind of dead weight this restructure removed. Canonical values live in the `foundations.md`
tables; each platform mirrors them in exactly one file, and that mirror is reviewable.

## Known gaps — ask, do not invent

| Gap | What happens today | What would close it |
| --- | --- | --- |
| **No icon set.** The brief substituted Lucide; nothing was ever delivered. | iOS draws SF Symbols. | An SVG set in `assets/icons/`, generated into platform families. |
| **No cover art, no photography.** | Book covers render as typeset placeholders. | Cover images from the API, plus a real placeholder treatment. |
| **The dark theme was not in the original brief.** The brief defined none and said not to invent one; the product owner asked for one anyway. | A dark column is now **authored** in `foundations.md` and mirrored 1:1 in `BookclubTheme.swift` — it is not derived. The primary was corrected from `#b3c5ff` (85% lightness, read as pale periwinkle when used as a fill) to `#5c7cff`, approved by the product owner. | The remaining dark values outside the primary ramp have not been reviewed against a filled-surface role the way the primary now has. |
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
product. If a design decision changes, change the file that states it — `foundations.md` for a
value, `components.md` for a contract, `platforms/*.md` for an implementation note — and update
the platform mirror in the same commit.

A deviation is only a deviation once it is written down. `platforms/ios.md` carries the table.
