# Bookclub Apps

Before changing product behavior, API integration, authentication,
persistence, or navigation, read `CONTEXT.md` and the relevant platform's
`AGENTS.md`.

The versioned OpenAPI file in `contracts/` is the transport source of truth.
The current iOS implementation in `app-ios/Bookclub/` is the product source of
truth for user-visible behavior, layout, copy, navigation, and state handling.
When documentation or Android disagrees with current iOS views, update the
documentation or Android implementation to match iOS. A deliberate product
change starts in iOS and updates every parity artifact in the same change.

Before user-visible work, read `docs/product/README.md`, the relevant row in
`docs/product/screen-matrix.md`, and the relevant platform guidance. The files
under `design-system/` are an Android/web porting mirror of iOS, not an
independent authority. Keep platform build and test commands inside their
respective app directories. Never commit credentials, bearer tokens,
invitation tokens, authentication-link tokens, FCM registration tokens, or
Firebase service-account material.
