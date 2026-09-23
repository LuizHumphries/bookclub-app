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
