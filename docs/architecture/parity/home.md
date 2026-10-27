# Home source parity

The current iOS `Features/Home` implementation is authoritative. Android now mirrors the fifteen source files and Components slots. `HomeView` receives `userName`, canonical `LibraryStore`, optional cover `namespace`, `onNavigate`, `onOpenBook`, async `onReopenClub`, optional `BadgesStore`/`StreakStore`/`ReadingGoalStore` and their open callbacks, plus initial `greetingHour`. It has no whole-app state, action bundle, global Club projection or global badge/Streak owner. Its state is the initial hour, finish celebration, pending Club reopen and DayLog model/in-flight guard.

## Components and inputs

| Component | Product inputs |
| --- | --- |
| `HomeReadingCarousel` | `readings`, `store`, `copy`, optional `namespace`, `onNavigateToSearch`, `onOpenBook`, `onFinish` |
| `HomeClubCarousel` | `clubs`, `copy`, `onNavigateToCreate`, `onOpenClub`, `onRequestReopen` |
| `HomeCarouselHeader` | `title`, `count`, `pageIndex`, `pageCount`, `pageAccessibility`, `onAdjust` |
| `HomeCarouselPager` | `items`, `selectedID` binding, `card` slot; native `key` maps Swift's Identifiable generic constraint |
| `ReadingStats` | `store`, `copy`, `onOpenLibrary` |
| `ReadingCard` | `reading`, `store`, `copy`, optional `namespace`, `onOpen`, `onFinish` |
| `ClubPaceCard` | `club`, `copy`, `onOpen`, `onRequestReopen` |
| `HomeClubCardContent` | `resolve(club)` returning Closed(canReopen), Reading or NoBook |
| `BadgesHomePreview` | `store`, `copy`, `onOpen`; feature/loading leaves are private in this file |
| `HomeClubReopenSheet` | `club`, `copy`, async `onReopen` |
| `HomeStatCounts`, `HomeLoadingState`, `homeGreetingText` | `books`; `label`; `copy`, `readings`, `hour` |

The canonical LibraryStore derives reading groups (reading, then paused, then one Want-to-read book) and focus-first Club ordering. Home does not reconstruct those projections from global caches. Closed Club content wins over book/empty state; only the source-projected reopen permission supplies the action. A new reopen intent creates its ID at confirmation, reuses it only after connectivity ambiguity, installs the accepted response through the shell callback and retains ordinary failure state for explicit retry.

The order is greeting, initial-load skeleton or loaded content, status counts, annual goal, available Streak calendar, personal carousel, Club carousel and optional badge preview. Unknown Streak data stays hidden; an actual zero is valid visible data. Home opens DayLog using the profile-local date/timezone, active books and a per-book in-flight guard. Submit calls the canonical Store and fences the captured native account/session before/after suspension. Nullable accepted activity verdict is valid; service errors remain failures. Initial tasks await Library, Badges, Streak and goal in source order. Accepted mutation/foreground refresh remains a shell responsibility, without synthesized badges or Streak events.

## Native mappings and outstanding transition proof

Compose state is retained through the shell's per-entry ViewModelStore adapter. Local copy/settings/auth/dismiss/task environments replace Swift environments. Composable content and MutableState map ViewBuilder and bindings. Native material sheets use independent identity/dismissal claims, including a busy reopen sheet. Manual button work uses the session task scope so accepted follow-up survives sheet disposal. Static card shadows remain static; source BookclubPressStyle actions use scale-only native indication.

The pager keeps full-width page slots with an inner gutter and a selected-ID binding. The native identity closure supplies the generic identity constraint rather than exposing a new product option. The header's native scroll accessibility action maps Increment/Decrement, preserving selected-ID reconciliation on removal/reorder. Art/number formatters and asset-backed catalog adapters are native implementation details.

Swift's Namespace.ID maps to the native `BookclubZoomScope` input. `app/NativeNavigationTransition.kt` owns Compose SharedTransitionLayout/navigation-entry lifetimes; `ui/components/BookclubZoomTransition.kt` connects source and destination cover IDs through native shared bounds. Home forwards the namespace through HomeReadingCarousel and ReadingCard. This adapter is implemented in source; final native push/pop, reduced-motion and interruption proof remains pending. The type substitution is required by the stack, while the transition behavior is required on both platforms; file inventory alone proves neither animation nor layout equivalence.

## Verification boundaries

Retained Home greeting, source Club-content/Library projection, calendar grid and copy/accessibility cases were migrated to canonical owners. Native calendar-height coverage now drives actual StreakStore held requests. A Home owner runtime case covers hidden unknown history, visible zero and actual month-button dispatch. The old global-actions recomposition diagnostic and its assertion-free second test were retired; they cannot justify runtime-performance claims for the new owners. No new source probe was introduced. Owner/native gates and actual screen comparisons must be reported from the final integrated build.

```parity
ios: Features/Home
android: feature/home
BadgesHomePreview <-> BadgesHomePreview
ClubPaceCard <-> ClubPaceCard
HomeCarouselHeader <-> HomeCarouselHeader
HomeCarouselPager <-> HomeCarouselPager
HomeClubCardContent <-> HomeClubCardContent
HomeClubCarousel <-> HomeClubCarousel
HomeClubReopenSheet <-> HomeClubReopenSheet
HomeGreeting <-> HomeGreeting
HomeLoadingState <-> HomeLoadingState
HomeReadingCarousel <-> HomeReadingCarousel
HomeRoute <-> HomeRoute
HomeStatCounts <-> HomeStatCounts
HomeView <-> HomeView
ReadingCard <-> ReadingCard
ReadingStats <-> ReadingStats
android-only: HomeFormatting - native catalog-backed number formatting equivalent to BookclubCopy
```


## Authenticated-shell event wiring

The central native accepted-mutation observer preserves the source Home subscription: a badge-affecting Club-only command refreshes Streak while the canonical selected tab is Home, including a book/Club pushed above that Home root. It does not add that Home-only refresh while Library or another tab is selected. Existing reading-mutation Streak refresh behavior remains independent. This is a native retained-route adapter for HomeView's NotificationCenter subscription, with no synthesized activity or awards. Initial authenticated loading awaits Streak before Goal so the first year request uses the server's account-local date; foreground and device-zone refresh await the failure-owning Push settings load, then Streak and Goal, while capability/year requests stay parallel. Native Root/held-stats regressions are authored; final artifact execution remains a separate gate.
