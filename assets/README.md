# assets

Every image the product ships, in one place, at its largest available size. iOS, Android and
web all generate their own copies from here — nobody edits a platform asset by hand.

```
assets/
  brand/         app icons and marks
  fonts/         the two brand families, variable TTFs, with their licences
  illustration/  artwork used inside the product
  scripts/       the generator
```

## Regenerating

From the repo root:

```sh
swift assets/scripts/build-app-assets.swift
```

That rewrites `app-ios/.../Assets.xcassets` (icons, marks, artwork at 1x/2x/3x), copies the
fonts into `app-ios/Bookclub/Resources/Fonts/`, and, once the Android project exists,
the drawable and adaptive launcher resources under `app-android/app/src/main/res/`. Generated
files are committed so a clean checkout builds without running anything — but they are **outputs**. Change a master,
re-run, commit the result. If a platform asset and a master disagree, the master is right.

## Masters

The six Nookling masters were refined in place on 2026-09-05. On 2026-09-06, A1–A4 and A6
received closer, fuller framing using A5 Cozy as the reference. Their palettes, labels, and
resource names are preserved. See the [generation record](brand/generation-report.md) for
the image map, native dimensions, and exact prompts.

Android launcher aliases use generated adaptive icons: each combines the master’s corner
color as its background with the complete artwork inset into the adaptive layer’s visible
area. This lets Android apply its native launcher/splash mask without a white legacy-icon
plate. The picker previews continue to use the same square masters.

| File | Size | What it is |
| --- | --- | --- |
| `brand/app-icon-nookling-a1.png` | 1254² | Default Nookling app icon and the shared `BrandMark` source. |
| `brand/app-icon-nookling-a2.png` | 1254² | Selectable Nookling app icon A2. |
| `brand/app-icon-nookling-a3.png` | 1254² | Selectable Nookling app icon A3. |
| `brand/app-icon-nookling-a4.png` | 1254² | Selectable Nookling app icon A4. |
| `brand/app-icon-nookling-a5.png` | 1254² | Selectable Nookling app icon A5. |
| `brand/app-icon-nookling-a6.png` | 1254² | Selectable Nookling app icon A6. |
| [`illustration/reading-room.png`](illustration/reading-room-generation-report.md) | 1402 × 1122 | The corrected two-hand gouache-and-colored-pencil isometric reading room. The auth artwork. |
| [`illustration/library-empty.png`](illustration/library-empty-generation-report.md) | 1254 × 1254 | Text-free gouache-and-colored-pencil open book, growing sprout, and stacked books for the Library empty state; emits as `LibraryEmpty` / `library_empty`. |
| [`illustration/home-empty-club.png`](illustration/home-empty-club-generation-report.md) | 1536 × 1024 | Text-free editorial illustration of four friends reading together; trailing-side art on Home's empty club card; emits as `HomeEmptyClub` / `home_empty_club`. |
| [`illustration/home-empty-reading.png`](illustration/home-empty-reading-generation-report.md) | 1536 × 1024 | Text-free editorial illustration of a quiet reading nook with an open book; trailing-side art on Home's empty reading card; emits as `HomeEmptyReading` / `home_empty_reading`. |
| `illustration/club-reading-book.png` | 1698 × 926 | A text-free cosmic open book used as a quiet Club book-card treatment. |
| [`illustration/club-limit-coming-soon.png`](illustration/club-limit-coming-soon-generation-report.md) | 1536 × 1024 | Text-free Nookling reading scene used at the top of the Free-tier Club-limit sheet; emits as `ClubLimitComingSoon` / `club_limit_coming_soon`. |
| [`illustration/club-book-limit-coming-soon.png`](illustration/club-book-limit-coming-soon-generation-report.md) | 1536 × 1024 | Text-free future-book queue illustration used only in the full Add-to-Club picker; emits as `ClubBookLimitComingSoon` / `club_book_limit_coming_soon`. |
| `illustration/review-nook-light.png` / `review-nook-dark.png` | — | Writing-nook art shown blurred (10pt), 30% opacity, faded toward the bottom, at the top of the note/review composer and the "view more" sheets (`components.nookArt`); emits as `ReviewNookLight`/`ReviewNookDark` / `review_nook_light`/`review_nook_dark`. |
| `illustration/page-backdrop-home-light.png` | 853 × 1844 | Approved Home shelf, plant, and open-book scene for light appearance; emits as `PageBackdropHomeLight` / `page_backdrop_home_light`. |
| `illustration/page-backdrop-home-dark.png` | 853 × 1844 | Approved Home scene for dark appearance; emits as `PageBackdropHomeDark` / `page_backdrop_home_dark`. |
| `illustration/page-backdrop-club-detail-light.png` | 853 × 1844 | Approved two-reader Club-detail scene for light appearance; emits as `PageBackdropClubDetailLight` / `page_backdrop_club_detail_light`. |
| `illustration/page-backdrop-club-detail-dark.png` | 853 × 1844 | Approved Club-detail scene for dark appearance; emits as `PageBackdropClubDetailDark` / `page_backdrop_club_detail_dark`. |
| `illustration/page-backdrop-literary-light.png` | 853 × 1844 | Approved light literary backdrop with a top-22% title-safe zone; emits as `PageBackdropLiteraryLight` / `page_backdrop_literary_light`. |
| `illustration/page-backdrop-achievements-light.png` | concept master | Approved achievements page backdrop for light appearance; emits as `PageBackdropAchievementsLight` / `page_backdrop_achievements_light`. |
| `illustration/page-backdrop-literary-dark.png` | concept master | Approved literary page backdrop for dark appearance; emits as `PageBackdropLiteraryDark` / `page_backdrop_literary_dark`. |
| `illustration/page-backdrop-achievements-dark.png` | concept master | Approved achievements page backdrop for dark appearance; emits as `PageBackdropAchievementsDark` / `page_backdrop_achievements_dark`. |
| [`illustration/club-reactions-card.png`](illustration/reactions-generation-report.md) | 1774 × 887 | Shared cohesive-scene, text-free 2:1 Reactions card artwork with no discrete reaction chips; emits as `ClubReactionsCard` / `club_reactions_card`. |
| `illustration/page-backdrop-reactions-light.png` | 853 × 1844 | Deterministic light Reactions page composition derived from the shared card master; emits as `PageBackdropReactionsLight` / `page_backdrop_reactions_light`. |
| `illustration/page-backdrop-reactions-dark.png` | 853 × 1844 | Deterministic dark Reactions page composition derived from the shared card master; emits as `PageBackdropReactionsDark` / `page_backdrop_reactions_dark`. |
| `illustration/badges/*.png` | 38 catalogue masters + 1 special × 1254² | Achievement medallion masters keyed by badge IDs; see [`illustration/badges/README.md`](illustration/badges/README.md). |
| `fonts/Fraunces-Variable.ttf` | — | Display and headlines. Variable: `wght` 100–900, `opsz` 9–144, `SOFT` 0–100, `WONK` 0–1. OFL, licence beside it. |
| `fonts/PlusJakartaSans-Variable.ttf` | — | Body, labels and controls. Variable: `wght` 200–800. OFL, licence beside it. |

Rules for a master: **square for icons**, no alpha (the App Store rejects transparent icons),
no baked-in text — copy is localized and cannot live inside a picture — and no platform
chrome such as pre-rounded corners or drop shadows.

Page-backdrop masters are shared, decorative assets owned by
[`design-system/design-tokens.json`](../design-system/design-tokens.json). The asset generator
emits stable named iOS and Android mirrors for all ten light/dark mode variants so the runtime can
select them without embedding paths. Adoption remains opt-in per screen: keep their top-30%-art /
40%-fade / 8%-perceived-opacity contract intact and keep them hidden from accessibility. The
Reactions backdrop aspect-fits its landscape source and feathers both actual image edges before
the terminal-surface fade. Every light
master additionally reserves the upper 22% as a title-safe zone, with recognizable lines at the
outer edges rather than behind leading or centered headings.
They are already phone-sized, include the terminal surface, and carry the approved fade, so the
generator preserves their pixels as one iOS 2x image and one Android `drawable-nodpi` image per
appearance instead of synthesizing larger density variants.

## Known gaps

- There is **no interface-symbol icon set.** The design system specifies Lucide, nothing was supplied, and iOS
  currently substitutes SF Symbols. A real set belongs in `assets/icons/` as SVG, with the
  generator producing platform families from it.
- There is **no cover art and no photography.** Book covers render as typeset placeholders.

## Streak frame accents

`illustration/streak-frame/{drop,flame,flame-large,curl,cluster,laurel-flame,corner-bracket}.svg` are
the original vector accents drawn on the Home streak calendar frame, one set per flame tier
(`components.streakCalendar.tier.*.accents`, sizes in `components.streakCalendar.frame`). They are
decorative, transparent, bitmap-free and work on light and dark surfaces. iOS converts them into
the `streak-frame-<name>` imagesets in `Assets.xcassets` and Android into `drawable/streak_frame_<name>.xml`
vector drawables (gradients preserved). The generator emits the iOS `streak-frame-<name>` imagesets
from these masters (`swift assets/scripts/build-app-assets.swift`); edit the root SVG, re-run, commit.
The Android vector drawables are generated from the same masters by
`python3 assets/scripts/build-android-vectors.py` (light and dark; gradients, strokes and
translate/rotate/scale transforms preserved; `--check` fails on any drift, so run it in CI or before
committing). Never edit `streak_frame_*.xml` or `ic_reading_book_*.xml` by hand.

## Reading-volume markers

`illustration/reading-markers/book-{some,few,lots}.svg` and their `-dark.svg` variants are the
vector day markers for the Home reading calendar (64 x 64 canvas, transparent, no bitmaps). Page
thresholds and size live in `design-system/design-tokens.json` under
`components.streakCalendar.readingVolumeMarker`; the artwork carries none. The generator emits the iOS
`book-{some,few,lots}[-dark]` imagesets from them (`swift assets/scripts/build-app-assets.swift`); Android
`ic_reading_book_{some,few,lots}[_dark].xml` come from `python3 assets/scripts/build-android-vectors.py`.
