# Visual baselines

Visual parity starts from deterministic iOS renderings, never screenshots of a real account. The
goldens render current SwiftUI views with synthetic books, reading records, Clubs, and account data
on a 393×852 canvas at 1×. The off-window renderer captures a stable frame without advancing
appearance-driven loops; Reduce Motion outcomes remain covered by state tests because SwiftUI's
system accessibility value is read-only in this renderer.

## Committed iOS set

| File | Coverage |
| --- | --- |
| `auth-landing-en-light.png` | Landing artwork, headline, body, primary/text action hierarchy. |
| `auth-sign-in-pt-dark.png` | Portuguese auth copy, dark surfaces, fields, password control. |
| `library-all-en-light.png` | Filters, view toggle, typeset covers, book state metadata. |
| `library-all-pt-large-text.png` | Portuguese wrapping at Accessibility 2 Dynamic Type. |
| `clubs-populated-en-dark.png` | Club cards and the stacked Enter/Create floating actions in dark mode. |
| `club-book-deck-en-light.png` | Four/five-cover drawer buttons, the four-cover `82° / 86° / 94° / 98°` fan with its equally raised inner pair, even/odd emphasis progression, bottom anchoring, and launch-style lower blend. |
| `home-closed-owner-en-light.png` | Closed Home Club state with lock and owner-only reopen action, even when stale reading data exists. |
| `home-open-no-book-en-light.png` | Open Home Club state with the text-only no-book message and no cover placeholder. |
| `personal-book-club-tape-en-light.png` | Connected-book tape, cover, progress, rating, notes, and history. |
| `account-pt-dark.png` | Identity and grouped Account settings in Portuguese/dark mode. |
| `component-contracts-en-light.png` | Shared chip, buttons, notice, cover, dial, ratings, and empty state. |
| `club-shared-selected-en-light.png` | Shared-reading selected-book editorial card, quick facts, blended cover, and all-books drawer action. |
| `club-shared-selected-pt-large-text.png` | Portuguese selected-book card at Accessibility 2 Dynamic Type, including the reflowed footer. |
| `club-shared-manager-en-light.png` | Larger Books header with collection menu and the three inset method rows with light glyphs, hints, and arrow wells. |
| `club-shared-poll-en-dark.png` | Open member ballot with selectable options and dark-mode hierarchy. |
| `club-shared-waiting-en-light.png` | Member no-selection state and its stable Reduce Motion outcome. |
| `club-shared-manual-en-light.png` | Single-book cover picker with no randomizer or scheduling controls. |
| `club-shared-duration-en-light.png` | Chosen-book recap, illustrated 14/30/60-day pace cards, and custom duration. |
| `club-shared-duration-pt-large-text.png` | Portuguese pace cards stacked vertically at Accessibility 2 Dynamic Type. |
| `club-shared-draw-en-light.png` | Centered winning cover, quiet neighboring covers, celebratory sparks, and explicit continuation. |
| `club-shared-poll-setup-en-light.png` | Read-only ballot preview and a single Open voting action. |

The files live in `docs/product/visual-baselines/ios/`. `ParityGoldenTests` compares decoded RGBA
pixels, allowing only a small antialiasing tolerance. A failure attaches expected and actual images
to the XCTest result.

## Record iOS

Use one pinned simulator/runtime (currently iPhone 17 Pro on the installed iOS runtime) and run from
`app-ios/`:

```sh
TEST_RUNNER_RECORD_PARITY_GOLDENS=1 xcodebuild \
  -project Bookclub.xcodeproj \
  -scheme Bookclub \
  -configuration Staging \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' \
  -only-testing:BookclubTests/ParityGoldenTests \
  test
```

Then run the same command without `RECORD_PARITY_GOLDENS=1` to prove the committed files compare.
Review every image before committing it. Recording is an explicit product-baseline update, not a
way to make a failing test green.

## Android comparison

Android Compose screenshot fixtures use the same synthetic content, language/theme matrix, canvas
class, and stable end states. Material-native top bars, sheets, back affordances, typography
rendering, and icons may differ. Compare these invariant layers:

1. Information and section order.
2. Which controls/actions are present in each state.
3. Semantic color roles and relative geometry.
4. Exact English/Portuguese product meaning and wrapping behavior.
5. Empty/loading/error placement.
6. Accessibility labels, values, target sizes, and Reduce Motion outcome.

Android preview definitions live under `app-android/app/src/screenshotTest/`; their twenty-one reviewed
references live under `app-android/app/src/screenshotTestDebug/reference/`. They mirror the full
iOS set above with the same populated synthetic Library, Clubs, connected personal-book, and
Account states, plus the two auth states, shared component contracts, and all ten shared-reading
book-selection states. CI runs
`validateDebugScreenshotTest` and fails on pixel drift. Any intentional native substitution is recorded in
`design-system/platforms/android.md`; an undocumented mismatch is a parity defect.

The Android poll-setup golden renders the production sheet content and footer in the fixture page;
the Compose preview renderer does not capture the native modal window. Modal presentation and
carousel timing are checked in the iOS simulator with synthetic content, outside the static baselines.

## Record Android

From `app-android/`, render candidates explicitly:

```sh
./gradlew updateDebugScreenshotTest
./gradlew validateDebugScreenshotTest
```

Review every image in `app/src/screenshotTestDebug/reference/` against the corresponding iOS
product invariant before accepting the update. Recording is never part of CI and must not be used
to conceal a regression.

## Baseline safety

- Fixture UUIDs, names, emails, notes, and dates are synthetic.
- No network service is injected into the rendered stores.
- Never record from an already-authenticated simulator or copy a manual screenshot containing a
  real profile, Club, book note, invitation, or token into this directory.
- Baselines contain no app-link/invitation/auth/FCM tokens.
