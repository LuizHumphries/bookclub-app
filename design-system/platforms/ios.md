# iOS

SwiftUI. `app-ios/`. The only shipping platform today.

## The mirror

`app-ios/Bookclub/BookclubTheme.swift` is the **single** file allowed to hold a value from
`foundations.md`. Nothing else in the app hardcodes a colour, radius, spacing, shadow, duration or
type size.

| Foundation | Swift |
| --- | --- |
| Colour roles | `BookclubColor` — every role is `bookclub(light:dark:)`, a `UIColor` trait closure |
| `gradient-hype` | `LinearGradient.bookclubHype`, `.bottomLeading → .topTrailing` |
| Type | `BookclubTextStyle` — one `font` property is the swap point for the real families |
| Space | `BookclubSpace` — `s1…s6`, `containerMargin`, `stackSm/Md/Lg`, `tapTarget` |
| Shape | `BookclubRadius` — always `RoundedRectangle(cornerRadius:style: .continuous)` |
| Elevation | `BookclubShadow` + `.bookclubShadow(_:)` |
| Motion | `BookclubMotion` — durations, curves, `pressScale` |

Components: `BookclubButtonStyle`, `BookclubCard`, `BookclubField`, `BookclubChip`,
`BookclubAvatar`, `BookclubNotice`, `BookclubTabBar`, `BookclubAuthHeader`,
`BookclubHeroArtwork`, `BookclubPatternBackground`, `BookclubAuthScrollView`.

Copy lives in `BookclubCopy` in `AppSettings.swift` — Portuguese and English side by side, no
literal strings in a screen.

## Deviations from the contract

Product decisions that outrank `foundations.md` / `components.md`. Anything not listed here is a
bug, not a choice.

| Deviation | Where | Why |
| --- | --- | --- |
| **Dark theme.** Every colour role carries a light and a dark value. | `BookclubColor.bookclub(light:dark:)`, `.preferredColorScheme` in `ContentView.swift` | The source brief defined no dark theme. The product owner asked for one in Account. The ramp is **derived, not authored** — `primary` lifts to `#b3c5ff`, `surface` drops to `#121416`, `surfaceContainerLowest` **rises** to `#1c1f21` so "lowest" keeps meaning "the card". Nothing outside the theme file branches on the scheme. Still needs the design owner to author the real ramp. |
| The Hype gradient and `onGradient` keep **fixed hues** in both schemes. | `BookclubTheme.swift` | Brand identity, not a surface role. This is why the button style separates `.hype` (on the gradient) from `.solid` (on `primary`), whose foregrounds diverge in dark. |
| `BookclubButtonStyle` takes `fullWidth` (default `true`). | `BookclubTheme.swift` | Inline buttons pad 28/24/18 by size instead of stretching. |
| `danger` button variant. | `BookclubTheme.swift`, Account | `components.md` has it; recorded here because it is tonal geometry with error roles, used only for sign-out and account deletion. |
| `BookclubTabBar`. | `BookclubTheme.swift`, `AppShellView.swift` | Two destinations — Home and Account. Equal-width items, 44 minimum height, glass over a hairline. |
| `BookclubAvatar` falls back to initials on `primary-fixed`. | `BookclubTheme.swift` | The API returns no avatar, so most readers have none. |
| `BookclubChip` used as a **single-choice control** (language, theme, icon). | Account | 36pt pill inside a 44pt hit area, one font weight in both states so selecting never shifts the row. Preferred over `Picker` to keep the settings surface in system geometry. |
| `BookclubPatternBackground` — the reading-room artwork drifting behind the auth **forms**. | `ReadingRoom.imageset` | The system ships no photography. Tiles vertically at **6% opacity** with faded tile edges, one 48s linear loop, `transform`-only, disabled under Reduce Motion. Deliberately below the ambient-shadow threshold: texture, not illustration. Product screens pass `showsPattern: false` — nothing loops outside auth. |
| `BookclubHeroArtwork` — the same artwork at full strength on the landing. | `AccountLandingView` | The one place the illustration is an image rather than a texture. It bleeds horizontally only (running it under the status bar makes the clock unreadable), crops 16% off the top (the illustration sits on a black ground, and a black edge fading into a paper page reads as a bug), and dissolves into `surface` before its own bottom edge so no seam shows. Not combined with the pattern: the artwork appears once per screen. |
| `AppIconRoom` alternate app icon + its `RoomMark` preview. | `Assets.xcassets`, `AppSettings.swift` | An iOS-only affordance, not a design-system concern. Wired via `ASSETCATALOG_COMPILER_ALTERNATE_APPICON_NAMES` + `INCLUDE_ALL_APPICON_ASSETS` in all three configs. |
| The profile photo is **device-local**. | `ProfileImageStore` in `AppSettings.swift` | **API gap, not a design decision.** No profile endpoint exists, so the photo cannot follow the reader. Stored as a 512pt square JPEG in Application Support with `.completeFileProtection`, never in preferences, and the UI says so (`photoLocalNote`). Replace the moment the API grows an upload. |

## Substitutions

- **SF Symbols instead of a real icon set** — `book.closed`, `envelope`, `lock`, `eye`,
  `arrow.left`, `exclamationmark.circle`, `checkmark.circle`, `photo`.
- **System font instead of Montserrat / Be Vietnam Pro** — sizes, weights, tracking and line
  heights are already correct, so bundling the files changes letterforms only. The target has no
  `PBXFileSystemSynchronizedRootGroup`, so it needs manual `pbxproj` + `UIAppFonts` edits.

Both are gaps, not decisions — see `PROVENANCE.md`.

## Assets

`Resources/Assets.xcassets` is a **folder reference**: new imagesets and appiconsets need no
`pbxproj` edit. Never edit an asset in the catalog by hand — change the master in `/assets` and
run `swift assets/scripts/build-app-assets.swift`.

Every new `.swift` file **does** need four manual lines in the hand-authored `project.pbxproj`.

## Built so far

Landing, sign in, create account, password reset, email verification, home, account. The library,
clubs, reading progress and notes are unbuilt; `HomeView`'s actions hang off a no-op `onNavigate`
closure that is the seam they attach to.

Signed-in screens cannot be reached by driving the simulator — authenticating means typing a
password, which the agent will not do. Verify them with a snapshot test instead.
