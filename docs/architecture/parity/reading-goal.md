# Reading goal parity manifest (iOS)

Phase 2.10. The free yearly reading goal ("Meta de leitura") and the planned year on
Want-to-read books. iOS is the product authority; Android 2.11 ports it from this file.
Transport: API 2.7 (`GET`/`PUT /v1/reading-goals/{year}`, `PATCH /v1/user-books/{id}` with
`plannedYear`). Dates are calendar components: the goal year follows the account time zone
(`StreakStore.today`), never a UTC instant.

## Models, service and store

| Type | File |
| --- | --- |
| `ReadingGoalSnapshot`, `ReadingGoalPace`, `ReadingGoalBookPage`, `ReadingGoalFinishedBook`, `ReadingGoalPlannedBook`, `PutReadingGoalRequest` | `Models/ReadingGoalSnapshot.swift` |
| `ReadingGoalFetching`, `ReadingGoalService` | `Services/ReadingGoalService.swift` |
| `ReadingGoalStore`, `ReadingGoalList` | `Store/ReadingGoalStore.swift` |

Store behaviour to match: current year to +10 is editable, earlier years are read-only (a save
there is refused locally; the API answers `409 READING_GOAL_YEAR_READ_ONLY`). A target of 0
removes the goal. A failed refresh keeps the last good view; only a first load shows failure
(Home says nothing, the screen shows Try again). Each list pages on its own. The store refreshes on
foreground, time-zone change and every badge-affecting mutation, and forgets everything on session
loss.

## UI components

| Component | testTag / identifier | Notes |
| --- | --- | --- |
| `ReadingGoalHomeCard` | `home.reading-goal.card` | Home, after the streak calendar. Ring + "N of M books" + pace, or the invitation to set a goal. Tapping opens the screen. A failed load renders nothing. |
| `ReadingGoalView` | n/a | Pushed route `readingGoal`; back button, title, year switcher, summary, two lists. |
| `ReadingGoalYearSwitcher` | `reading-goal.year`, `.year.previous`, `.year.next` | Arrows stop at the range ends; 44pt/48dp targets. |
| `ReadingGoalSummaryCard` | `reading-goal.edit`, `reading-goal.reached`, `reading-goal.pace` | Edit is absent for past years. Reached shows "Goal reached" with the month; no confetti, badge or push. |
| `ReadingGoalRing` | n/a | Primary-only ring (132 / 56 compact, stroke 12 / 6) from `readingGoalRing` in `design-tokens.json`. Reduce Motion: no sweep animation. |
| `ReadingGoalEditorSheet` | `reading-goal.editor.field`, `.save`, `.remove` | 1...1000 field with stepper; Remove only when a goal exists (sends 0). |
| `ReadingGoalBookSection` | `reading-goal.finished`, `reading-goal.planned` | Cover rows, "Show more" when another page exists. |
| `PersonalBookPlannedYearSection` | `book.planned-year` | Book detail, Want-to-read only. Years current...+10 plus clear. |
| `LibraryPlannedYearMenu` | n/a | Library context menu "Read in…", Want-to-read only. |

Library filter: `LibraryPlannedYearFilter` (any, none, year) lives in `LibraryQuery`; the menu in
`LibraryQueryControls` is hidden until at least one book has a planned year. Filtering is client-side
on `userBook.plannedYear`.

## Copy keys (English / Portuguese, `BookclubCopy+ReadingGoal.swift`)

`readingGoalTitle` Reading goal / Meta de leitura · `readingGoalReached` Goal reached / Meta alcançada ·
`readingGoalSetAction` · `readingGoalEditAction` · `readingGoalSaveAction` · `readingGoalRemoveAction` ·
`readingGoalPace(difference:expected:)` ("N ahead of pace", "On pace", "Pace so far: X books" — facts only,
never "behind") · `readingGoalReadIn(year)` Read in / Lidos em · `readingGoalPlannedFor(year)` Planned for /
Planejados para · `plannedYearAction` Read in… / Ler em… · `plannedYearClearAction` · `plannedYearFilter*` ·
`apiErrorReadingGoalYearReadOnly` · `apiErrorPlannedYearOutOfRange` · `apiErrorUserBookNotWantToRead`.
VoiceOver/TalkBack label for the card: count and pace in one sentence, e.g. "12 of 24 books, 3 ahead of pace".

## Component pairing (iOS <-> Android)

Android 2.11 replaces each `ios-only` line below with a pair as it ports the component.

```parity
ios: Features/ReadingGoal
android: feature/readinggoal
ios-only: ReadingGoalView - Android port pending (2.11)
ios-only: ReadingGoalHomeCard - Android port pending (2.11)
ios-only: ReadingGoalYearSwitcher - Android port pending (2.11)
ios-only: ReadingGoalSummaryCard - Android port pending (2.11)
ios-only: ReadingGoalRing - Android port pending (2.11)
ios-only: ReadingGoalEditorSheet - Android port pending (2.11)
ios-only: ReadingGoalBookSection - Android port pending (2.11)
```
