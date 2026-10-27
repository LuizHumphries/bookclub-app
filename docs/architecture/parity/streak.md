# Streak source parity

Android mirrors the thirty iOS Streak source files, including real feature-owned Models, Services, Store, Components and DayLog folders. The old StreakController/global ProductUiState projection and month cache are retired. `StreakService` directly implements `StreakFetching` over the actual API client; `StreakStore` owns observable stats, visible month, days, loading/failure state, reader paging and request generations.

## Calendar ownership and inputs

| Type | Matching inputs/responsibility |
| --- | --- |
| `StreakStore` | `service`, `calendar`, `now`, `prepareReadingTimeZone`; native `scope` maps Swift's internal retry/paging Tasks |
| `StreakCalendarSection` | `store`, `copy`, `language`, optional `onSelectDay`; owns the info presentation only |
| `StreakCalendarCard` | `store`, `copy`, `language`, optional `onSelectDay` |
| `StreakDayCell` | `day`, optional `record`, `isToday`, `isFuture`, `copy`, `locale`, optional `onSelect` |
| `StreakMonthSummaryBlock` | `copy`, `streakDays`, `tier`, `readingDays`, `pages`, `isLoading`, `isHidden` |
| `StreakFrame` | `tier`, `cornerRadius`; native modifier/content map Swift ViewModifier application |
| `StreakInfoSheet` | `copy`; the presenting section owns the native sheet |
| `StreakBadgeArt`, `ReadingVolumeMarkerImage` | `id` and static milestone/ID methods; `marker` |

The API's asOfDate is authoritative for today and the current month. Until explicit paging, successful refresh follows profile-local rollover. Every refresh supersedes older reads; a stale stats completion cannot start a new month request or publish. Paging immediately clears marks from the previous month. Failed revalidation retains valid stats/data but exposes unavailable history and a neutral frame, never a fabricated zero. The summary is pending until the visible month is loaded, and the grid always reserves six rows. Calendar page quantities and their month sum use Long to retain the Swift64-bit/protocol range; a valid zero remains zero. Unknown/malformed additive flame tier degrades to None while currentStreak remains required.

Timezone preparation precedes date-sensitive requests. The shell awaits its mandatory foreground timezone read before the Streak/goal sequence. A failed preparation does not issue a device-local calendar request. Session clearing advances the owner generation and retires private stats/days; older completions cannot repopulate them. The native task scope supplies lifetime, not a second account/token cache.

## Native adapters and proof limits

CalendarDay keeps components throughout; CalendarMonth uses Gregorian month arithmetic and localized titles, with Foundation weekday numbering mapped explicitly. Instant/ZoneId and native date formatting replace Foundation types. Compose observable state and binding/content arguments replace Observation and SwiftUI bindings/modifiers. The native slot/marker rendering retains the same copy/tags/order; Android touch bounds preserve required accessibility size. Theme tier/reading-volume values remain shared tokens. The only extra Streak file is the native formatting/resource adapter, not another state owner.

Real service HTTP cases cover required/additive fields, date query bounds, zero and >Int32 page totals. Held-read Store cases cover required newer refresh, paging marks/failure and session-loss fences. Retained grid/marker/frame cases and real Store-driven native height/Home tests cover their separate UI boundaries. These tests are authored and migrated; final compilation/test/native results belong to the integrated gate. The inventory below is source presence, not runtime proof.


```parity
ios: Features/Streak
android: feature/streak
ActivityDayReason <-> ActivityDayReason
CalendarDay <-> CalendarDay
CalendarMonth <-> CalendarMonth
FlameTier <-> FlameTier
FlameTier+Color <-> FlameTier+Color
ReadingCalendarBook <-> ReadingCalendarBook
ReadingCalendarDay <-> ReadingCalendarDay
ReadingCalendarResponse <-> ReadingCalendarResponse
ReadingStreakStats <-> ReadingStreakStats
ReadingVolumeMarkerImage <-> ReadingVolumeMarkerImage
StreakBadgeArt <-> StreakBadgeArt
StreakCalendarCard <-> StreakCalendarCard
StreakCalendarSection <-> StreakCalendarSection
StreakDayCell <-> StreakDayCell
StreakDayKind <-> StreakDayKind
StreakDayLogBookRow <-> StreakDayLogBookRow
StreakDayLogClock <-> StreakDayLogClock
StreakDayLogInFlight <-> StreakDayLogInFlight
StreakDayLogMode <-> StreakDayLogMode
StreakDayLogModel <-> StreakDayLogModel
StreakDayLogPagesStepper <-> StreakDayLogPagesStepper
StreakDayLogPreviewCard <-> StreakDayLogPreviewCard
StreakDayLogSheet <-> StreakDayLogSheet
StreakDayLogValidation <-> StreakDayLogValidation
StreakFrame <-> StreakFrame
StreakInfoSheet <-> StreakInfoSheet
StreakMonthSummaryBlock <-> StreakMonthSummaryBlock
StreakService <-> StreakService
StreakStore <-> StreakStore
streakDayLabel <-> streakDayLabel
android-only: StreakPresentation - native localized formatting, system weekday and resource adapters; no calendar owner
```

## Day Log typed owner and inputs

The DayLog subtree now mirrors all twelve Swift source files under `Features/Streak/DayLog` with actual definitions under `feature/streak/daylog`: `ActivityDayReason`, `StreakDayKind`, `StreakDayLogBookRow`, `StreakDayLogClock`, `StreakDayLogInFlight`, `StreakDayLogMode`, `StreakDayLogModel`, `StreakDayLogPagesStepper`, `StreakDayLogPreviewCard`, `StreakDayLogSheet`, `StreakDayLogValidation`, `streakDayLabel`. The old flat DayLog files and Core ActivityDayReason definition are retired, without aliases. `DayLogPhase` becomes the model's nested `Phase`; its Done case carries the accepted verdict.

Product interfaces, in source order:

- `StreakDayLogModel(day, today, books, mode = NewPage, todayAtSubmit = nil, submit)`; submit is suspend `(bookID: String, page: Long, readAt: PartialDate?) -> ActivityDayReason?` and may throw.
- Model state: day, kind, books, selectedBookID, input, mode, phase; derived selectedBook, validation, visibleError, canConfirm, isFinished, readAt, isSaving, id; operations select(id), confirm().
- `StreakDayLogSheet(model, copy, dateLabel)` holds its initial passed model, matching Swift State ownership; Home supplies the ModalBottomSheet/presentation binding.
- `StreakDayLogBookRow(book, isSelected, onSelect)`.
- `StreakDayLogPagesStepper(copy, book, input binding, errorText)`.
- `StreakDayLogPreviewCard(copy, from, to)`.
- `StreakDayLogClock.todayAtSubmit(openToday, profileTimeZone, now)` and `streakDayLabel(day, language)` use canonical CalendarDay.
- `StreakDayKind.classify(day, today)`, daysBetween and windowDays=7. Future days remain non-loggable; older days can save pages while receiving a non-counting server verdict.
- `StreakDayLogValidation.validate(input, mode, current, total)` uses overflow-safe Long arithmetic and `maxTransportPage = 9_007_199_254_740_991`. Full model validation/submit supports the Swift64-bit range. The coordinated canonical progress DTO/service/LibraryStore path now usesLong throughout, including Home's DayLog submit callback. The unknown-total slider's explicitInt32 cap remains a separate source control limit, not a transport narrowing exception.
- `StreakDayLogInFlight.run(id, work)` rejects a second same-book operation through the first suspension and releases admission in finally. Other books can run concurrently, matching actor reentrancy.

The model owns selection, draft reset, phase and verdict. It computes readAt at confirmation using the injected clock, so profile midnight sends the explicitly selected past day. Model submit failures enter Failed with the same draft available for retry. Nullable accepted activityDayReason remains a legitimate Done(null), matching Swift; canonical Store service errors throw. Home owns its retained-native-session fence.

Native adapters are narrow: Compose MutableState/observation, Long for Swift64-bit Int, MutableState input binding, native enabled modifiers, Instant/ZoneId for Foundation time, and the root's LocalDismiss/LocalBookclubTaskScope/LocalBookclubSheetDismissAllowed. The sheet sets dismissal allowance while Saving and keeps its action bar outside scrolling content. The unknown-total slider retains Swift's existing Int32.max control cap while the model/transport contract is64-bit. ActivityDayReason's Kotlin custom serializer represents Swift Decodable and maps future/malformed values to Unknown; fromWire represents the enum's Swift wire initializer.

Verification inventory (pending execution): existing StreakDayLogTest validation/date-window tests now use canonical owners and full transport range. Two real UserBookService HTTP tests preserve readAt/precision/clientMutationId, today's date omission, decoded verdict and profile-local-date behavior. Seven new realmodel/in-flight owner tests cover selection/draft reset, today/past payloads, non-submission of invalid/future entries, profile midnight, held-save busy behavior, retry and nullable accepted verdict, lossless max-protocol-page submission, and admission release across suspension/success/failure. No test-only production seam was introduced. Old tests for a manufactured copy catalog and retired global action flag/key owner were removed; actual progress intent behavior belongs to LibraryStore, and the Library lane was asked to preserve that owning regression.

The parent reported production and AndroidTest compilation green at the eighth integration checkpoint; final model-test execution and native DayLog proof remain separate gates. `/private/tmp/daylog-source-manifest.json` is the historical source-copy receipt, not a current authoritative source tree or runtime result.


Calendar layout uses the source `BookclubSpace.tapTarget` (44) for day/blank cells and month controls; Retry reserves only the source minimum height. Native hit bounds remain 48dp without inflating layout: installed Compose1.12 `AbstractClickableNode.getExtendedTouchPadding` reads `LocalViewConfiguration.minimumTouchTargetSize`; `ViewConfiguration` supplies `DpSize(48,48)`. This replaces the old48dp visible layout and preserves native pointer admission. Larger font content can still grow the source minimum-height cells.

`StreakDayCell` renders marker art only when a reading-volume marker exists, matching the Swift stack. An unmarked date does not reserve a hidden30dp marker below its label. That obsolete Android-only reservation made date-bearing rows taller than all-blank rows and produced an actual3px calendar-height change for February2026; the exact native height regression remains the verification gate, with no tolerance allowance.

Compose's native font metrics require a shared grid-slot reservation: the real marked date measured119px while its unmarked counterpart measured116px on the diagnostic device. `StreakCalendarCard` uses the actual `TextMeasurer` label height plus the existing marker's rounded pixel height, with the source44dp minimum as a floor, for every one of the42 outer grid slots. This preserves the real font/art sizes and font scaling while preventing loaded, loading or all-blank rows from choosing different heights. The inner source cell retains its44dp minimum; no fixed pixel adjustment, invisible marker or test tolerance is used. The unchanged native exact-height regression passed on the measured-reservation APK9b766a07; the raw device receipt is retained outside the repository. This proves the retained loading/loaded month cases, not all font-scale configurations.
