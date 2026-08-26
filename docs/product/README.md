# Product parity

The live iOS application is the Bookclub product specification. These files make that
implementation inspectable and portable; they are not an independent source of product decisions.

## Authority

Use this order when sources disagree:

1. Current iOS view/model/service behavior in `app-ios/Bookclub/`.
2. Current iOS tests in `app-ios/BookclubTests/`.
3. `contracts/bookclub-api-v1.openapi.json` for HTTP operations and schemas.
4. The generated and reviewed artifacts in this directory and `fixtures/product/`.
5. Android, which must reproduce steps 1–4 with platform-native presentation.

“1:1” means the two clients expose the same information, choices, ordering, states, permissions,
copy meaning, navigation outcomes, destructive safeguards, accessibility meaning, and transport
semantics. It does not mean drawing an iOS back arrow, sheet grabber, SF Symbol, or keyboard on
Android. Those use native equivalents recorded in the Android platform mirror.

## Artifacts

- `screen-matrix.md` — every current route, full-screen state, sheet, dialog, and menu.
- `visual-baselines.md` — deterministic fixture devices, variants, recording, and comparison.
- `fixtures/product/copy-catalog.json` — generated from every `BookclubCopy.localized` call.
- `fixtures/product/behavior-scenarios.json` — cross-platform state and interaction acceptance
  scenarios, each with iOS evidence.
- `fixtures/product/push-events.json` — the mobile-safe FCM data envelope and the server-side
  Inngest boundary.

The copy catalog is generated. Do not edit it by hand:

```sh
swift scripts/parity/export-ios-copy.swift \
  app-ios/Bookclub/AppSettings.swift \
  fixtures/product/copy-catalog.json
```

Run the parity audit from the repository root:

```sh
scripts/parity/check-product-parity.sh
```

## Change workflow

For a deliberate product change:

1. Change the iOS view/model/service and its iOS tests.
2. Update the affected rows in `screen-matrix.md` and behavior scenarios.
3. Regenerate the copy catalog if `BookclubCopy` changed.
4. Record or update deterministic iOS baselines for a visual change.
5. Port the same outcome to Android, including Android tests/baselines.
6. Run both platform checks and the root parity audit.

An Android-only visual adaptation is allowed only for a platform-native primitive. Record the
substitution in `design-system/platforms/android.md`; do not silently change the decision,
information hierarchy, or action order.

## Known contract boundary

The current OpenAPI snapshot has no device-registration or notification-preference operation.
Android includes the Firebase SDK, protected token storage, notification routing, and a disabled
registration seam, but must not invent a URL or send a token to an undocumented endpoint. Inngest
runs only on trusted server infrastructure and sends FCM messages from there. No mobile binary may
contain an Inngest event key or Firebase service-account credential. The Android 13+ notification
permission prompt remains inactive until registration/delivery exist and its timing is approved as
a user-visible product decision.
