# Refactor playbook: splitting without changing behavior

Use this for every file split or move. The product must behave, look, and read exactly as before;
only the file layout changes. If you find a bug, record it and fix it in a separate change.

## Hard constraints

- No change to behavior, copy, layout, animation, accessibility semantics, public API of a type, or
  persisted/transport formats.
- Move code verbatim. Do not rename, reformat, reorder logic, or "clean up" while moving. A renamed
  symbol is a behavior risk and breaks side-by-side comparison with the other platform.
- The only allowed edits to moved code: `package`/`import` lines, visibility widened just enough for
  the new file boundary (`private` → `internal` / `fileprivate`), and the wiring that connects the
  pieces.
- Tests are not weakened or deleted. Existing tests keep passing unmodified, except for imports and
  file location. A test split follows the same verbatim rule.
- Keep each step small enough to build and test on its own.

## Procedure

1. **Baseline.** Build and run the affected tests first. A failure that exists before you start is
   recorded, not fixed.
2. **Map.** Read the file and group members by feature and by cohesion. Write the target file list
   (name, feature folder, what moves) before touching code.
3. **Move.** Create the new files and cut the code across verbatim. Prefer the smallest slice that
   compiles. Do one source file per step.
4. **Prove.** Run `verify_split.py` against the original from git. A pure split reports 0 removed,
   0 added. Wiring and widened visibility are the only acceptable differences; use
   `--ignore-visibility` and `--allow-added/--allow-removed` with the exact counts, and explain them.
5. **Build and test.** Platform commands below. Fix only compile errors from the move.
6. **Ratchet.** Run `check_file_size.py --update` so the smaller size is locked in.
7. **Parity.** Run `scripts/parity/check-product-parity.sh`. It reads specific files by path; when a
   file moves, update its path (read the whole feature folder) in `scripts/parity/check_product_parity.py`
   in the same step.
8. **Docs.** Update any `docs/` or `design-system/` reference to a moved file.

## Android specifics

- Directory equals package: `feature/<name>/` is `com.bookclub.app.feature.<name>`. Update
  `package` and add the imports that same-package files used to get for free.
- `SessionViewModel` is split by extracting **controllers**, not by creating new ViewModels yet.
  Every behavior stays on the same single `BookclubUiState` flow, so the UI and tests are untouched.
  1. Create `SessionStore` holding `mutableState`, the coroutine scope, and the shared helpers
     (toast, error mapping, `updateClubsState`, generation counters that cross features).
  2. Create `<Feature>Controller(store, repositories, copy, ...)` in `feature/<name>/`. Give its
     members the same names the ViewModel used (`private val mutableState = store.mutableState`,
     same job and generation field names) so method bodies move without edits.
  3. In `SessionViewModel`, replace the moved public method with a one-line delegate
     (`fun loadBadges(force: Boolean = false) = badges.loadBadges(force)`). The public API does not
     change, so screens and tests need no edits.
  4. Move one feature at a time, in this order: Badges, Streak, CommunityNotes, Search, Push,
     Reactions, Account, Auth, Library/UserBook, Clubs sub-features.
  5. A controller never calls another controller directly; it uses a function passed in by the
     facade.
- Build and test (JDK 17, from `app-android/`):

  ```sh
  JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./gradlew testDebugUnitTest lintDebug assembleDebug
  ```

## iOS specifics

- The Xcode project lists files explicitly. After any add/move/delete run
  `ruby scripts/architecture/sync_xcodeproj.rb` from the repository root.
- Split a large type with `extension` files named `Type+Concern.swift` in the feature folder; widen
  `private` to `fileprivate`/internal only where the extension needs it.
- Tests are split into one XCTestCase class per feature (`BookclubTests/<Feature>/`, shared base `BookclubTestCase` in `Support/`).
  Keep shared fixtures in `BookclubTests/Support/`. CI selects classes with `-only-testing:`; update
  `.github/workflows/native-parity.yml` with every new class name in the same change.
- Split `BookclubCopy` by feature with `extension BookclubCopy { ... }` files in `Core/Copy/`. The
  copy-catalog exporter (`scripts/parity/export-ios-copy.swift`) must keep working; it reads the
  copy sources and `fixtures/product/copy-catalog.json` must come out byte-identical.
- `BookclubTheme.swift` is a token mirror. Leave it whole.
- Build and test (from `app-ios/`):

  ```sh
  xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Staging \
    -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
  ```

## Componentizing a screen

`verify_split.py` only applies to pure file splits. When a screen is broken into components (see the
composition rules in the README), the call sites change, so use a throwaway before/after check
instead:

1. Before editing, write a temporary test that renders the screen's states (earned/locked, languages,
   light/dark, loading/failure) and saves screenshots plus view or semantics text.
2. Refactor one component at a time with the same names on both platforms.
3. Re-run the test and compare. Zero pixel difference, identical text.
4. Delete the temporary test, then run the real test suites, Maestro flows, and the parity scan.

## Parity rule

After a slice is done on one platform, do the equivalent slice on the other with the same names and
the same folder slot, then compare the two folders file by file. A feature is "split" only when both
platforms have it.

## Definition of done for a step

- Build and tests green on the touched platform; parity scan green.
- `verify_split.py` output attached to the step, differences explained.
- File-size baseline lowered; no file grew.
- No behavior, copy, or layout change. If any exists, it is a bug in the split.
