# Android product mirror

Android is a native Kotlin/Jetpack Compose port of the current SwiftUI product. The iOS views,
models, services, and tests under `app-ios/` are authoritative for observable product behavior.
OpenAPI is authoritative only for transport. This file records Android-native substitutions and
the implementation status; it cannot redefine an iOS decision.

## Source map

| Concern | Android implementation |
| --- | --- |
| Application dependencies | `app-android/app/src/main/java/com/bookclub/app/BookclubApplication.kt` |
| Activity and intent delivery | `app-android/app/src/main/java/com/bookclub/app/MainActivity.kt` |
| Session/auth/link state | `app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt` |
| Route inventory and app-link parser | `app-android/app/src/main/java/com/bookclub/app/app/` |
| Product copy | generated `fixtures/product/copy-catalog.json`, loaded by `ProductCopy.kt` |
| Theme values | `app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt` |
| Shared Compose primitives | `app-android/app/src/main/java/com/bookclub/app/ui/components/` |
| Current app surfaces | `app-android/app/src/main/java/com/bookclub/app/app/BookclubApp.kt`, `feature/sharedreading/SharedReadingScreen.kt`, `feature/sharedreading/components/SharedReadingSelectionSheet.kt`, `feature/reactions/ReactionsScreen.kt` |
| Safety reports and restricted projections | `app-android/app/src/main/java/com/bookclub/app/feature/clubs/` (sheets, models), `core/product/safety/`, `core/product/clubs/` |
| HTTP registry/client | `app-android/app/src/main/java/com/bookclub/app/core/network/` |
| Protected credentials | `app-android/app/src/main/java/com/bookclub/app/core/security/` |
| Firebase receive/token boundary | `app-android/app/src/main/java/com/bookclub/app/core/push/` |
| Screenshot previews | `app-android/app/src/screenshotTest/` |

## Current parity status

The executable app covers launch/session restoration, every signed-out and auth-link route, the
five-tab shell, Home data/stats, Library filters/layouts, Search/result detail, the complete Account
groups, personal-book state/history, and Club creation/detail/vault/member/invitation/lifecycle/
withdrawal/transfer flows. It also covers the shared, read-only Badges destination from Home and
Account, including server-authoritative ordering, localized stable IDs, adaptive compact grid,
selection detail, session-owned loading/refresh/error states, and TalkBack semantics. It also
covers restricted Club/member projections, masked Club settings, and the typed safety-report sheet
from Club, member, and visible shared-note entry points. The
Compose screens use the iOS projections, server capability gates, copy catalog, retry ownership,
accepted-mutation overlays, and deep-link replacement fences named in
`docs/product/screen-matrix.md` and `fixtures/product/behavior-scenarios.json`.

Stat cards are one shared `BookclubStatTile` / `BookclubStatStrip` (`BookclubStatCardMetric`, 48dp
minimum target, reflowing to two columns at large font scale). A tappable tile is one TalkBack
element reading "label, value" with a destination click label; Pages and Days stay inert. Home tiles
open the Library on a matching filter (On the go is Reading plus Paused, including unknown status),
Club Books opens the books sheet, and Club Members pushes `AppRoute.ClubMembers`.

Home uses `HorizontalPager` for multi-item Reading now and Club sections. Each page owns the full
card and its action strip, and the heading shows a right-aligned 6dp page-dot indicator with 4dp
gaps only when there are at least two items; the selected dot uses ink and the others use the muted
label color at 0.90 opacity. Pager keys are stable book/Club IDs, so refreshes and reorders keep the selected item
and removals fall back to the first valid page. Foundation pager semantics provide the native
swipe/page alternative while composing only the visible page's card
actions; single cards retain their ordinary intrinsic layout.

## Theme mirror

`Theme.kt` is Android's only literal source for visible token values. Its light/dark semantic
palette, stable content accents, rating ramp, type sizes, spacing, radii, icon sizes, motion, and
shadows mirror `BookclubTheme.swift`. All feature Composables resolve values through that file.

The canonical visual values and component aliases are in
[`../design-tokens.json`](../design-tokens.json). `Theme.kt` is its runtime mirror, while iOS
remains the product-behavior authority. The eight optional `PageBackdrop` masters emit as named
`page_backdrop_home_*`, `page_backdrop_club_detail_*`, `page_backdrop_literary_*`, and
`page_backdrop_achievements_*` resources through the shared asset generator. Compose uses them as a
normal clipped image layer (never emulated iOS glass), with the same 30% extent, 40% fade, 8%
perceived-opacity cap, and TalkBack-hidden semantics. Home uses `Home`, Club detail uses
`ClubDetail`, and Account plus the pushed Shared Reading detail use `Literary`, inherited from iOS.
Badges uses the `Achievements` backdrop and maps its 72dp collection coin, 96dp Home feature coin,
200dp detail coin, four/three/three column rule, and the `360 - 2 × 20`dp content-width breakpoint
through `BookclubBadgeMetric`. Every Home, Account, and View-all entry opens the unselected
collection; the reader selects a tile before the detail sheet appears. Its
`drawable-nodpi` resources are byte-identical copies of the 36 supplied catalogue masters plus the
client-ready `alpha_tester` special master; unknown IDs use a
native placeholder. Every authenticated `GET /v1/badges` queues each item with `earnedAt` set and
`seenAt` null once, including awards earned before the current launch; a visible page POSTs its
`/seen` acknowledgement and the server's durable `seenAt` suppresses later launches. The modal is
bounded to 420dp, uses the 200dp interactive coin, and mirrors the shared rise, scale, overshoot,
perspective, sparkle-delay, queue, dismissal, and reduced-motion behavior. Multiple pending awards
share one carousel with horizontal swipe, 48dp previous/next controls, and a localized page count.
Done and View all acknowledge the visible batch; View all navigates to the collection after
dismissal.
The award scrim fades independently while the card exits, and badge detail uses a content-height
native sheet rather than forcing the large detent.

Single-choice chips and selected mats use the shared `primary-fixed` /
`on-primary-fixed-variant` pair. In dark appearance the selected fill resolves to cobalt
`#0d3392`; the light `#dde1ff` value remains unchanged.

The Clubs-tab Free-tier limit uses the same native Material modal bottom sheet as the other Club
surfaces. Its generated `club_limit_coming_soon` drawable is decorative and TalkBack-hidden; the
separate `club_book_limit_coming_soon` drawable is used only for the full future-book picker.
The localized Coming soon tag keeps the iOS `sparkles` meaning with Material `AutoAwesome`, while
the limit/timing copy and solid cobalt Got it action remain native Compose content. The picker
starts in “To read”; “Lidos” never renders the future-book capacity explanation.

Reactions uses a native Compose page with the shared `PageBackdrop.Literary` layer and the typed
`ReactionsRoute`. `ReactionsModels.kt` is the pure projection/grouping boundary: it consumes every
paginated annotation already loaded by `ProductRepository`, suppresses restricted content before
grouping, joins viewer rows only by annotation ID, and fences viewer actions with the current Club
snapshot's `viewerMembership.id`. Compose keeps the exact sparse page groups, page-zero jump,
preview/expand controls, Yours privacy filter, ClubBook picker, and existing safety-report sheet.
The artwork card in a Club vault is therefore a native navigation target; it never makes an
undocumented transport request. `AnnotationPatch` keeps PATCH omission separate from explicit null
for reaction deletion and text-preserving audience edits. Android's native 48dp action minimum is
used around the 44dp painted control in the cross-platform token contract.

The Reactions glyph map is stable and native rather than text-character based: excited uses
`Icons.Outlined.AutoAwesome`, moved `VolunteerActivism`, surprised `PriorityHigh`, confused
`QuestionMark`, sad `Cloud`, and unknown values `ChatBubbleOutline`. Group expansion uses
`KeyboardArrowDown`/`KeyboardArrowUp`; owner options use `Delete`, Club hide uses
`VisibilityOff`, and shared-note reporting uses `Flag`. Decorative reaction marks clear their
content description while merged row semantics announce the localized meaning. Reactions sections
are collapsed by default and merge exact-page legacy/PageReaction rows behind one tappable header;
scope tabs are centered. Each reaction is one 12dp continuous member message card containing the
avatar, name, report action, glyph, and text/media. Its lighter message fill and ink use the same stable
`BookclubThemeValues.accents.forKey(name)` mapping as shared-vault member annotations, including
the viewer. Page-group headers carry both separators and individual reaction rows have no borders.

Badge detail maps its title to `headlineSmall` in `onSurface`, state to `labelBold`, and
description/criterion to `bodyMedium`. In-progress state text uses `onSurfaceVariant`, while earned
state retains its earned semantic color. The `bodyMediumStrong` mirror preserves same-size bold
inline topic labels in annotated body text. The award modal maps its earned heading to `labelBold`,
badge title to `headlineSmall`, and supporting copy to `bodyMedium`, preserving the existing
Material typography roles and font scaling. Its page dots are one cleared semantics node carrying
the page-count content description, a horizontal scroll range, and a `scrollBy` page action; the
`HorizontalPager` passes `overscrollEffect = null` so the first and last awards stop flush.
In-progress medallions use `0.30` saturation and `0.80` opacity without the earned highlight sheen;
earned medallions retain the shared highlight and locked medallions remain grayscale at reduced opacity.

- Fraunces Variable maps to iOS Fraunces display/headline roles.
- Plus Jakarta Sans Variable maps to every body/label/input role.
- Android uses a 48dp interactive minimum, which is the native-accessibility increase over iOS's
  44pt minimum; visual chip geometry remains 36dp inside that target.
- Material star vectors have tighter visible bounds than SF Symbols. The interactive rating uses a
  40dp vector box (raised from 36dp after side-by-side review showed Android stars still smaller)
  to match the rendered proportion of iOS's 30pt stars; the larger box is optical compensation,
  not a larger product token. `BookclubRatingMark` likewise draws its glyph at 1.2x its layout
  size, `BookclubChevron` at 2x, and the tab icon box is 26dp, all for the same reason.
- The hype gradient retains bottom-leading to top-trailing direction and its fixed cobalt/sunset
  colors in both appearances.
- Repeating and bounded Compose animations honor the system animator-duration scale. Club tape
  motion stops under Remove Animations and inactive eligible states render at `0.45` saturation.
- Reading rings and bars mirror the four iOS milestone colors while their mint surfaces remain.
  `BookclubLibraryCardMetric` mirrors the two-column/12dp rhythm, fixed 2:3 cover slot, exact
  line-height-based two-line title and one-line author rows, shared 18dp base footer, and 8dp
  progress track. `LibraryMetadataSlot` owns those row heights instead of `Text.minLines`. Remote art,
  fallback art, and loading placeholders share the slot; intrinsic bitmap dimensions never affect
  measurement. Library list progress is capped at the compact 56dp metric independently from the
  status label, allowing localized Finished/Concluído text to use the available row width at large
  font scales. Genre/date query-empty states offer Clear filters while preserving status and sort.
  Club list cards omit the trailing chevron. An empty collection uses the localized plan-next-read
  prompt; a nonempty collection with no viewer reading uses a localized prompt that invites the
  viewer to open the Club collection.
  Initial Library resolution follows Reading, Want to read, Paused, Finished, then All; an empty
  library resolves to All. The Compose page sheet keeps “I finished it” opposite the page counter
  and presents a weighted, non-scrolling -10, -5, -1, +1, +5, +10 jump row with a 7dp gap and
  48dp targets. Negative controls use semantic error red and positive controls use semantic
  tertiary mint; values remain clamped to the page snapshot and disabled while saving.
  Compose cards composite translucent fills over the page surface before applying their shadow, so shadows
  cannot show through their interiors.
- Form labels use `labelBold`, 8dp to their control, and 24dp between groups. Empty validation rows
  occupy no space; single-line fields may grow with font scaling. Club create/settings share the
  same image, description, rules, policy, and duration label hierarchy. The rules block is not
  carded on either screen: its `headline-sm` title sits in the page stack beside its info action,
  the same as its uncarded image, field, and submit siblings. Rule choices stack one full-width
  row per option inside a `selectableGroup`, label leading and the mark trailing on the row's
  centre line: the Surface's `heightIn(min = controlHeight)` propagates its minimum through
  `propagateMinConstraints`, so `Alignment.CenterVertically` centres the mark without a measured
  equal-height Row. The selected state is cobalt — `primary-fixed` behind
  `on-primary-fixed-variant` with a `primary` 2dp border and a filled `CheckCircle` — and Shared
  Reading fields animate only when the system animator scale allows it. There is no accessibility
  column reflow left to do, because the group is already one column.
- The two ways into a club sit on one baseline in the bottom-end corner: a medium tonal
  `clubEnterAction` pill carrying the level-1 resting elevation, then the prominent create
  squircle. `BookclubButton(isElevated = …)` is the override that gives a non-solid variant that
  resting shadow. Accessibility font scales stack the pair above the squircle.
- Library query controls mirror iOS's two-control utility row: Sort and Filter share equal width at
  normal font scale, use an 8dp gap, 48dp minimum target, small radius, outline, contextual leading
  icon, label-bold title, and trailing down affordance. At the accessibility stack threshold they
  become full-width controls in a vertical pair. Filter opens a Compose-native drill-in menu whose
  first level shows Genre and Date with their current values, then exposes the corresponding short
  option list; its first level also carries Clear filters while either content filter is set, and
  reset closes the complete menu. The custom date range remains the Material DatePickerDialog.
- The custom date range uses the Material `DatePickerDialog` with a `DateRangePicker` under a
  forced reader locale, not iOS's measured bottom sheet of two compact date fields. It is already
  an opaque, content-sized modal; the sheet is the iOS route to the same thing.
- Library **list** rows carry the two word statuses as `BookclubStatusBadge` — Finished on the
  Progress tone with its check, want-to-read on Neutral — while a reading book keeps the mint
  progress track, because a fraction is a value a badge cannot hold. Tile footers keep the inline
  icon-and-label mark so a grid of covers stays aligned on one fixed line.
- Google Books returns English BISAC subject paths and no request parameter localizes them, so
  `ProductCopy.libraryCategoryLabel` localizes one path segment at a time, deriving each catalog
  key from the raw API term (`libraryCategory` + Pascal case, punctuation dropped) and passing an
  unmapped term through verbatim. `LibraryCategoryOption.key` stays the normalized English
  subject, because that is what a saved filter and a book's own categories match on; only the
  label is localized, and the genre list sorts by that label.
- Personal-book rating/note saves preserve the progress card’s opacity, colors, and shadow.
  Its existing click modifier becomes disabled without swapping the card’s rendering path.
- Personal-book completion uses a centered Compose `Dialog`, the same result card, and a 1.2s
  capsule burst that arcs down and fades away. Remove Animations skips the burst. Reread book and
  Undo completion are full-width medium solid/outlined buttons. When available, the card also
  shows centered pages-read and elapsed-days stat cells, plus a day-streak cell only when that
  personal value exists; it reuses the Home stat component and keeps `space.s3` (24dp) above the
  row. Private-note deletion uses one
  Material alert dialog and the shared snackbar for success/failure; a failed save retains the note.
- Personal notes use repeated `NoteSurface` rows filled with the audience accent, with no elevation,
  a quiet text audience chip, and bold accent-ink text. Community notes show 3 plus a "See more
  notes" row opening a `ModalBottomSheet`; page history is a closed quiet row opening one. The header
  `DropdownMenu` offers All clubs, Everything private, and Per club; selecting Per club changes
  only the section policy and does not open the Club editor. In Per club mode, saved rows expose
  one privacy action (plus delete) that opens a switch-only Material dialog for eligible ClubBooks;
  no global modes are offered there and zero selections cannot be applied. Saved rows map
  all-club/private/club to moss/cobalt/amber fill and ink, keep actions at the 48dp target, and
  expose the localized audience through TalkBack. New notes use private as the safe default under
  Per club until explicit targets exist. Audience edits use the shared snackbar for success and
  failure, matching iOS's toast center.
- `ClubVaultScreen` places the `ClubReactionsCard` artwork once in its own localized `Reactions`
  section after the complete Club-book Notes/Annotations feed. It uses the shared page-section
  spacing, section heading, and heading-to-content gap. The localized capsule is static text inside
  one accessible clickable surface; the containing vault resolves the typed route and the card adds
  no card-specific request. Compose uses the same 30% crop with its focal point at 0.30, decorative image semantics, and neutral
  overlays. High-contrast text on Android 16+ makes the capsule opaque, and the label grows rather
  than clipping at larger text sizes. Explicit shape shadows use the same color, radius and vertical offset as iOS; native
  elevation is not used as a blur/offset approximation. The personal-book Reactions section uses this exact card with the
  localized `reactionsSeeAll` label and a separate `reactionsAdd` action that opens the shared composer.
  The Reactions destination uses `PageBackdrop.Reactions`, a compact content-driven header, stable
  scope/utility controls, and a read-only `Shared` privacy row while browsing Club reactions.
- `ClubVaultScreen` mirrors the iOS personal controls in place: a compact `Your rating` section
  sits below progress and before the collective verdict, using `BookclubRating`'s half-star,
  zero, removal, 48dp, and TalkBack contract. When a matching `LibraryEntry` exists, the Notes
  header says `Add note` and opens the native `NoteEditor` sheet over the vault rather than
  navigating to `PersonalBookScreen`. The sheet shows compact book context, a multiline
  `BookclubField`, explicit All clubs/Everything private/Per club audience chips, eligible
  ClubBook selection, and Cancel/Save actions. It hydrates `listUserBookAnnotations` before
  presenting the editor, calls the existing UserBook annotation operation without a page, keeps
  the draft and audience through failure, and uses the same stable mutation and shared-library
  projection path as personal notes. A dirty draft blocks platform sheet dismissal until the
  user explicitly confirms discard; an absent library row retains the existing in-place Add to
  library path and never creates reading participation implicitly.
- The shared reaction composer is a native four-step surface (Audience, single Page, Compose,
  Review/publish) with a large-first presentation. It starts with a private audience and no preset
  reaction. Personalized opens a separate picker that lists only eligible ClubBooks; temporary
  selections apply on Done, while Cancel, loading, errors, and stale IDs preserve a safe state.
  New reactions use one blank numeric page field with a small external purpose label, book/page icon,
  and warm shadowed card; historical ranges remain readable in the feed. Text and
  Unicode emoji use the system keyboard, while image/GIF imports keep their caption, alt-text, and
  size validation. Inputs and dismissal stay disabled while saving; a failure keeps the draft and
  exposes retry, while success replaces the local PageReaction before affected projections refresh.
  Scope tabs are content-sized labels inside 48dp hit targets, utility pills use label-small typography
  with warm selected accents, and eligible owned rows align content and Club identity to the trailing
  edge before opening native privacy/hide/remove options on tap.
  Requests contain only the OpenAPI PageReaction fields plus the stable UUID client mutation ID.
- Club detail mirrors the iOS zero/single/deck book-collection states. Compose uses one cover-led
  button with bottom-anchored covers, a progressive blurred lower blend, and a Material modal bottom
  sheet containing the unchanged rows. No inline list or layout interpolation remains.
- That zero/single/deck renderer is used unchanged only in Free Choice. Shared Reading replaces it
  inside the same Books section with the selected-book editorial split card, or role-appropriate
  inset method rows, single-choice poll options, or a waiting card. The blended right-hand cover and
  all-books footer preserve iOS information order. The book body opens the Club book, and a separate
  Shared Reading action opens round participation and management. Compose uses Material surfaces, dialogs,
  TalkBack selection semantics, scalable text reflow, and the system animator-duration setting.
- Manual choice is a cover-card radio group and advances to a separate reading-pace step. Random
  uses a native modal bottom sheet with the same 4.8s acceleration/deceleration curve and 600ms
  celebration as iOS. Draw again appears below Use this book and restarts the local draw even if
  the same book wins again. The chosen result remains stable when returning from scheduling. The system
  animator-duration setting removes travel and confetti while retaining the final book.
- Reading pace mirrors the 14/30/60-day illustrated calendar cards and the 1–365-day custom control;
  preset cards stack at large text sizes. Poll setup previews its stable first four eligible books
  and one Open voting action. Live voting uses `Role.RadioButton` and `selectableGroup`; a second
  choice replaces the first. Failed creation stays open with its draft and inline error.
- Books, Leaderboard, Members, and reading history retain the original Club `headlineLarge`
  scale (28/34 Fraunces 800), now shared by sections across the app with TalkBack heading semantics. There is no collection-only Books menu.
  The selected card uses a neutral surface and text, with unframed artwork across its right 60%,
  a broad leading fade and lower fade, a 28sp title, and a content-driven body with 16dp vertical
  padding. Active rounds omit the redundant status label. At large text sizes, full-width
  copy precedes a 180dp artwork area. The footer has a plain collection action without a chevron.
  The top Club menu includes collection access only when there is no selected footer or Free
  Choice deck, including empty/single collections and read-only Clubs. Delete is offered directly
  in that menu when the server returns `delete_club`; an Owner remains unable to Leave until
  ownership transfer succeeds.
- New method-row, arrow, and selection glyphs use light custom vectors; the other existing native
  substitutions remain as recorded below.
- The reading leaderboard uses a horizontally scrolling Material chip row for All books followed by
  every ClubBook in collection order. Chip availability does not depend on active readers; selecting
  a book with no active reader preserves the chip and keeps the normal card without an explanatory
  message. Every active member appears at zero pages with `0` beside the avatar. Compose omits the
  first-row artwork and primary-color emphasis while the rows are placeholders.

## Page clearance

Full-screen Compose pages use the shared 24dp `stackMd` top inset below the device safe area,
including pages with a back/overflow row. Unlike SwiftUI, those controls are part of page content
rather than a system navigation bar; zero content padding cannot provide their top clearance.
The signed-in Scaffold consumes its applied insets so child pages do not add them again.
Standalone auth pages apply safe-drawing and keyboard insets outside the scroll viewport, keeping
scrolling controls and content out of system bars. Modal sheets retain their native presentation
insets. Club metric values and wrapped labels are centered within equal-width columns, matching iOS.

## Native substitutions

| iOS presentation | Android substitution | Invariant |
| --- | --- | --- |
| SF Symbols | Material Icons/vector assets with the closest semantic glyph | Meaning, selected state, localized content description, and target size. |
| Segmented `Picker`, wheel `Picker`s and the native `DatePicker` in `BookclubPartialDatePicker` | `SingleChoiceSegmentedButtonRow` for Day/Month/Year and the page-history sort; the Material `DatePickerDialog` for Day; a menu of month names or years (1900 to the local current year, newest first) for Month and Year, since Material has no wheel | Not-set switch first; the range ends at the reader's local today; the value is ISO calendar components normalised to the first day of the period, never an instant or typed text; 48dp targets and labelled controls. |
| `NavigationStack` back control | Predictive/system back plus Material back glyph | Same route exit and unsaved-work rule. |
| `TabView`-style custom inset bar | Custom Compose solid bar with active tonal capsule | Five items, exact order, tab/path reset rules, labels, and selected meaning. |
| `sheet` | Material modal bottom sheet or full-screen dialog according to content height | Same decision, state lifetime, dismissal, action order, and retry ownership. The invitation sheet expands when the issued-link state grows, and the compact member sheet suppresses overscroll while retaining genuine overflow. |
| `confirmationDialog` / destructive menu role | Material alert dialog/menu with error-semantic action | Same named consequences and cancel/no-request behavior. |
| What’s new modal | Compose `Dialog` with an explicit scrim and a custom ~92% × 76% raised Surface; the eight locale-specific page-art PNGs are bundled as drawable resources | Same four-step localized sequence, persistent dots, swipe/Next navigation, final check-only marker PATCH, non-dismissible retry behavior, higher-priority presentation gate, and accessibility focus trap. |
| `Menu` | Material dropdown/overflow menu | Server-gated items, order, and destructive semantics. |
| `ShareLink` / activity sheet | Android Sharesheet intent | Only the server-provided invitation share value crosses the boundary. |
| Report on community notes inside the club book picker's read-only details | Report is hidden there on Android (`allowsReport = false`) | `reportSafetyConcern` replaces the active sheet and clears the back stack, so it would dismiss the picker; Report stays on the normal book detail. The picker's Details/Add actions wrap with `FlowRow` at large font scales; a wrapped Add sits at the start of its row, where iOS keeps it trailing. |
| Safety-report form and flag entry points | `SafetyReportSheet` in a Material modal bottom sheet; `MoreHoriz` overflow controls open the report action, and clipboard/support use Android platform intents | Typed Club, member-profile, and shared-note targets; the reason is required, the explanation is capped at 1,000 characters, duplicate submission is blocked, and a failed draft remains retryable. The success receipt stays in memory and exposes copy-reference, support, and Done actions. |
| `UIApplication.setAlternateIconName` | One launcher `activity-alias` per Nookling icon, switched through `PackageManager`, with generated adaptive foreground/background layers | A1 is the default; exactly one of A1–A6 is enabled and the Account picker exposes the same order, names, and selected meaning. Android applies its native mask to the artwork’s own background without a white compatibility plate. |
| Keychain | Android Keystore AES/GCM key plus private ciphertext preferences | Bearer/FCM tokens never appear in plaintext preferences or logs. |
| Dynamic Type | scalable `sp` typography and wrapping Compose layouts | No clipping at supported accessibility scales; information order unchanged. |
| Reduce Motion | system animator-duration accessibility setting | Final state remains; repeating/bounce/celebration motion stops. |

Startup uses a platform XML theme before Compose owns the frame. All six launcher aliases and
the application icon reference adaptive mipmap resources. The asset generator samples each
master’s corner color for the background and insets the full bitmap by 16.6667% in the 108dp
layer, preserving its framing within Android’s 72dp visible area. See Android’s
[adaptive icon guidance](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive).
Notification small icons
temporarily use a system monochrome information glyph because the repository has no approved
monochrome notification master; this substitution must be replaced when that asset exists.

## Navigation and link security

Android declares only the custom/HTTPS link families used by iOS. `AppLinkParser` then rejects
unexpected origins, ports, paths, fragments, extra query items, and malformed invitation tokens.
Tokens stay in memory and never enter saved state, analytics, screenshots, or logs. Auth links take
presentation priority over the signed-in shell. Invite links are held until authentication and
then route through Clubs. Notification destinations follow the same signed-in gate.

Every bottom-tab press runs the same state transition: select the pressed tab and clear
`detailRoute` plus `detailBackStack`. This includes pressing the active tab, which returns that tab
to its root. Club destinations select Clubs before pushing; personal books preserve their
documented originating-tab behavior.

## Firebase and Inngest

Firebase Cloud Messaging is the Android receive SDK. `BookclubMessagingService` stores token
rotation through protected credentials, parses the versioned allowlist and the exact backend
envelopes in
`fixtures/product/push-events.json`, and builds a native notification only when FCM supplies both
title and body. Foreground notifications route through namespaced intent extras; a system-tray tap
after background delivery revalidates the original raw FCM data envelope while ignoring only
Firebase-reserved metadata. It never treats an arbitrary URL from notification data as navigation.

The OpenAPI snapshot versions `upsertPushInstallation` and `deletePushInstallation`, and the
Android transport registry mirrors them. `PushTokenSynchronizer` uploads only the Firebase
installation ID after consent, scopes cached state to the account and current session generation,
serializes mutations, refreshes daily, and keeps a bounded retry journal. Inngest runs on trusted
backend infrastructure only; a durable function may react to a domain event and call FCM HTTP v1
with server credentials. The Android binary has no Inngest SDK/event key or Firebase service-account
material.

`POST_NOTIFICATIONS` is declared and checked on Android 13+; foreground refresh also checks
`NotificationManagerCompat.areNotificationsEnabled()` so a channel-disabled state removes the
registration eligibility until the user enables delivery again.

## Safety and restricted content

`Club.isRestricted`, `ClubUser.isRestricted`, and `SharedClubBookEntry.notesRestricted` are
optional server projections; missing flags mean unrestricted. Android retires cached identity,
artwork, descriptions, and notes when the corresponding flag is present, then shows the localized
neutral Club/member fallback or restricted notice. Ratings and tracked pages remain visible when
the projection supplies them. The viewer's private notes and editing stay private.

The Club overflow always keeps Report Club independent of manager capabilities. Member actions add
Report profile for another member, and the vault adds Report notes only for visible, nonempty notes.
`SafetyReportTarget` carries only the identifiers required by the contract. `SafetyReportDraft`
requires a reason, prevents duplicate taps, keeps the same mutation ID for an unchanged retry, and
rotates it after editing a failed draft. Android maps documented report failures to localized copy
and never surfaces server text. A successful `SafetyReportReceipt` is held only for the in-memory
confirmation surface; Android does not expose report history or poll for status.

Community rating and notes follow iOS. `BookclubCommunityRating` appears on search cards, search
detail, the author-books sheet, the club book picker and the personal book, only when the API sends
`communityRating`. "Notes from readers" loads `listBookCommunityNotes` pages of 20 on search detail
(only when `existsLocally` is true and the book id exists), including when opened from the library; notes carry no
author, a restricted note shows a neutral placeholder, and Report submits a `community_note`
`{bookId, noteId}` target. The personal book no longer lists reader notes: "View more details" opens `LibraryBookDetailScreen`, the same details body as search. "Show on the book page" is offered in the "Create your note" sheet (off by default; new notes use all clubs) and in the per-note audience editor, and a hidden draft value is never sent. The club book search cache expires after 60 seconds.

Restricted Club settings use neutral placeholders and do not send those placeholders or empty
replacements for masked fields. An explicit edit to a masked field enables its value for the update.

## Verification

From `app-android/` with JDK 17 and Android SDK 37.0:

```sh
./gradlew lintDebug testDebugUnitTest assembleDebug
```

The command checks compilation, lint, transport, copy, deep-link, and push unit tests.

From the repository root, `scripts/parity/check-product-parity.sh` regenerates iOS copy and checks
OpenAPI operations/error codes, iOS evidence, semantic palette values, and push routes against Android.

## Public legal access

Landing, signup, and Account expose the same Privacy Policy and Terms/Community Standards actions
as iOS; landing and Account also expose Contact support. Android uses ACTION_VIEW with safe
HTTPS/mail destinations, 48dp touch targets, and stacked legal actions at large font scales.
For configured canonical paths on the configured API's HTTPS origin, legal links follow the selected
app language (`/privacy` or `/privacy/en`, `/terms` or `/terms/en`); a Terms `version` hash stays in
the URL. External and custom destinations remain unchanged. Missing or invalid build-time
destinations show localized feedback without opening an inferred host.
Signup success shows the mailbox password-setup instructions without installing a session. The
source-level link mapping does not certify a deployed page or configure a production origin. Privacy
and deletion publication details, production destinations, release signing and store submission
remain separate operator decisions.

## Age gate (birth month and year)

`BirthDatePicker` replaces the iOS wheel pickers with two Material `DropdownMenu` selects (month, year). Each opens
with a leading "Select" row meaning no value, so no age is ever preselected. The field frame uses
`BookclubSpace.selectFieldBorderWidth` and `BookclubRadius.input`; targets stay 48dp or taller and each select exposes
`"<label>, <value>"` to TalkBack. Month and year option rows carry `<idPrefix>.birth-<month|year>.option.<n>` tags.
`AgeConfirmationScreen` and `AgeLoadFailedScreen` are non-dismissible (`BackHandler`).

Phase 2.12 pre-registers `BookclubPerksMetric` in both runtime mirrors from
`components.readingInsights`: 440 story viewport, 320×400 logical share card, 3× export
(960×1200). Phase 2.13 implements the paired perks UI. Native pager/year/date
controls and system ACTION_SEND/file-picker adapters while preserving exact iOS component
inputs, page/state order, layout, copy and test tags. Identity is off by default; comparison
uses the external iOS PNG documented in the reading-insights parity manifest.

## Explicit shadow mapping

`BookclubShadow` has the same `color`, `radius` and `y` fields as Swift. Compose's `dropShadow`
and native `DropShadowPainter` implement those values directly; Surface elevation is zero where
this shadow is applied. The cached native painter uses Android's BlurMaskFilter path, supported
below API31. Press indication keeps its scale and semantics, drawing the selected resting/press
shadow once. Library's combined-click menu requests scale-only indication, matching iOS
`BookclubPressStyle`; the row/tile content remains the sole resting-shadow owner.


## Native modal resource identifiers

Compose test tags are exported as Android resource IDs at each native window's existing content root. The main BookclubApp semantics setting does not cross a ModalBottomSheet/Dialog window boundary. AccountSheet and the existing SheetColumn adapter export their descendants once; the remaining tagged native modal owners explicitly export at their window/content root. This is the platform bridge for the same iOS accessibilityIdentifier values, with no additional product identifiers, changed selectors, layout or accessibility labels. NativeSheetPresentationEffect tracks presentation lifetime only and does not supply that semantics property. The Avatar Maestro regression is the primary OS-boundary proof; Compose-only tag lookup cannot establish UIAutomator resource-ID availability.
