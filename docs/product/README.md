# Product parity

The live iOS application is the Bookclub product specification. These files make that
implementation inspectable and portable; they are not an independent source of product decisions.

## Authority

Use this order when sources disagree:

1. Current iOS view/model/service behavior in `app-ios/Bookclub/` for product behavior.
2. Current iOS tests in `app-ios/BookclubTests/`.
3. `contracts/bookclub-api-v1.openapi.json` for HTTP operations and schemas.
4. The approved visual-token/component contract in
   [`design-system/design-tokens.json`](../../design-system/design-tokens.json) for cross-platform
   visual values.
5. The generated and reviewed artifacts in this directory and `fixtures/product/`.
6. Android, which must reproduce steps 1–5 with platform-native presentation.

“1:1” means the two clients expose the same information, choices, ordering, states, permissions,
copy meaning, navigation outcomes, destructive safeguards, accessibility meaning, and transport
semantics. It does not mean drawing an iOS back arrow, sheet grabber, SF Symbol, or keyboard on
Android. Those use native equivalents recorded in the Android platform mirror.

## Artifacts

- `screen-matrix.md` — every current route, full-screen state, sheet, dialog, and menu.
- `visual-baselines.md` — deterministic fixture devices, variants, recording, and comparison.
- `design-system/design-tokens.json` — canonical primitive, semantic, and component visual-token
  contract; iOS remains the behavior authority.
- `loading-states.md` — the loading layout, refresh behavior, and progress-indicator audit for every surface.
- `fixtures/product/copy-catalog.json` — generated from every `BookclubCopy.localized` call.
- `fixtures/product/behavior-scenarios.json` — cross-platform state and interaction acceptance
  scenarios, each with iOS evidence.
- `fixtures/product/push-events.json` — the mobile-safe FCM data envelope and the server-side
  Inngest boundary.

## API error copy

Each stable error code in the versioned OpenAPI contract is mapped to bilingual reader-facing copy
in `BookclubCopy` and consumed by both clients through the generated copy catalog. The server's
reason string remains available to transport diagnostics and is not rendered because it has no
language guarantee. A missing code keeps the operation's localized fallback; an unknown code uses
the shared localized unknown-error message.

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

For a visual-token change, update the canonical
[`design-system/design-tokens.json`](../../design-system/design-tokens.json) and the iOS runtime
mirror together, then update `foundations.md`, `components.md`, visual baselines, and Android's
theme mirror. This does not change the iOS-first rule for product behavior.

An Android-only visual adaptation is allowed only for a platform-native primitive. Record the
substitution in `design-system/platforms/android.md`; do not silently change the decision,
information hierarchy, or action order.

## Known engagement boundary

The current OpenAPI snapshot versions engagement settings and push-installation registration. On
the first eligible foreground launch, iOS queries native authorization and Android requests
`POST_NOTIFICATIONS` only on API 33+ when it is not granted; both persist a device-level,
versioned v1 attempted marker before invoking the OS, and neither prompts from previews/tests.
Already-determined iOS state and pre-33 Android are recorded without a runtime dialog. This
prompt is independent of authentication and does not enable server preferences. Both clients
activate push-installation operations only after explicit account consent and a currently enabled
system notification state. The protected registration state is account-scoped, retries with a
bounded mutation journal, and refreshes the Firebase installation ID daily. Inngest remains
trusted backend infrastructure only. No mobile binary may contain an Inngest event key or Firebase
service-account credential.

Authenticated engagement settings also carry the monotonic
`lastPresentedChangelogSequence`. When that marker is behind the current app sequence, the shell
keeps a localized four-step What’s new modal pending and advances the marker only from the final
completion action through the authenticated engagement PATCH (the server applies
greatest(existing, supplied)). The modal is a raised ~76% surface with persistent dots and
swipe/Next navigation, appears once per account/sequence only after higher-priority native
surfaces yield, and a failed marker write remains recoverable without silently losing the pending
presentation.

New accounts start with both engagement categories enabled. The account-wide notification consent
controls whether those category settings are touchable; turning it off leaves their remembered
values unchanged and visible at 70% opacity, and does not issue a category-settings PATCH.
