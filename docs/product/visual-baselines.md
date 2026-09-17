# Visual baselines

Visual parity starts from deterministic iOS renderings, never screenshots of a real account. Visual
values come from the canonical [`design-system/design-tokens.json`](../../design-system/design-tokens.json)
contract; platform themes are runtime mirrors. The approved concept screens remain review evidence;
the reviewed native Reactions references below are screenshot-test goldens. The
goldens render current SwiftUI views with synthetic books, reading records, Clubs, and account data
on a 393×852 canvas at 1× unless a tall or accessibility case is named below. Typography resolves the fixture’s Dynamic Type environment through `UIFontMetrics`. The off-window
renderer captures a stable frame without advancing appearance-driven loops; Reduce Motion outcomes remain covered by state tests because SwiftUI's
system accessibility value is read-only in this renderer.

## Approved backdrop masters

The optional `PageBackdrop` modes use the shared masters in `assets/illustration/`:

| Mode | Light asset / iOS name | Dark asset / iOS name |
| --- | --- | --- |
| `home` | `page-backdrop-home-light.png` / `PageBackdropHomeLight` | `page-backdrop-home-dark.png` / `PageBackdropHomeDark` |
| `clubDetail` | `page-backdrop-club-detail-light.png` / `PageBackdropClubDetailLight` | `page-backdrop-club-detail-dark.png` / `PageBackdropClubDetailDark` |
| `literary` | `page-backdrop-literary-light.png` / `PageBackdropLiteraryLight` | `page-backdrop-literary-dark.png` / `PageBackdropLiteraryDark` |
| `achievements` (Badges) | `page-backdrop-achievements-light.png` / `PageBackdropAchievementsLight` | `page-backdrop-achievements-dark.png` / `PageBackdropAchievementsDark` |
| `reactions` | `page-backdrop-reactions-light.png` / `PageBackdropReactionsLight` | `page-backdrop-reactions-dark.png` / `PageBackdropReactionsDark` |

`assets/scripts/build-app-assets.swift` emits Android `page_backdrop_*` mirrors as well. These
images are decorative and optional: verify top-30%-art, 40%-fade, 8%-perceived-opacity, every light
master’s top-22% title-safe zone,
noninteractive, accessibility-hidden behavior after compositing. The Badges route uses this layer
as an optional static decoration; badge artwork remains in its own byte-identical resource seam.

## Committed iOS set

| File | Coverage |
| --- | --- |
| `auth-landing-en-light.png` | Landing artwork, headline, body, primary/text action hierarchy. |
| `auth-sign-in-pt-dark.png` | Portuguese auth copy, dark surfaces, fields, password control. |
| `library-all-en-light.png` | Filters, view toggle, equal 2:3 cover slots, and the one-line `Clean Code` / wrapped `The Pragmatic Programmer` fixture pair sharing exact author, progress, and card-bottom guides. |
| `library-all-pt-large-text.png` | Portuguese UI at Accessibility 2 Dynamic Type with exact scaled metadata rows and one uniformly scaled status slot. |
| `clubs-populated-en-dark.png` | Club cards and the stacked Enter/Create floating actions in dark mode. |
| `club-book-deck-en-light.png` | Four/five-cover drawer buttons, the four-cover `82° / 86° / 94° / 98°` fan with its equally raised inner pair, even/odd emphasis progression, bottom anchoring, and launch-style lower blend. |
| `club-past-reads-collection-en-light.png` | To read and Read categories in the production Club-books collection, including the all-books drawer's category treatment and mint completion status. |
| `club-past-read-picker-pt-large-text.png` | Portuguese Accessibility 2 full-capacity “Para ler” picker with the dedicated future-books illustration, readable mode controls, the 4-book explanation, search result, and the mode-specific Add to club action. “Lidos” is verified by the picker state logic to omit the capacity explanation. |
| `home-closed-owner-en-light.png` | Closed Home Club state with lock and owner-only reopen action, even when stale reading data exists. |
| `home-open-no-book-en-light.png` | Open Home Club state with the text-only no-book message and no cover placeholder; the reviewed fixture uses a 393×1200 canvas so the wrapped empty state remains visible. |
| `home-long-name-accessibility-en-light.png` | Long reader identity at Accessibility 2, including the required two-by-two metric reflow and untruncated name. |
| `home-multi-card-en-light.png` | Deterministic Home fixture with two current readings and two Clubs, showing the initial complete cards and both section counters. |
| `home-multi-card-pt-large-text-dark.png` | Portuguese/dark Accessibility 2 Home fixture with two current readings and two Clubs, checking counter wrapping, full-card height, and readable section actions. |
| `personal-book-club-tape-en-light.png` | Connected-book tape, cover, progress, rating, notes, and history. |
| `club-vault-reactions-en-light.png` | Tall Club-book view showing the complete Notes/Annotations feed followed by a standard-spaced, titled Reactions section with the navigable artwork card. |
| `reactions-yours-en-light.png` | Typed Yours Reactions destination with the dedicated Reactions backdrop, centered scope tabs, page-zero and sparse collapsed accordion groups, visible privacy filter, and delete action. |
| `reactions-club-en-light.png` | Typed ClubBook Reactions destination with lighter per-member message cards containing identity/actions/content, stable page grouping, report/hide action surfaces, and restriction-safe projection. |
| `reactions-yours-narrow-en-light.png` | Narrow 320pt Yours destination with the privacy row plus stacked Sort/Jump controls, wrapped commentary, and unchanged sparse-group order. |
| `reactions-club-narrow-en-light.png` | Narrow 320pt ClubBook destination with the privacy row plus stacked Sort/Jump controls, collapsed page accordions, and viewer/other-member row alignment. |
| `reactions-yours-accessibility-en-light.png` | Yours destination at Accessibility 2 Dynamic Type with a visible privacy row, stacked Sort/Jump controls, multiline commentary, and intact 48pt actions. |
| `reactions-club-accessibility-en-light.png` | ClubBook destination at Accessibility 2 Dynamic Type with readable identity/commentary wrapping and restriction-safe actions. |
| `reactions-club-typed-en-light.png` | Production ClubBook feed with owned and other-member typed reactions in 12pt/dp lighter per-member message cards, right/left content alignment, and a single page heading without repeated row labels or row borders. |
| `reactions-club-typed-expanded-en-light.png` | Expanded typed ClubBook accordion showing Avery's and Jo Rivera's messages in their lighter stable per-member message cards under one page header with top/bottom separators. |
| `reactions-card-candidate.png` | Approved landscape Reactions artwork card with the left-aligned See all action. |
| `reactions-composer-candidate-audience.png` | Audience-first composer step with Only you, Everyone, and Personalized choices. |
| `reactions-composer-candidate-audience-personalized.png` | Personalized audience step with a concise selected-club summary; the separate picker candidate shows the eligible club list. |
| `reactions-composer-candidate-personalized-picker.png` | Native Personalized picker showing only eligible ClubBooks, temporary selection, and Cancel/Done footer actions. |
| `reactions-composer-candidate-personalized-empty.png` | Successful no-eligible-clubs state with Personalized hidden and a safe Only you selection. |
| `reactions-composer-candidate-pages.png` | Single-page selection with explicit bounds and a warm 96pt Page number card. |
| `reactions-composer-candidate-compose-empty.png` | Blank composer surface with warm image and GIF tool capsules; emoji remains available from the system keyboard. |
| `reactions-composer-candidate-compose-media.png` | Image composer with preview, shared caption, removal control, and required alt-text field. |
| `reactions-composer-candidate-compose-narrow.png` | Narrow 320pt composer with intact toolbar and full-width Continue action. |
| `reactions-composer-candidate-compose-large-text.png` | Accessibility 2 composer with stacked header controls, readable title, and reachable footer action. |
| `reactions-composer-candidate-review.png` | Review step with editable Audience, Page, and Content cards for a single page. |
| `reactions-composer-candidate-review-media.png` | Media review with image preview, caption, and persistent alt-text description. |
| `personal-book-club-tape-pt-large-text.png` | Portuguese connected-book tape at Accessibility 2 on a 393×1200 canvas, including the multiline note and top-aligned dismiss target. |
| `account-pt-dark.png` | Identity and grouped Account settings in Portuguese/dark mode. |
| `account-long-name-accessibility-en-light.png` | Long reader identity and settings values at Accessibility 2, with stacked identity and non-ellipsized rows. |
| `app-icon-picker-en-light.png` | Six Nookling choices in the shared single-choice picker, with Garden selected by tonal mat, checkmark, and selected semantics. |
| `component-contracts-en-light.png` | Shared chip, buttons, notice, cover, dial, ratings, and empty state. |
| `badges-zero-earned-pt-light.png` | Portuguese/light populated badge collection with the authoritative catalogue and no earned badges. |
| `badges-partial-earned-en-dark.png` | English/dark populated badge collection with partial family progress and earned dates. |
| `home-badge-featured-en-light.png` | Home achievement preview featuring the first earned badge in catalogue order. |
| `home-badge-no-earned-pt-light.png` | Portuguese/light Home achievement preview with decorative no-earned artwork and invitation copy. |
| `badges-detail-pt-light.png` | Portuguese/light native badge detail sheet with a duration range criterion and close affordance. |
| `badges-detail-large-text-dark.png` | Dark badge detail sheet at Accessibility 2 Dynamic Type with readable criterion hierarchy and progress. |
| `badges-award-en-light.png` | English/light badge award modal at its settled static end state for deterministic parity rendering. |
| `badges-award-burst-en-light.png` | English/light three-page badge award carousel at its settled static end state for deterministic parity rendering. |
| `badges-award-pt-large-text-dark.png` | Portuguese/dark badge award modal at Accessibility 2 Dynamic Type and its settled static end state for deterministic parity rendering. |
| `club-create-pt-light.png` | Image/name/description plus the always-expanded Club rules group, visible Shared Reading selection, 8pt label gaps, and 24pt form-group rhythm. |
| `club-create-rules-pt-light.png` | Tall production form frame showing the complete default rules state: 30 days, Join current, and past-reading imports allowed. |
| `club-create-rules-pt-large-text-dark.png` | Tall Portuguese/dark Accessibility 2 form frame covering readable wrapping and the import choice at large text. |
| `club-rules-info-pt-light.png` | Tall production rules-help sheet showing the reading mode, duration, late-join, and import explanations with the Close action. |
| `personal-book-finished-pt-light.png` | Direct completion copy and full-width solid/outlined Reread/Undo actions. |
| `reading-feedback-en-light.png` | Four progress milestone colors, the production completion card, and note-deletion result feedback. |
| `reading-feedback-pt-large-text.png` | Portuguese completion and deletion feedback at accessibility text size in dark mode. |
| `club-shared-selected-en-light.png` | Compact selected-book card with prominent 28/34 title, 16pt vertical padding, no redundant active label, neutral text, enlarged unframed artwork with leading/lower fades, and collection footer without a chevron. |
| `club-shared-selected-en-dark.png` | Dark selected-book surface and blend, plus the shared Books, Leaderboard, and Members heading hierarchy. |
| `club-shared-selected-pt-large-text.png` | Portuguese selected-book card at Accessibility 2 Dynamic Type, with full-width text followed by artwork and a reflowing footer. |
| `club-shared-manager-en-light.png` | Shared Books heading without a collection-only ellipsis and the three inset method rows with light glyphs, hints, and arrow wells. |
| `club-shared-poll-en-dark.png` | Open member ballot with selectable options and dark-mode hierarchy. |
| `club-shared-waiting-en-light.png` | Member no-selection state and its stable Reduce Motion outcome. |
| `club-shared-manual-en-light.png` | Single-book cover picker with no randomizer or scheduling controls. |
| `club-shared-duration-en-light.png` | Chosen-book recap, illustrated 14/30/60-day pace cards, and custom duration. |
| `club-shared-duration-pt-large-text.png` | Portuguese pace cards stacked vertically at Accessibility 2 Dynamic Type. |
| `club-shared-draw-en-light.png` | Centered winning cover, quiet neighboring covers, celebratory sparks, Use this book, and secondary Draw again below it. |
| `club-shared-poll-setup-en-light.png` | Read-only ballot preview and a single Open voting action. |
| `home-loading-en-light.png` | Four stat cells, section headings, reading cover/title/progress dial, and Club card. |
| `library-loading-grid-en-light.png` | Filter slots and the same inset 2:3 cover, title/author, and status/footer geometry as loaded cards. |
| `library-loading-list-en-dark.png` | Dark divided-list skeleton with small covers and metadata. |
| `clubs-loading-en-light.png` | Club cards with cover, Club name, member count and current-book line. |
| `club-detail-loading-en-light.png` | Club identity, four stats, Books area, leaderboard and members. |
| `club-shared-loading-en-light.png` | Compact selected-book geometry, blended trailing artwork and collection footer. |
| `search-loading-pt-large-text.png` | Search-result covers, scaled text, detail target and add control. |
| `club-book-picker-loading-en-light.png` | Picker rows with their own title/author and leading add-control geometry. |
| `club-vault-loading-en-light.png` | Book header, verdict, member avatars, reading metadata and notes. |
| `club-vault-pending-en-light.png` | 393×1200 pending Shared Reading frame with primary Start shared reading, secondary Add to library, verdict, and rated/unrated member-state coverage: one five-star row and one visible-note row without a rating. |
| `club-vault-unowned-en-light.png` | Unowned ClubBook with Add to library action, verdict, and member notes. |
| `club-vault-owned-pt-large-text.png` | Portuguese Accessibility 2 owned ClubBook with personal progress, verdict, and member notes. |
| `club-invitations-loading-en-light.png` | One divided list with badge, dates and invitation-action slots. |
| `shared-reading-loading-en-light.png` | Literary top backdrop, route heading, round status, large title, deadline and manager-control slots. |
| `personal-book-loading-en-light.png` | Cover/metadata, progress, rating targets and notes/input skeleton. |
| `club-restricted-en-light.png` | Restricted Club identity fallback, notice, readable content, and preserved stats. |
| `club-restricted-pt-dark.png` | Portuguese restricted Club projection in dark mode. |
| `club-restricted-pt-large-text.png` | Restricted Club fallback and notice at Accessibility 2 Dynamic Type. |
| `safety-report-en-light.png` | Safety-report target context, reason choices, explanation field, and submit/cancel actions. |
| `safety-report-error-en-light.png` | Recoverable report failure with preserved form state and retry action. |
| `safety-report-submitting-pt-dark.png` | Portuguese/dark report submission state with duplicate actions disabled. |
| `safety-report-sent-pt-large-text.png` | Portuguese report receipt, copy-reference, support, and Done actions at Accessibility 2. |

The legal-access set adds `auth-create-legal-pt-light.png` and
`legal-links-pt-large-text.png`, and updates `auth-landing-en-light.png`. These cover
readable policy/terms links and the vertical fallback at Accessibility 2. The same landing,
signup, and Account legal/support actions are implemented in Android. The new safety-report and
restricted-projection references are now recorded for both native clients; the Android references
are listed below.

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

Android preview definitions live under `app-android/app/src/screenshotTest/`; their reviewed
references live under `app-android/app/src/screenshotTestDebug/reference/`. They mirror the full
iOS set above with the same populated synthetic Library, Clubs, connected personal-book, and
Account states, plus the tall Club-book Notes/Club reactions case, two auth states, shared component
contracts, Home multi-card paging, Club creation, reading feedback,
completed personal book, the isolated app-icon picker, all eleven shared-reading book-selection variants, and twelve loading
layouts documented in `loading-states.md`. CI runs
`validateDebugScreenshotTest` and fails on pixel drift. Any intentional native substitution is recorded in
`design-system/platforms/android.md`; an undocumented mismatch is a parity defect.

The Club vault action catalog is defined by `ClubVaultPendingEnglishLightPreview`,
`ClubVaultUnownedEnglishLightPreview`, and `ClubVaultOwnedPortugueseLargeTextPreview` in
`app-android/app/src/screenshotTest/kotlin/com/bookclub/app/ParityScreenshotPreviews.kt`. Their
reviewed references use the generated `ClubVault*Preview_<case>_<hash>_0.png` paths in
`app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/`.

The grouped Reactions catalog is defined by the standard, narrow, and accessibility
`ReactionsYours*Preview` and `ReactionsClub*Preview` cases in the same Android preview file, with
matching eight `reactions-*` iOS cases in `app-ios/BookclubTests/ParityGoldenTests.swift`. Both
fixtures use the same sparse page groups, page-zero/whole-book handling, and viewer/other-member
projection data. Their Android references are generated under
`app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/`.

The Android Reactions references are:

- `ReactionsYoursEnglishLightPreview_reactions-yours-en-light_7c6115b4_0.png`
- `ReactionsClubEnglishLightPreview_reactions-club-en-light_3ef5de55_0.png`
- `ReactionsClubTypedExpandedEnglishLightPreview_reactions-club-typed-expanded-en-light_7145f2a3_0.png`
- `ReactionsYoursNarrowEnglishLightPreview_reactions-yours-narrow-en-light_1c59342f_0.png`
- `ReactionsClubNarrowEnglishLightPreview_reactions-club-narrow-en-light_4f877a7a_0.png`
- `ReactionsYoursAccessibilityEnglishLightPreview_reactions-yours-accessibility-en-light_5430173c_0.png`
- `ReactionsClubAccessibilityEnglishLightPreview_reactions-club-accessibility-en-light_adfe5af8_0.png`

The expanded typed reference is defined by `ReactionsClubTypedExpandedEnglishLightPreview` and
is retained after visual review alongside the collapsed feed references.

The Android Reactions dark, composer, and focused composer-stage references are:

- `ReactionsYoursEnglishDarkPreview_reactions-yours-dark_3332bc75_0.png`
- `ReactionsComposerEnglishLightPreview_reactions-composer-en-light_e2358ba1_0.png`
- `ReactionsComposerAudienceEnglishLightPreview_reactions-composer-audience-en-light_a6365c33_0.png`
- `ReactionsComposerEnglishLightPreview_reactions-composer-narrow-en-light_87d1ea09_0.png`
- `ReactionsComposerEnglishLightPreview_reactions-composer-large-text-en-light_0cbb4514_0.png`
- `ReactionsComposerPagesEnglishLightPreview_reactions-composer-pages-en-light_17e46b4e_0.png`
- `ReactionsComposerMediaReviewEnglishLightPreview_reactions-composer-media-review-en-light_bf7cf420_0.png`

The Android references currently present for the new safety and restriction states are:

- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/SafetyReportPreview_safety-report-en-light_c013e903_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/SafetyReportPreview_safety-report-pt-dark_830d3c97_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/SafetyReportPreview_safety-report-pt-large-text_e6e4d1a9_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/SafetyReportErrorPreview_safety-report-error-en-light_06c89bf6_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/SafetyReportSubmittingPreview_safety-report-submitting-pt-dark_b0c9196e_0.png`

The focused Club-creation references are:

- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/ClubCreateRulesPortugueseLightPreview_club-create-rules-pt-light_1f3eb700_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/ClubCreateRulesPortugueseLargeTextDarkPreview_club-create-rules-pt-large-text-dark_1ca0fdb4_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/ClubRulesInfoPortugueseLightPreview_club-rules-info-pt-light_c974e8e2_0.png`

The badge parity references are:

- iOS `docs/product/visual-baselines/ios/badges-zero-earned-pt-light.png`
- iOS `docs/product/visual-baselines/ios/badges-partial-earned-en-dark.png`
- iOS `docs/product/visual-baselines/ios/home-badge-featured-en-light.png`
- iOS `docs/product/visual-baselines/ios/home-badge-no-earned-pt-light.png`
- iOS `docs/product/visual-baselines/ios/badges-detail-pt-light.png`
- iOS `docs/product/visual-baselines/ios/badges-detail-large-text-dark.png`
- iOS `docs/product/visual-baselines/ios/badges-award-en-light.png`
- iOS `docs/product/visual-baselines/ios/badges-award-burst-en-light.png`
- iOS `docs/product/visual-baselines/ios/badges-award-pt-large-text-dark.png`
- Android `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesZeroEarnedPortugueseLightPreview_badges-zero-earned-pt-light_9d6b2f99_0.png`
- Android `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesPartialEarnedEnglishDarkPreview_badges-partial-earned-en-dark_2cdc9504_0.png`
- Android `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/HomeBadgeFeaturedEnglishLightPreview_home-badge-featured-en-light_48f6f698_0.png`
- Android `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/HomeBadgeNoEarnedPortugueseLightPreview_home-badge-no-earned-pt-light_71b24ee6_0.png`
- Android `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesDetailPortugueseLightPreview_badges-detail-pt-light_fd734e52_0.png`
- Android `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesDetailPortugueseLargeTextDarkPreview_badges-detail-large-text-dark_54c596d1_0.png`
- Android `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesAwardEnglishLightPreview_badges-award-en-light_2239cba6_0.png`
- Android `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesAwardPortugueseLargeTextDarkPreview_badges-award-pt-large-text-dark_6006296a_0.png`
- Android `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesAwardCarouselPortugueseLargeTextDarkPreview_badges-award-carousel-pt-large-text-dark_0482a372_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/SafetyReportSentPreview_safety-report-sent-pt-large-text_94787da1_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/RestrictedClubDetailPreview_club-restricted-en-light_7465c5be_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/RestrictedClubDetailPreview_club-restricted-pt-dark_4fac3ebe_0.png`
- `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/RestrictedClubDetailPreview_club-restricted-pt-large-text_05496063_0.png`

The Android-only `club-detail-spacing-en-light` and `club-detail-spacing-pt-large` fixtures render
the complete populated Club route through the signed-in shell. They cover back/overflow clearance
and equal-width centered metric values and labels, including Portuguese at 1.5× text size. The
synthetic Club omits its creation date so the day-count fallback is stable across recording dates.

The Android poll-setup golden renders the production sheet content and footer in the fixture page;
reading-feedback fixtures likewise render the production completion card outside its modal window.
The Compose preview renderer does not capture the native modal window. Modal presentation and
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
