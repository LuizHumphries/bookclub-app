# Ready-to-use implementation prompt

Copy the prompt below into a new Luna task.

---

You are GPT-5.6-Luna. Run this task with the `gpt-5.6-luna` model at maximum (`max`) reasoning effort. Implement this repository task completely and return a reviewable diff, verification evidence, and any genuine environment blockers. Do not stop at a plan or a scaffold. Work in `/Users/lgfrota/Projects/Personal/bookclub-app` and keep existing user changes intact.

Adopt Maestro as the mandatory native end-to-end smoke tester for both the iOS and Android Bookclub apps. The tester must drive the real production screens, view models, navigation, accessibility semantics, persistence, and contract-shaped network boundaries. Build a deterministic debug-only fixture seam that makes the smoke suite repeatable, while keeping release behavior and the staging distribution boundary safe. Add the smallest useful native performance baseline separately; do not present Maestro timeouts as performance benchmarks.

## Authority and initial inspection

Before changing behavior, read the root `AGENTS.md`, `CONTEXT.md` task-scoped sections, `docs/product/README.md`, the relevant rows of `docs/product/screen-matrix.md`, `fixtures/product/behavior-scenarios.json`, the versioned OpenAPI snapshot under `contracts/`, and both platform `AGENTS.md` files. Read the affected iOS sources first because current iOS behavior is the product authority; Android must reproduce its observable states with Compose-native presentation. Inspect the existing `.github/workflows/native-parity.yml`, build configurations, and test setup before adding jobs. Preserve existing unit, screenshot, contract, parity, and golden checks.

The current repository has no Maestro flows or stable Maestro selectors in the app sources. `DEBUG BOOKCLUB_SAMPLE_DATA` in iOS is design sample data, not a comprehensive E2E fixture. Do not use previews, a test-only screen, shell-launched route bypasses, or arbitrary URL overrides as an E2E solution. The OpenAPI file is the transport source of truth. Use real production screens and normal auth/navigation flows.

The current iOS shell is session-gated by `ContentView`, with `AppShellView` owning the five tabs and shared routes. `LibraryStore` is a shared projection. `BookclubApp.swift` constructs iOS configuration and services at launch. Android constructs dependencies in `BookclubApplication.onCreate`, before `MainActivity.onCreate`; an Android fixture or launch-argument seam must therefore be wired before that initialization and must not leave a cached production client behind. Debug-only configuration must remain inaccessible to release or staging distribution builds.

## Verified local facts and constraints

The installed Maestro CLI is `/opt/homebrew/bin/maestro` version 2.10.0. Java is installed, but the reliable invocation uses:

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME=/Users/lgfrota/Library/Android/sdk
export PATH="$ANDROID_HOME/platform-tools:$PATH"
export MAESTRO_CLI_NO_ANALYTICS=1
maestro --version
maestro list-devices --platform ios
maestro list-devices --platform android
```

Do not rely on shell-default Java lookup. CI must install or select JDK 17 explicitly. The Android exports above are a local convenience only; discover the SDK and device paths in CI rather than hardcoding this workstation. The current local iPhone 17 Pro is iOS 26.5 with a transient UDID, and Android `emulator-5554` is reachable through the listed SDK's `adb`. Never hardcode either identifier in CI and never clear a user's general simulator keychain. `clearKeychain` clears the entire iOS keychain; use an isolated test simulator or an app-owned reset path. No live account credentials are available or authorized for this work.

The Maestro CLI supports `mcp`, `list-devices`, `hierarchy`, `check-syntax`, and `test`. At the time of this prompt no Maestro MCP tool was exposed in the task context; in the implementation task, rediscover the configured tools before concluding that none are available. If Maestro MCP device, hierarchy, or run tools are exposed, use them for exploratory inspection and selector discovery. Replay checked-in YAML through the CLI for reproducible CI evidence. Do not claim MCP is broken, reinstall Maestro, or edit global MCP configuration based only on the earlier snapshot. The CLI and checked-in YAML remain the reproducible CI authority. Use `maestro --udid "$DEVICE_ID" hierarchy` when inspecting a selected device. `maestro check-syntax` takes one flow file, not a folder, and has no useful `--help` mode. After creating every flow, run it individually, for example `maestro check-syntax path/to/flow.yaml`.

## Required implementation

1. **Design the debug fixture seam.** Prefer one lightweight local deterministic fixture server or interception layer shared by the two platform runners when the existing architecture makes that viable; otherwise use the smallest platform-native equivalent and explain the boundary. Responses must be contract-shaped and cover auth, users, books, reading records, clubs, reactions, pagination, errors, and session expiry. Use a predictable clock, media, ordering, and pagination. Fail unexpected requests loudly. Generate synthetic credentials in memory and redact them from logs, screenshots, JUnit, and uploaded artifacts. Do not place bearer tokens, invitation tokens, auth-link tokens, FCM IDs, or service credentials in fixtures.

The fixture must support stateful write/readback across relaunch so a flow proves that a mutation is projected correctly, rather than only asserting a mocked response. Exercise the normal sign-in flow using fake contract responses; a sign-up `202` remains signed out and shows the email-instructions state. Add explicit controls for network failure, retry, and current-bearer `401` session invalidation. Do not add a release-accessible login bypass, production-origin override, or invented production API. Use `#if DEBUG` and Android debug source sets/configuration, and verify the Staging/release path cannot activate it.

2. **Add stable accessibility selectors.** Inspect the actual Maestro hierarchy on both platforms. Add stable semantic IDs to SwiftUI with `accessibilityIdentifier` and to Compose with `testTag`/resource IDs as appropriate. Keep real accessible labels, values, roles, and spoken content intact; never hide children merely to make a selector pass. IDs should describe the semantic surface and include stable entity IDs where needed. Do not select by list index or coordinates except for an unavoidable OS-owned surface, and document that exception. Do not use `optional: true` for required assertions, long sleeps, or broad retries that hide flakes.

3. **Create a shared Maestro workspace.** Add a checked-in config and a small set of shared flows with platform subflows only where native interaction differs. Use tags such as `smoke`, `regression`, and `platform-ios`/`platform-android`. Keep flow names and IDs tied to product scenario IDs and the coverage map. The P0 `smoke` suite must independently cover:

   - signed-out launch, sign-in validation, and sign-up `202` staying signed out;
   - fixture sign-in, all five shell tabs, session restore, and logout;
   - Search add-book, immediate Library/personal-book projection, and persistence after relaunch;
   - progress change reflected on Home, Library, and Club projections, including duplicate-submission protection;
   - Club creation, invite acceptance, role safeguards, and the relevant owner/member boundary;
   - reaction create, privacy/state behavior, delete, cancel, and confirm;
   - a failed request followed by retry while valid state remains visible;
   - an authenticated `401` causing the normal signed-out transition.

Derive exact labels, routes, destructive confirmations, empty/loading/error states, and any product-detail scenario from current iOS sources and the screen matrix. Cover the same core flows on both platforms. Add regression tags for shared reading (start new and existing where supported), terminal and role states, empty/loading/pagination, changelog permissions and priority, auth/invite links, account settings, English/Portuguese, light/dark, large text, accessibility, app resume, and offline errors. Maintain an explicit table of `planned`, `implemented`, and `blocked` scenarios with product ID, fixture data, platform, and reason; do not silently count untested cases as covered.

4. **Add per-platform runners.** Put runner scripts under an appropriate `scripts/maestro` location and run platform build/test commands from the platform directories. The scripts must select an isolated booted device, wait for boot and fixture readiness, build/install the debug app, run syntax checks, run tagged flows, and write unique absolute artifact directories. The Maestro invocation shape is:

```sh
maestro --udid "$DEVICE_ID" test ../.maestro \
  -e APP_ID=com.bookclub.app.debug \
  --include-tags smoke \
  --format JUNIT \
  --output "$ARTIFACT_DIR/junit.xml" \
  --test-output-dir "$ARTIFACT_DIR/tests" \
  --debug-output "$ARTIFACT_DIR/debug"
```

Use the correct relative workspace and app ID for each platform after wiring the fixture seam. Do not claim this command works until the app is installed and the fixture arguments are actually implemented. For iOS, retain the existing required Staging build/test and Debug `ParityGoldenTests`. Run these from `app-ios/` against the selected device, adapting only paths required by the existing project:

```sh
# Required existing platform checks.
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Staging \
  -sdk iphonesimulator -destination "id=$IOS_DEVICE_ID" test
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Debug \
  -sdk iphonesimulator -destination "id=$IOS_DEVICE_ID" \
  -only-testing:BookclubTests/ParityGoldenTests test

# Repository-grounded debug build/install template; verify the generated app path.
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Debug \
  -sdk iphonesimulator -destination "id=$IOS_DEVICE_ID" \
  -derivedDataPath "$DERIVED_DATA" CODE_SIGNING_ALLOWED=NO build
xcrun simctl install "$IOS_DEVICE_ID" \
  "$DERIVED_DATA/Build/Products/Debug-iphonesimulator/Bookclub.app"
```

Verify the actual executable output path instead of assuming it. For Android, retain and run from `app-android/`:

```sh
./gradlew lintDebug testDebugUnitTest assembleDebug
./gradlew validateDebugScreenshotTest
./gradlew connectedDebugAndroidTest
adb -s "$ANDROID_DEVICE_ID" install -r app/build/outputs/apk/debug/app-debug.apk
```

Run the Maestro Android suite after installation. Keep the root `scripts/parity/check-product-parity.sh` in the validation path.

5. **Integrate CI without weakening existing gates.** Extend `.github/workflows/native-parity.yml` or add a focused workflow so PR smoke is required by documented repository policy on both macOS-26 iOS and Ubuntu Android jobs. Document the policy; do not silently change external branch protection. Install/verify Maestro 2.10.0 from a pinned, reviewable source or checksum rather than an uncontrolled `latest` installer. Set JDK 17, Android SDK 37, the proper simulator/emulator image, accelerator/architecture setup, boot/install waits, and deterministic fixture readiness. Run syntax checks and smoke flows with nonzero exit propagation; do not use `continue-on-error`. Upload JUnit, Maestro debug output/screenshots, and native logs always, with secrets and token-like values redacted. Trigger the smoke path for relevant app, fixture, flow, script, contract, shared product fixture, and workflow changes. Keep a broader regression/tag suite in the scheduled CI workflow and label it separately from PR smoke.

6. **Performance is a separate evidence lane.** Maestro timeout is a responsiveness sentinel and cannot establish startup, memory, hitch, or frame budgets. There is currently no verified XCTest performance-metrics harness or Android Macrobenchmark harness. Add the smallest maintainable native baseline that the project structure supports: XCTest launch/memory/hitch measurements on iOS and an Android Macrobenchmark for startup/frame timing. Use a controlled fixed device/build workload, state exactly which measurements are available, and stage any release-grade gate until stable hardware and baseline thresholds exist. Never claim simulator debug FPS or an arbitrary timeout is a release performance guarantee. Keep existing screenshot gates, and use Maestro screenshots as interaction evidence unless a native baseline comparison has been reviewed. Call out the remaining lack of human VoiceOver/TalkBack usability review explicitly.

7. **Record a concise future-work policy.** Update the root and affected platform `AGENTS.md` files with a short rule that future user-visible behavior changes must run the affected Maestro flows plus both platform smoke suites when behavior is shared, and every repaired user journey must add or update a regression flow. Keep the rule scoped to behavior changes; documentation-only or unrelated repository edits do not require a full smoke run. Do not create unrelated documentation churn.

## Acceptance and final report

The implementation is complete only when both platform smoke suites run three consecutive isolated passes, every required flow has passed syntax checks, and one deliberate controlled negative assertion proves a failing assertion exits nonzero. Existing native/parity/screenshot checks still pass. The final diff includes the fixture seam, selectors, config/flows, runners, CI policy, coverage map, and testing documentation, plus any minimal native performance harness or a concrete staged blocker with the command and hardware it needs. No release/staging build can activate the fixture seam, and no sensitive token appears in repository files or artifacts.

Report changed files, the coverage matrix counts and explicit blocked items, exact commands and results, artifact paths, the three-pass evidence, and any environment limitation. Do not claim a suite, backend integration, verified email delivery, or native performance baseline was run unless it actually was. If deterministic client coverage is complete but live backend correctness is still unproven, document a future narrow staging integration suite using disposable accounts and dedicated infrastructure; do not invent credentials.

Use these primary references while implementing:

- [Maestro MCP](https://docs.maestro.dev/get-started/maestro-mcp)
- [Maestro test reports and artifacts](https://docs.maestro.dev/maestro-flows/workspace-management/test-reports-and-artifacts.md)
- [Maestro flow control and `detect`](https://docs.maestro.dev/maestro-flows/flow-control-and-logic/detect-maestro.md)
- [`launchApp`](https://docs.maestro.dev/reference/commands-available/launchapp.md)
- [`assertScreenshot`](https://docs.maestro.dev/reference/commands-available/assertscreenshot.md)
- [Maestro SwiftUI support](https://docs.maestro.dev/get-started/supported-platform/ios/swiftui.md)
- [Maestro Jetpack Compose support](https://docs.maestro.dev/get-started/supported-platform/android/jetpack.md)
- [Android Macrobenchmark overview](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview)
- [Apple XCTest performance tests](https://developer.apple.com/documentation/xctest/performance-tests)

---
