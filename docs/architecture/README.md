# Native app architecture

How the iOS and Android code is organized, and the rules that keep it that way. Both apps are
declarative UI (SwiftUI, Jetpack Compose), so the model is the same one React uses: small
components, composed into screens, grouped by feature, with state held next to the feature that owns
it. This document is the contract; `scripts/architecture/check_file_size.py` enforces the size part
in CI.

Why: small files are easier to test, easier to review, and let us compare the same feature on both
platforms side by side instead of diffing 7,000-line files. Parity is judged per feature slice.

## Layers

| Layer | iOS (`app-ios/Bookclub/`) | Android (`com.bookclub.app`) | Holds |
|---|---|---|---|
| App shell | `App/` | `app/` | launch, session gate, navigation host, deep links, DI wiring |
| Features | `Features/<Feature>/` | `feature/<feature>/` | screens, components, state holder, feature models |
| Core | `Core/<Area>/` | `core/<area>/` | networking, auth, persistence, push, settings, copy |
| Design system | `Core/Theme/`, `Core/Components/` | `ui/theme/`, `ui/components/` | tokens and shared, feature-agnostic components |

Dependency direction: `App → Features → Core` for screens, state holders and services. Features
never import another feature's internals. A Core transport or persistence service may import a
public, data-only model from the feature that owns its iOS counterpart when that source slot is part
of the parity contract; Core must not import feature views, components or state holders. The shell
composes features and injects their service interfaces.

## Feature map (the shared vocabulary)

The same names are used on both platforms so a slice can be compared file against file.

| Feature | iOS folder | Android package | Scope |
|---|---|---|---|
| Auth | `Features/Auth` | `feature.auth` | landing, sign in/up, verification, password reset, auth links |
| Account | `Features/Account` | `feature.account` | profile, name/photo, settings, language, appearance, app icon, delete account |
| Home | `Features/Home` | `feature.home` | home tab, cards, greeting |
| ReadingGoal | `Features/ReadingGoal` | `feature.readinggoal` | yearly goal, progress and pace, finished and planned book lists |
| ReadingInsights | `Features/ReadingInsights` | `feature.readinginsights` | advanced aggregates, unlocked annual stories and local share |
| LibraryImport | `Features/LibraryImport` | `feature.libraryimport` | Goodreads picker, progress, unmatched resolution |
| Streak | `Features/Streak` | `feature.streak` | streak, calendar, day log |
| Library | `Features/Library` | `feature.library` | library tab, filters, grid/list, add book |
| UserBook | `Features/UserBook` | `feature.userbook` | personal book screen, reading progress, ratings, notes, reviews |
| Search | `Features/Search` | `feature.search` | book and author search |
| Badges | `Features/Badges` | `feature.badges` | badges, awards, seen acknowledgements |
| Clubs | `Features/Clubs/<Sub>` | `feature.clubs.<sub>` | see sub-features below |
| Reactions | `Features/Reactions` | `feature.reactions` | page reactions: composer, rows, media, audience |
| CommunityNotes | `Features/CommunityNotes` | `feature.communitynotes` | community notes sheet and previews |
| Push | `Features/Push` | `feature.push` | notification permission, token sync, notification preferences, push routing |
| WhatsNew | `Features/WhatsNew` | `feature.whatsnew` | changelog presentation |

Clubs sub-features: `Overview` (list, create, detail shell), `Books` (club books, picker, past
reads), `Members`, `Invitations`, `SharedReading`, `Vault`, `Settings`, `Lifecycle` (leave, delete,
close, transfer ownership, withdrawal).

Account settings shared across features live in iOS `Core/Settings` and Android `core/settings`.
This includes the account-wide reading timezone contract and its synchronization service; Push
owns notification permission and preference interactions, while Streak and UserBook consume the
shared setting before date-sensitive reads and writes.

If a file does not fit a feature, add the feature here in the same change; do not park code in a
catch-all (`Utils`, `Helpers`, `Misc`, `Common`, `Shared`).

## Anatomy of a feature

```
Features/ReadingGoal/                    feature/readinggoal/
  Models/ReadingGoalSnapshot.swift        models/ReadingGoalSnapshot.kt
  Services/ReadingGoalService.swift       services/ReadingGoalService.kt
  Store/ReadingGoalStore.swift            store/ReadingGoalStore.kt
  Views/ReadingGoalView.swift             views/ReadingGoalView.kt
  Components/                             components/
    ReadingGoalHomeCard.swift               ReadingGoalHomeCard.kt
    ReadingGoalEditorSheet.swift            ReadingGoalEditorSheet.kt
```

Older screens may still use a `Screen` suffix on Android; that is historical naming, not a
framework requirement. New work and directly changed host files use the same type and file stem on
both platforms.

- **Screen**: composes components, reads state, forwards events. No business rules.
- **Component**: one visual unit. Takes values and closures, owns no network or session state, and
  has a `Preview`. If it appears in two features it moves to the design system.
- **State holder**: owns the feature's mutable state, in-flight jobs, and request generations. On
  Android the matching `*Model` or `*Store` owns Compose state or a StateFlow observation snapshot;
  on iOS an `@Observable` or `ObservableObject` model owns the corresponding values. Names,
  responsibilities and public inputs follow the iOS source.
- **Feature models**: types only this feature needs.

## State ownership

- One state holder per feature. A holder reads and writes only its own slice of state; cross-feature
  effects go through the shell (a callback or an event), not by reaching into another holder.
- `SessionViewModel` (Android) composes the session services and feature owners. `BookclubUiState`
  carries the remaining authentication/age gate, settings and derived shell metadata; it contains no
  Library, Clubs, Reading Goal, Streak or Badge state projection. Signed-in feature views receive
  their actual typed stores/models and feature callbacks. The older Auth/age host inputs remain
  outside this Library/Account/Clubs migration and are not evidence of whole-repository parity.
- `ReadingGoalStore` owns goal requests and state on both platforms. Android exposes its own
  `uiState` StateFlow; iOS publishes the corresponding values through Observation. The shell reads
  those owners directly rather than copying their state into a whole-app reducer.
- Compose navigation uses per-entry `ViewModelStore` retention for SwiftUI's retained `@State`,
  plus a `SaveableStateHolder` for scroll/other saveable view state. A popped entry is cleared only
  after its exit animation; account epoch replacement clears all entries. `NativeNavigationTransition`
  and `BookclubZoomTransition` map NavigationStack/Namespace zoom to Compose shared bounds.
  Their runtime validation must be recorded separately from component inventory.
- Button-triggered work that must survive a dismissed sheet or covered screen uses the native
  session task scope corresponding to Swift's unstructured Task, with account/session fences.
  Composition scopes remain appropriate for view-bound animation and refresh lifetimes.
- Network and persistence live in repositories/services in Core, not in views or composables.

## Composition rules (React-style screens)

A screen reads state and composes components; it holds no layout details. Think `BadgesScreen` with
`BadgesHeader`, `BadgeGrid`, `BadgeDetailSheet`, each in its own file.

1. **One component per file**, named after the type. The same name on iOS and Android, so a
   component can be compared directly across platforms (`BadgeTile.swift` / `BadgeTile.kt`).
2. **Stateless leaves.** A component takes values and closures/callbacks, never the whole model or
   controller, so it can have a preview and a test.
3. **Variants, not boolean piles.** Several looks of one component are an enum or sealed type (or
   separate components), not a row of `isX` flags.
4. **Slots for containers.** A wrapper takes its content as `@ViewBuilder` (SwiftUI) or a
   `@Composable` lambda (Compose), the way a React component takes `children`.
5. **Hoist state to the screen or feature holder.** Leaves do not own business or session state.
6. **Promote repeats.** The same header, card or row on a second screen becomes one shared,
   slot-based component in the design system.
7. **Matching props.** Prop and variant names match across platforms; per-feature pairing tables
   live in `docs/architecture/parity/`.

Extraction changes call sites, so it is not checked with `verify_split.py`. Instead, capture the
screen before (screenshots and view/semantics text), refactor, capture again and compare, using a
throwaway check that is deleted once the feature is green. Existing tests and Maestro flows still run.

## Rules (also in each platform's `AGENTS.md`)

1. **Size.** File size is not a criterion; componentize by responsibility, not line count.
   `scripts/architecture/check_file_size.py` only reports large files and never fails.
2. **Feature first.** New code goes in the feature folder that owns it, never in a root-level or
   cross-feature file.
3. **No god objects.** No type or file that serves several features. Extract before adding.
4. **DRY by promotion.** When the same UI or logic appears a second time, promote it to a shared
   component in the design system or Core, with a test, and replace both uses.
5. **Copy and tokens.** Visible text comes from the copy catalog and values from the theme. Never
   hard-code either in a component.
6. **Mirror names.** A new iOS type gets the same name and folder slot on Android (and vice versa),
   so slices stay comparable. Add it to the feature map if it is a new feature.
7. **Tests mirror source.** A test file covers one source file or one feature slice and lives in the
   matching folder. No file that tests several features.
8. **Behavior-preserving moves.** Structure changes never change behavior, copy, layout, or
   semantics. Moves and logic changes go in separate commits. See `refactor-playbook.md`.

## Tools

```sh
python3 scripts/architecture/check_file_size.py          # the CI size ratchet
python3 scripts/architecture/check_file_size.py --report # largest files
python3 scripts/architecture/check_component_parity.py   # iOS/Android component pairing (CI)
python3 scripts/architecture/verify_split.py --help      # prove a split moved code verbatim
ruby scripts/architecture/sync_xcodeproj.rb              # sync Bookclub.xcodeproj with folders
```

Agents and skills: `.claude/agents/feature-splitter.md` does a split, `.claude/agents/parity-reviewer.md`
reviews one, and `.claude/skills/feature-structure/SKILL.md` is the short rule card.

Core Entitlements owns effective capability flags and API limit snapshots; it is session scoped.
Feature manifests distinguish actual source pairs, unfinished boundaries and stack-required
adapters. A passing inventory proves file pairing only; inputs, behavior, layout, accessibility,
state lifetimes and native journeys need separate evidence.
