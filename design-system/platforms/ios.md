# iOS

SwiftUI. `app-ios/`. The only shipping platform today.

## The mirror

`app-ios/Bookclub/BookclubTheme.swift` is the **single** file allowed to hold a value from
`foundations.md`. Nothing else in the app hardcodes a colour, radius, spacing, shadow, duration or
type size.

| Foundation | Swift |
| --- | --- |
| Colour roles | `BookclubColor` — every role is `bookclub(light:dark:)`, a `UIColor` trait closure. Both columns match `foundations.md` hex for hex; `onTertiary`, `tertiaryContainer`, `surfaceContainerLow`, `surfaceContainer` and `outline` are the only roles the app carries that the file does not name |
| Accents | `BookclubAccent` — six `fill`/`ink` pairs, `forKey(_:)` to pick one from content, `behind(_:)` for the surface under a typeset cover |
| `gradient-hype` | `LinearGradient.bookclubHype`, `.bottomLeading → .topTrailing` |
| Type | `BookclubTextStyle` — Fraunces and Plus Jakarta Sans, each style stating its variable axes |
| Space | `BookclubSpace` — `s1…s6`, `containerMargin`, `stackSm/Md/Lg`, `tapTarget` |
| Shape | `BookclubRadius` — always `RoundedRectangle(cornerRadius:style: .continuous)` |
| Elevation | `BookclubShadow` + `.bookclubShadow(_:)` |
| Motion | `BookclubMotion` — durations, curves, `pressScale` |

Components: `BookclubButtonStyle`, `BookclubCard`, `BookclubField`, `BookclubSearchField`,
`BookclubChip`, `BookclubAvatar`, `BookclubNotice`, `BookclubTabBar`, `BookclubAuthHeader`,
`BookclubSectionHeader`, `BookclubProgressBar`, `BookclubCover`, `BookclubCoverPlaceholder`,
`BookclubEmptyState`, `BookclubSettingsGroup`, `BookclubSettingsRow`, `BookclubSettingsValue`,
`BookclubRowDivider`, `BookclubHeroArtwork`, `BookclubPatternBackground`, `BookclubPage`,
`BookclubReadingDial`, `BookclubRatingStars`, `BookclubBadge`, `BookclubToast`,
`BookclubPressStyle`.
Support types: `BookclubGrade` (the rating ramp), `BookclubToastCenter`, `BookclubWindow`.

Copy lives in `BookclubCopy` in `AppSettings.swift` — Portuguese and English side by side, no
literal strings in a screen.

## Deviations from the contract

Product decisions that outrank `foundations.md` / `components.md`. Anything not listed here is a
bug, not a choice.

| Deviation | Where | Why |
| --- | --- | --- |
| **Dark theme.** Every colour role carries a light and a dark value. | `BookclubColor.bookclub(light:dark:)`, `.preferredColorScheme` in `ContentView.swift` | The source brief defined no dark theme; the product owner asked for one in Account. `foundations.md` now carries the ramp and the theme mirrors it — `primary` lifts to `#b3c5ff`, `surface` drops to `#121416`, `surfaceContainerLowest` **rises** to `#1c1f21` so "lowest" keeps meaning "the card". **Derived, not authored**, and still owed a pass by the design owner. Nothing outside the theme file branches on the scheme. |
| The Hype gradient and `onGradient` keep **fixed hues** in both schemes. | `BookclubTheme.swift` | Brand identity, not a surface role. This is why the button style separates `.hype` (on the gradient) from `.solid` (on `primary`), whose foregrounds diverge in dark. |
| `BookclubButtonStyle` takes `fullWidth` (default `true`). | `BookclubTheme.swift` | Inline buttons pad 28/24/18 by size instead of stretching. |
| `danger` button variant. | `BookclubTheme.swift`, Account | `components.md` has it; recorded here because it is tonal geometry with error roles, used only for sign-out and account deletion. |
| `BookclubTabBar`. | `BookclubTheme.swift`, `AppShellView.swift` | Five destinations — Início, Biblioteca, Clubes, Buscar, Conta. Equal-width items, 44 minimum height, glass over a hairline. It sits **outside** the `NavigationStack`, so pushing a book slides the screen and leaves the bar standing. |
| The tab bar's height is **reserved twice**. | `BookclubTabBarHeightKey`, `bookclubTabBarInset(_:)` in `AppShellView.swift` | A `safeAreaInset` applied outside a `NavigationStack` never reaches the screens inside it: every page laid out its scroll view to the full screen, so the last card sat behind the bar and a page only slightly taller than the screen would not scroll at all. The bar measures itself into a preference; the stack's root and every destination reserve that height again with a clear spacer. Measured rather than assumed, because the bar grows with Dynamic Type. |
| **No clubs directory and no club search.** | `ClubsView.swift`, `HomeView.swift` | A club is created or entered by invite; there is no public listing to browse, so no screen offers one. |
| **Create is the only way in from the UI.** | `ClubsView.swift`, `HomeView.swift` | **API gap.** Invitations ship as **token links only** — the OpenAPI document has no redeem-a-code endpoint, so there is nothing for a "use an invite" field to call. The link opens the app on its own. Add the affordance the day a code endpoint exists, not before. |
| The Search tab covers **books only**. | `SearchView.swift`, `BookSearch.swift` | Wired to `GET /v1/books/search` (bearer): 400ms debounce from two characters, `hasNextPage` paging behind one "Show more", and `POST /v1/user-books` to add — a fresh `clientMutationId` per attempt, because a reused one is answered 409. `averageRating` decodes a number **or** a numeric string; the contract allows both. Rows the endpoint cannot add (`source: manual`, no `externalId`) say so instead of showing a dead button. |
| Name is read-only in Account. | `AccountTabView.swift` | **API gap.** There is no user PATCH endpoint in the OpenAPI document, so the row shows the name and does not offer to edit it. It carries **no note about why** — the reader is not the audience for the roadmap. |
| "Password" mails a reset link, and only once the address is confirmed. | `SecurityGroup` in `AccountTabView.swift`, `AuthService.requestPasswordReset` | There is no authenticated change-password endpoint; `POST /v1/auth/password-reset` (202) is the whole mechanism. The row is titled "Password" and says nothing about email in the trailing slot — the Sheet does. Unconfirmed addresses have nowhere to mail a link, so the row is **not tappable** and its note names the one thing that fixes it. The Profile group carries the matching action, wired to `POST /v1/auth/email-verification`. |
| Two-factor is labelled **2FA**. | `SecurityGroup` | "Two-factor (2FA)" / "Autenticação 2FA" — the name readers already know, short enough that neither language wraps the row. Value is "Soon" / "Em breve" because the OpenAPI document has no 2FA path at all. |
| `BookclubAvatar` falls back to initials on an accent pair. | `BookclubTheme.swift` | The API returns no avatar, so most readers have none. The pair comes from the name, so a reader's initials are the same colour every launch. |
| `BookclubChip` used as a **single-choice control** (language, theme). | Account | 36pt pill inside a 44pt hit area, one font weight in both states so selecting never shifts the row. Preferred over `Picker` to keep the settings surface in system geometry. |
| `BookclubPatternBackground` — the reading-room artwork drifting behind the auth **forms**. | `ReadingRoom.imageset` | The system ships no photography. Tiles vertically at **6% opacity** with faded tile edges, one 48s linear loop, `transform`-only, disabled under Reduce Motion. Deliberately below the ambient-shadow threshold: texture, not illustration. Product screens pass `showsPattern: false` — nothing loops outside auth. |
| Club books use compact inline activity signals instead of stacked badges. | `ClubBookSignals` in `ClubsView.swift` | The reader's own activity, the current reader count and the one most-active signal stay legible without competing pills. The signal row falls back to a short vertical stack when needed. |
| Club detail leads with a **typeset identity block**, not a card and not a photo. | `ClubIdentityHeader`, `ClubMark` in `ClubsView.swift` | Replaces `ClubHeaderCard`, which was wrong four ways: a 240pt photo hero fed by an image the API caps at 64×64 (see `PROVENANCE.md` — it could never be sharp); the club name at `headline-lg` directly under the same name in the navigation bar; three 44pt circular actions filled with `surface` **on** a `surface-container-lowest` card, so depth pointed inward; and `radius-card` + `level-1` under a negative page margin, which rounded the corners off the edge of the screen and threw the shadow sideways into nothing. A screen's title block is now page content — mark, name at `headline-lg`, one secondary line carrying state and member count, description. The three actions moved to a navigation-bar overflow menu, and the navigation title is empty so the name is said once. |
| `ClubMark` — a club's initials on an accent pair, at 72 or 48pt. | `ClubMark` in `ClubsView.swift`, `ClubPaceCard` in `HomeView.swift` | The same mark identifies a club on its own screen and on Home, so the tap lands somewhere recognisable. Initials skip Portuguese particles (`do`/`da`/`de`), and the pair is hashed from the club name, so two clubs in a list never look alike and neither changes colour between launches. The picked club image still draws here — 40–72pt is the only size at which a 64px source is not a defect. |
| Club data lives in a **three-number strip** under the identity block. | `ClubStatsStrip`, `ClubMetric` in `ClubsView.swift` | Members, books, reading now — the same shape Home uses for the reader's own numbers, so the two screens read as one app. The club's counts previously had no home at all: they were written as a `ClubPulseCard` that **was never rendered**, leaving member and book counts scattered through the header and the section rows. Reading-now takes `tertiary`, because a reading in progress is reading progress, and it counts **distinct readers, not open reading rows** — counting rows reported "10 reading now" in a four-member club, a number the label cannot mean. |
| **No decorative icon tile beside a heading.** | removed `ClubColorMark` | Five card headings across the club surface each carried a 48pt cobalt-tinted tile holding an SF Symbol. Together with the header's own two, that put seven `primaryTint10` fills on one scroll — rule 2's "all-cobalt screen is not restraint, it is a bank" — and the glyph never said anything the heading beneath it did not. `foundations.md` sets a section header as plain `label-bold` text; `ClubSectionHeader` already did that correctly. The one blessed mark, the fire on the most-read club book, is unaffected. |
| Reading history is **one card with dividers**, two lines a row. | `ClubReadingRow` in `ClubsView.swift` | The same idiom as Members directly above it. It was a `stack` of individually-backgrounded rows at `space-1` — near-touching mini-cards that read as neither a list nor cards — with four stacked lines each, three of them `label-sm` in the same colour, which is a form and not a row. Reader and page count now share one line; the status word, which repeated "Reading" down the entire list, moved into a trailing `tertiary` check that is simply absent while a reading is open. That also removed a cobalt glyph from every row — rule 2 again. |
| Reading history is owner/admin-only. | `ClubAccess.canViewReadingHistory` in `ClubsView.swift` | The history section is rendered only for `owner` and `admin`; members still see shared active-reading signals and the leaderboard. |
| `BookclubHeroArtwork` — the same artwork at full strength on the landing. | `AccountLandingView` | The one place the illustration is an image rather than a texture. It bleeds horizontally only (running it under the status bar makes the clock unreadable), crops 16% off the top (the illustration sits on a black ground, and a black edge fading into a paper page reads as a bug), and dissolves into `surface` before its own bottom edge so no seam shows. Not combined with the pattern: the artwork appears once per screen. |
| `AppIconRoom` ships as an asset; **nothing selects it.** | `Assets.xcassets`, `AppSettings.swift` | The icon picker was cut from Account — a reading app earns a second icon after it earns a reader, not before. The alternate icon, its `RoomMark` preview, `AppIcon`, `AppSettings.icon` and the build wiring (`ASSETCATALOG_COMPILER_ALTERNATE_APPICON_NAMES` + `INCLUDE_ALL_APPICON_ASSETS`) all stay, tested, so restoring the row is a view change only. |
| The profile photo is **device-local**. | `ProfileImageStore` in `AppSettings.swift` | **API gap, not a design decision.** No profile endpoint exists, so the photo cannot follow the reader. Stored as a 512pt square JPEG in Application Support with `.completeFileProtection`, never in preferences. The row does **not** explain this — same rule as the name. Replace the moment the API grows an upload. |
| **Accents.** Six fill/ink pairs beyond the role palette. | `BookclubAccent` in `BookclubTheme.swift` | Recorded in `foundations.md`; **derived, not authored.** The brief has none, and the product owner's note was that the app was too sober for the readers it is for. They carry typeset covers, initials, empty-state glyph tiles, the rating badge and the reading card — never status. The hash is hand-rolled djb2 because `String.hashValue` is seeded per process and would repaint the whole library on every launch. |
| The Home reading card takes an **accent fill**. | `ReadingCard` in `HomeView.swift`, `BookclubCard.fill` | The one tinted card in the app, coloured from the book it is about. It uses `BookclubAccent.behind(title)` rather than `forKey(title)`: an art-less book's typeset cover picks its own pair, and the two matching would sink the cover into the card. |
| Empty states carry a **glyph tile**. | `BookclubEmptyState` | 44pt `radius-sm` tile, accent fill, SF Symbol in that pair's ink. `components.md` used to forbid any mark here; it now allows exactly this one. |
| **The book screen.** | `UserBookView.swift` | The reader's own copy: cover, catalogue line, status, progress, rating, notes. Everything a `PATCH /v1/user-books/{id}` accepts is editable here, and nothing that it does not. Its own header carries the back chevron and the overflow menu, so the navigation bar is hidden. |
| The page control is a **dial, not a button**. | `BookclubReadingDial`, `progressPanel` in `UserBookView.swift`, `updateStrip` in `HomeView.swift` | "Update page" as a labelled button read as paperwork. The dial shows the page inside the ring it fills, on mint, and the **whole panel** is the tap target — 4 pages read is a thing you want to show, not a form you have to file. It opens `BookPageSheet` at a 420pt detent. |
| Notes are a **whole array on the wire**. | `UserBookService.updateNotes`, `notesSection` | The API stores notes as one list, so adding or deleting one sends all of them. The screen owns the list; the service only puts it on the wire. |
| Opening a book **zooms from its cover**. | `bookclubZoomSource` / `bookclubZoomDestination` in `BookclubTheme.swift` | `matchedTransitionSource` + `.navigationTransition(.zoom)` are iOS 18. Both helpers are `#available`-guarded and fall back to a plain push on 17, which is the deployment target. |
| Library is a **grid of cover-led cards**. | `LibraryView.swift` | Two columns, cover at 1.5 filling the card width, title and author beneath, progress hairline at the foot. Cards, not tiles: the title had been wider than the art it belonged to. |
| A save that lands says so, once, in a **toast**. | `BookclubToast`, `BookclubToastCenter`, `.bookclubToast(_:bottomInset:)` | A capsule with `checkmark.circle.fill` over the tab bar for 2.2s, replaced rather than queued when a second save follows. The centre is held by `AppShellView` so it outlives the screen that fired it, and inset by the measured tab bar height. Fired by the book screen, the page sheet, the profile photo and the club detail screen — never by a read. The club's toasts fire from `ClubDetailView`, not from inside the sheets that earn them: the toast layer is applied at the shell, so a toast raised while a sheet is up renders underneath the presentation and is never seen. |
| **Badge** is one component, and the tone carries the state. | `BookclubBadge` in `BookclubTheme.swift` | Three surfaces were each drawing their own and none agreed: the book screen typeset a 26pt capsule inline, the club member row typeset a 40pt one at `controlHeightSm` — a control height on something that is never tappable — and the club book row drew its status as bare `label-bold` in `primary`, which gave "Reading now" and "Not started" the same colour at the same weight. Tones: `neutral`, `primary`, `progress` (mint, reading), `error`, and `accent(_:)` for a fact that is not a status. The contract sets no height, so `BookclubSpace.badgeHeight` borrows `Chip`'s short one — 28, not `tap-target`, because a badge is never tappable. The contract's `tertiary` tone is spelled `progress` here, after the role it carries. |
| Club book status is a **badge, read by tone**. | `ClubBookRow.statusBadge` in `ClubsView.swift` | Mint for reading now, the cobalt container for a finished book, neutral for not started and for archived. Four states in one colour at one weight is not a status mark. |
| "Start reading" is a **ghost button**, not a filled one. | `ClubBookRow` in `ClubsView.swift` | A solid cobalt block on every unread book turned the books list into a column of buttons with the books behind them — rule 2's all-cobalt screen. The copy was "Read this", a demonstrative pointing at the card the reader is already looking at, and it carried a `book.closed` glyph that repeated its own label. |
| A club member counts as **one reader on one book**. | `ClubBooks.activeReaderCounts` in `ClubsView.swift` | It counted every open reading, so a member who had ever started three books was three readers and every book in the club claimed readers — while the stats strip 200pt above counted *people* and reported less. A club member reads one book at a time, so each is attributed to their most recently started open reading only, and the per-book counts now sum to the strip. The flame mark derives from the same counts. |
| The leaderboard is **scoped by a chip row**, not a carousel. | `ClubCompetition` in `ClubsView.swift` | The ask was a swipeable carousel, with a dropdown as the fallback. `components.md` has no paged container and `Select` is on the **removed** list, so both would be a new component — and a nineteenth component is a conversation, not a local decision. A chip row is how this system already filters a list in place: "All books" plus one chip per book anyone is actually on. "All books" adds a member's readings together, which is the only honest way to rank people across boards of different lengths. The chips scroll the full screen width and re-apply `container-margin` inside, so the first lines up with the cards below and the last runs off the edge. The board previously showed only the club's most-read book, titled with that book's own name — every other book's standings were unreachable. With chips up top the card drops its own title; with a single book and therefore no chips, it keeps it. |
| Club mutations are **gated in the service**. | `ClubService.command(_:_:)` in `ClubsView.swift` | Nothing debounced them, and `saveRole` had no in-flight guard at all, so two taps on "Promote to admin" were two POSTs. A key already in flight, or one that landed inside 1.2s, is dropped rather than sent. Dropped throws `CancellationError`, which every club call site already swallows in silence — a repeat the app chose not to send is not a failure, so it raises no notice and fires no toast. The keys name the action and its target, so distinct actions never block each other. |
| The book screen says **whose reading this is**. | `readingWithBadge` in `UserBookView.swift` | A book read to a club's pace and a book read alone looked identical, and the club is the whole reason the page target moves. The club is the one whose current reading is this book; it wears that club's own accent pair, hashed from its name, so it matches the mark the club wears on the clubs screen — "which club" is a fact about content, not a status. "Personal" shows only while a reading is open. Three marks beside a large cover run out of room, so the row wraps rather than truncating all three. |
| The club stats card counts **members, books, pages, days** — not "reading now". | `ClubStatsStrip` | "Reading now" falls as a club finishes books, so a club that had read four together and was between books reported nought — a stats card claiming the club was empty at its best moment. Pages and days only accumulate. Pages take `tertiary` (mint), the reading-progress ink, and exclude `withdrawn` readings because withdrawing ends the club context. Days are calendar days floored at 1: a club is on day one the moment it exists. Who is reading right now is still on every book row and in the leaderboard. |
| A club book row opens the book screen **whenever the reader owns the book**. | `ClubBookRow` | The tap also required an open reading, so a club book the reader had finished or paused went inert — the screen holding their notes, rating and history for it became unreachable from the club precisely when they had the most written down about it. |
| Opening a club from Home **selects the Clubs tab**. | `AppShellView.navigate` | The club was pushed onto Home's own stack, so the tab bar stayed lit on Home while a club detail filled the screen, and back went to Home rather than to the clubs list. A book can be pushed from anywhere — it has no tab — but a club has one, and a bar pointing at Home under a club screen is the bar reporting the wrong place. It routes through `pendingRouteAfterTabChange`, which clears the stack and pushes in the same event, so the clubs list is the root underneath rather than a screen that flashes past. `createClub` in the same switch already worked this way. |
| Starting a club reading offers **one move, chosen by the reader's own record**. | `ClubReadingSetupSheet.openRecordID` in `ClubsView.swift` | Both moves used to be offered unconditionally, which is why this failed. "Start a new reading" stayed enabled while a live `ReadingRecord` existed — asking the server to open a second pass over a connected record, which `READING_RECORD_CONNECTED`, `USER_BOOK_CONNECTED` and `INVALID_READING_RECORD_TRANSITION` exist to refuse — and "Use current reading" was offered for *any* record including a finished or abandoned one, where there is nothing left to import. `reading`/`paused` are open, `completed`/`abandoned` are spent. The unavailable move is absent, not disabled with a note. The `POST /v1/user-books` that precedes a fresh reading is now best-effort: it fails when the library is stale and the reader already owns the book, and reporting that blamed a book they already had while the reading was never attempted. |
| A club reading that fails to start **names the reason in `DEBUG`**. | `ClubReadingSetupSheet.start` in `ClubsView.swift` | The reader gets one sentence, unchanged. A debug build appends `APIClientError.errorCode` and the server's message, because every failure on this path looked identical and "start reading is broken" could not be told apart from `CLUB_READING_ALREADY_EXISTS`. Release builds never show a code. |
| The rating stars run the **full width**, and their gold is graded. | `BookclubRatingStars`, `BookclubGrade` | One star per fifth of the row, so every target is well past 44pt. The fill warms with the grade — bronze at one, amber through the middle, a diagonal gold sheen at five. Unfilled stars stay outlined, so the value reads from shape before colour. |
| Home opens on a **four-number strip**. | `ReadingStats` in `HomeView.swift` | On the go, want to read, finished, pages read — all four counted from the library the app already holds, in **one pass**. **API gap:** the OpenAPI document has no stats, streak or achievement path, so none of these is a score. The strip is the room gamification will take the day one exists. |
| Every first load shows a **skeleton**, keyed on `isInitialLoad` rather than `isLoading`. | `LibraryStore.isInitialLoad`, `HomeLoadingState`, `ClubsLoadingState`, `LibraryLoadingState`, `ClubDetailLoadingState` | `.task` runs *after* the first render, so a screen gated on `isLoading` paints one frame of the wrong answer — a zeroed stats strip and two "you have nothing yet" empty states — before any request has even started. `isInitialLoad` is true from construction until the first load resolves. Home had no loading state at all. Grey `surface-container-high` blocks in the shape of what replaces them, under `.redacted(.placeholder)`. |
| **No entrance animation anywhere.** | `BookclubEntrance` deleted from `BookclubTheme.swift` | `foundations.md` — "No entrance animation on product screens." Every caller was a product screen: Home staggered four blocks, the book screen five, and Library staggered **every tile in the grid**, which also gave each row its own `@State` and replayed on every return to the tab. The modifier is gone rather than left for the next screen to reach for. |
| `BookclubIcon` — a glyph size ramp, 12 / 14 / 18 / 20 / 24. | `BookclubIcon`, `.bookclubIcon(_:)` in `BookclubTheme.swift` | SF Symbols are drawn by `Font`, so a glyph size **is** a type size and rule 3 covers it. The screens held 27 hardcoded `.font(.system(size:))` calls at 10/11/12/13/14/15/16/17/19/20/22 — eleven sizes, most off any ramp — and mixed `.medium`/`.semibold`/`.bold` per site. The modifier also pins weight, which `foundations.md` fixes globally for the set. |
| Every page paints its **own status-bar band**. | `BookclubWindow`, `BookclubPage` | A scroll view spends the top safe-area inset on its content, so cards scroll under the clock and the island. A reader placed inside that scroll view reports an inset of zero, so the band asks the key window for the real number instead, draws `surface` that tall plus a short fade, and ignores the container safe area to start at y=0. |

## Substitutions

- **SF Symbols instead of a real icon set** — `book.closed`, `book.fill`, `star.fill`,
  `arrow.left`, `arrow.up`, `chevron.left`, `chevron.right`, `ellipsis`, `magnifyingglass`,
  `xmark`, `xmark.circle.fill`, `exclamationmark.circle.fill`, `checkmark.circle.fill`, and the
  tab pairs `house`, `books.vertical`, `person.2`, `person.crop.circle` with their `.fill` twins.
That is the only substitution left — see `PROVENANCE.md`.

## Type

Fraunces and Plus Jakarta Sans ship as **variable** TTFs from `/assets/fonts`, listed in
`UIAppFonts`. Named instances are unusable: Fraunces registers its default as
`Fraunces-9ptBlack` and Plus Jakarta Sans as `PlusJakartaSans-Regular_Bold`, so every style
states its axes outright and resolves through
`UIFontDescriptor(fontAttributes: [.family:, kCTFontVariationAttribute: coords])`.

Two traps, both load-bearing:

- Fraunces defaults to `wght 900, WONK 1`. An unset axis is not a neutral fallback, it is the
  loudest face in the family.
- If the family name does not match, CoreText silently resolves to **Helvetica**. The resolver
  guards on `base.familyName != family` and falls back to the system face on purpose, because a
  silent Helvetica is worse than an obvious system font.

Dynamic Type comes from `UIFontMetrics.scaledFont(for:)`, so the scale stays honest at every
text size.

## Assets

`Resources/Assets.xcassets` is a **folder reference**: new imagesets and appiconsets need no
`pbxproj` edit. Never edit an asset in the catalog by hand — change the master in `/assets` and
run `swift assets/scripts/build-app-assets.swift`.

Every new `.swift` file **does** need four manual lines in the hand-authored `project.pbxproj`.

## Built so far

Landing, sign in, create account, password reset, email verification, home, library, book search,
the book screen, clubs, account.

`LibraryStore` is live: it reads `GET /v1/user-books` and `GET /v1/reading-records` and flattens
them into one shelf, and it writes rating, notes, page and status straight through. Adding a book
from search lands on that book's screen rather than on a list that has silently grown by one. The
sample data behind `BOOKCLUB_SAMPLE_DATA` survives for Debug and for tests only.

Club creation and club detail are wired through `.createClub` and `.club` in the Clubs tab.

Signed-in screens cannot be *reached* by driving the simulator — authenticating means typing a
password, which the agent will not do — but a session restored from the keychain survives
reinstalls, so an already-signed-in simulator can be screenshotted. Anything else needs a snapshot
test.
