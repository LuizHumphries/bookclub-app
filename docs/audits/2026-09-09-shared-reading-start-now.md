# Shared Reading “Start now” QA — 2026-09-09

This audit covers the scheduled-round action introduced for Shared Reading. It uses a disposable staging account and a club created through the rendered iOS UI. The screenshots contain only the disposable club name and book title; no authentication or invitation tokens are included.

## Checks

- Built and launched the iOS Debug app on an iPhone 17 Pro simulator with XcodeBuildMCP. Build completed successfully.
- Ran the iOS simulator test suite: **331 passed, 0 failed, 0 skipped**.
- Signed in through the rendered iOS UI, created a club with nonempty name and description, added *The Hobbit*, changed the club to Shared Reading, and scheduled the round for **2026-09-10 11:56** in the device's **America/Sao_Paulo** local timezone.
- iOS Club detail displayed “Próximo livro” with the scheduled date. Shared Reading detail displayed the centered “Começa em breve” card and “Começar agora”. Tapping it sent the existing round start operation; staging returned `The Shared Reading Round deadline has not passed.` and the card remained scheduled.
- Android, using the same disposable staging account, reloaded the iOS-created club and displayed the same scheduled start time and the computed **2026-10-10 11:56** deadline in the device's **America/Sao_Paulo** local timezone. Its centered Shared Reading card exposed “Start now”. Tapping it preserved the scheduled card and rendered the same server rejection.
- For a separate visual fixture, the scheduled round was canceled through the rendered iOS UI and a new round was started immediately through the rendered “Começar agora” setup. Both platforms displayed the active card with *The Hobbit* and the computed deadline. This active fixture confirms the visual layout only; it is a different round and does not prove that the scheduled round transitioned early.

## Evidence

- [iOS scheduled rejection](2026-09-08-ui-paths/evidence/ios-shared-reading-start-rejection.png)
- [Android scheduled rejection](2026-09-08-ui-paths/evidence/android-shared-reading-start-rejection.png)
- [iOS active card](2026-09-08-ui-paths/evidence/ios-shared-reading-active.png)
- [Android active card](2026-09-08-ui-paths/evidence/android-shared-reading-active.png)

The rendered screens expose the round dates and state, but not the opaque round UUID. No protected token was read or persisted to obtain it. The stable existing round ID is covered by the transport tests and the UI action was verified against the staged round itself.

## Required checks

- iOS XcodeBuildMCP `build_sim` with `configuration=Staging` and `CODE_SIGNING_ALLOWED=NO` completed successfully, and the matching `test_sim` completed with **331 passed, 0 failed, 0 skipped** on iPhone 17 Pro. These are the repository's required release-like build/test commands: `xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Staging -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build` and the matching iPhone 17 Pro `test` command.
- Android's required commands all pass from `app-android/` with Android Studio's bundled JDK: `./gradlew lintDebug testDebugUnitTest assembleDebug` (**BUILD SUCCESSFUL**), `./gradlew validateDebugScreenshotTest` (**BUILD SUCCESSFUL**), and `./gradlew connectedDebugAndroidTest` (**BUILD SUCCESSFUL**, 5 tests on Pixel 8 API 37). No screenshot baseline artifact was generated or updated.
- `scripts/parity/check-product-parity.sh` passes with `Product parity fixtures, iOS evidence, Android mirrors, and OpenAPI registry agree.` `git diff --check` also passes. Cross-platform behavior is covered by the iOS source change, Android parity change, the shared behavior fixture, and the screen-matrix row; no separate generated parity artifact was produced.

## Contract boundary

The observed staging request was rejected before its scheduled `startsAt` with `The Shared Reading Round deadline has not passed.` The committed OpenAPI and product contract describe a due-only start transition; this QA run does not claim that a due transition was separately exercised. The client exposes the start action before `startsAt`, sends the existing round ID, and preserves the nonblank API error and scheduled state when staging rejects the early transition. Enabling an early Owner/Admin transition requires a coordinated backend and OpenAPI change that defines `startsAt`, `startedAt`, and `deadlineAt` semantics while preserving round and ClubReading identity and idempotency.

## Android setup limitation

The Android create-club form was also exercised, but its current repository request includes explicit JSON `null` values for optional `description` and `image`; staging rejected both attempts with the generic connection copy. The cross-platform QA above avoids that unrelated defect by reusing the valid iOS-created staging club.

## Cleanup

The staging Club was deleted through the rendered iOS Club settings flow. The disposable staging account was then deleted through the rendered Account flow with its current password; iOS returned to the signed-out landing screen. Android was stopped and relaunched from Android Studio after deletion and returned to its signed-out landing screen, clearing the cached Shared Reading card without deleting unrelated emulator data. No credential or token was read during cleanup.
