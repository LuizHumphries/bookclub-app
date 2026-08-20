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
`app-android/app/src/main/res/drawable-*`. Generated files are committed
so a clean checkout builds without running anything — but they are **outputs**. Change a master,
re-run, commit the result. If a platform asset and a master disagree, the master is right.

## Masters

| File | Size | What it is |
| --- | --- | --- |
| `brand/app-icon-reader.png` | 1024² | Default app icon and the `BrandMark` source. A reader on a beanbag. |
| `brand/app-icon-room.png` | 1024² | Alternate app icon and the `RoomMark` source. The reading room, close-cropped. |
| `illustration/reading-room.png` | 1320 × 1056 | The isometric reading room. The auth artwork. |
| `illustration/club-reading-book.png` | 1698 × 926 | A text-free cosmic open book used as a quiet Club book-card treatment. |
| `fonts/Fraunces-Variable.ttf` | — | Display and headlines. Variable: `wght` 100–900, `opsz` 9–144, `SOFT` 0–100, `WONK` 0–1. OFL, licence beside it. |
| `fonts/PlusJakartaSans-Variable.ttf` | — | Body, labels and controls. Variable: `wght` 200–800. OFL, licence beside it. |

Rules for a master: **square for icons**, no alpha (the App Store rejects transparent icons),
no baked-in text — copy is localized and cannot live inside a picture — and no platform
chrome such as pre-rounded corners or drop shadows.

## Known gaps

- `illustration/reading-room.png` is a **1320px re-export, not the original.** It was recovered
  from the iOS `@3x` slice. Replace it with the original at 2048px or wider and re-run the
  generator — the auth screen shows this artwork nearly full-bleed, where the softness shows.
- There is **no icon set.** The design system specifies Lucide, nothing was supplied, and iOS
  currently substitutes SF Symbols. A real set belongs in `assets/icons/` as SVG, with the
  generator producing platform families from it.
- There is **no cover art and no photography.** Book covers render as typeset placeholders.
