# Bookclub Apps

Before changing product behavior, API integration, authentication,
persistence, or navigation, read the relevant sections of `CONTEXT.md`, the
affected source files, and the relevant platform's `AGENTS.md`. The context
section map is in `CONTEXT.md` under “Task-scoped reading”.

The versioned OpenAPI file in `contracts/` is the transport source of truth.
The current iOS implementation in `app-ios/Bookclub/` is the product source of
truth for user-visible behavior, layout, copy, navigation, and state handling.
When documentation or Android disagrees with current iOS views, update the
documentation or Android implementation to match iOS. A deliberate product
change starts in iOS and updates every parity artifact in the same change.

Before user-visible work, read `docs/product/README.md`, the relevant row in
`docs/product/screen-matrix.md`, and the relevant platform guidance. The current
iOS implementation remains the product-behavior authority. The approved
`design-system/design-tokens.json` is the single cross-platform visual-token and
component contract; `BookclubTheme.swift` and Android `Theme.kt` are its runtime
mirrors, while the remaining design-system docs explain and map that contract.
Keep platform build and test commands inside their respective app directories.
Never commit credentials, bearer tokens,
invitation tokens, authentication-link tokens, FCM registration tokens, or
Firebase service-account material.

For future user-visible behavior changes, run the affected Maestro regression
flows and both platform smoke jobs when the behavior is shared. Every repaired
user journey adds or updates a Maestro regression flow. Documentation-only and
unrelated repository edits do not require a full smoke run.

## Code structure

Both apps are organized by feature, with small components, so iOS and Android slices can be compared
file by file. Before adding or moving code, read `docs/architecture/README.md`. Moves and splits
follow `docs/architecture/refactor-playbook.md` and must not change behavior, copy, or layout.

- New files go in the feature folder that owns them. A new file may not exceed 600 lines (aim for
  under 400). Files listed in `scripts/architecture/file-size-baseline.txt` may not grow; leave them
  smaller when you touch them and run `python3 scripts/architecture/check_file_size.py --update`.
- Never raise a baseline number, and never add a catch-all `Utils`, `Helpers`, `Misc`, or `Common`.
- When the same UI or logic appears a second time, promote it to a shared component or Core type.
- Use the same type names and folder slots on both platforms (feature map in the architecture doc).
- Tests mirror source: one test file per source file or feature slice.
- Run `python3 scripts/architecture/check_file_size.py` before finishing any change that adds or
  grows Swift or Kotlin files.
- Run `python3 scripts/architecture/check_component_parity.py` after touching a feature's components;
  keep the feature's ```parity``` block in `docs/architecture/parity/<feature>.md` in sync.
