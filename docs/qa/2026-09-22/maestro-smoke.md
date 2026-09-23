# Maestro smoke coverage — 2026-09-22

This is the checked-in P0 native smoke lane for iOS and Android. It drives the
normal app launch, authentication, navigation, persistence, and contract-shaped
fixture boundary. It does not replace the existing native, screenshot, parity,
or staging gates, and it does not establish a performance budget.

## Fixture and execution boundary

The platform runners start `scripts/maestro/fixture_server.py` on loopback and
build only the Debug app against that origin. The iOS runner keeps Xcode
DerivedData outside the uploaded artifact root. Set `MAESTRO_DERIVED_DATA` to
override it; the local default is `/private/tmp/bookclub-maestro-ios-derived-data`
and CI uses `RUNNER_TEMP/bookclub-maestro-ios-derived-data`. CI uploads only
JUnit, test/debug output, the platform build log, and the fixture log. The iOS
simulator build uses
Xcode's simulator-safe ad-hoc signing so its existing Keychain session seam is
available across an app relaunch; this does not change release or Staging
signing. The fixture keeps state in memory
so a relaunch can verify readback. It provides synthetic account data and the
following controls:

- `POST /__fixture/reset` resets state;
- `POST /__fixture/fail-next?path=...` makes one matching request fail;
- `POST /__fixture/expire` expires the current synthetic session.

Every flow begins with the shared `fixture-reset.js` control, while state is
preserved across relaunches within that flow. Set `MAESTRO_FLOW` to a flow
filename (with or without `.yaml`) in either platform runner to execute one
flow during a visible local run; it defaults to the full smoke directory.
Set `MAESTRO_KEEP_SIMULATOR=1` for the iOS runner to leave its disposable
simulator booted for visual debugging; the default is to shut it down and delete
it, and the fixture server is stopped in either mode.

The smoke-only synthetic sign-in address `qa.club-owner@example.test` selects
the empty-club setup branch. The retry and current-bearer 401 flows call the
fixture controls from their Maestro JavaScript steps. These are fixture
selectors, not accounts or credentials.

The Android origin override exists only in the `debug` source/build path;
release and Staging keep their existing configured origin. The iOS runner uses
an explicit Debug build setting. The fixture never stores or logs bearer,
invitation, auth-link, FCM, or service credentials. Unexpected app routes fail
loudly so missing contract coverage is visible.

## Stable selectors

| Surface | iOS identifier | Android resource ID |
| --- | --- | --- |
| Signed-out landing | `auth.landing` | `auth.landing` |
| Open sign in/create account | `auth.sign-in.open`, `auth.create-account.open` | same IDs |
| Auth fields and submit | `auth.sign-in.email`, `auth.sign-in.password`, `auth.sign-in.submit` | same IDs |
| Authenticated shell | `shell` | `shell` |
| Five tabs | `tab.home`, `tab.library`, `tab.clubs`, `tab.search`, `tab.account` | same IDs |
| Search and library projections | `tab.search.content`, `search.field`, `search.add.<book-id>`, `tab.library.content` | same IDs |
| Account logout | `account.sign-out` | `account.sign-out` |
| Progress, club, and reaction smoke surfaces | `reading.progress.open`, `reading.progress.value`, `reading.progress.save`, `club.create.open`, `club.create.name`, `club.create.submit`, `club.invite.open`, `reactions.open`, `reactions.add`, `reactions.audience.only-you`, `reactions.page`, `reactions.compose.text`, `reactions.continue`, `reactions.publish` | same IDs |

Selectors identify semantic surfaces and stable entity IDs. The flows do not
use list indexes or coordinates.

## Recorded-case mapping

`implemented` means a checked-in flow exists and passed syntax validation;
`planned` means the recorded case remains a follow-up; `blocked` describes an
execution limitation and is not a product result. “Unrun” is stated explicitly
for every implemented flow in this checkout.

Current mapping count: 8 implemented flows, 5 P0 scenario groups with explicit
follow-up portions, and seven flows plus the Android device run still unrun
locally.

| Recorded case / scenario ID | Flow ID | Status | Platform and evidence |
| --- | --- | --- | --- |
| Sign-in validation; account creation and resend (`auth.sign-in.validation`, `auth.registration.mailbox-setup`) | `auth.sign-in-validation-and-signup-202` | implemented; unrun locally | iOS + Android flow syntax passed; device run is CI-only in this environment |
| Session restore, shell tabs, logout (`auth.restore.valid-session`) | `auth.restore-and-shell` | implemented; iOS targeted pass, Android unrun locally | iOS passed 1/1 on a disposable simulator with ad-hoc signed Debug build; Android flow syntax passed and its device run remains unrun |
| Search add → Library projection → relaunch (`search.serialized-add-handoff`) | `search.serialized-add-handoff` | implemented; unrun locally | iOS + Android flow syntax passed; device run is CI-only in this environment |
| Home/Library progress projection (`reading.progress.absolute`) | `reading.progress-projection` | implemented; unrun locally | both platforms exercise add → page +10 → save → detail projection; duplicate submission remains planned because the save sheet closes after the first accepted mutation |
| Duplicate progress submission (`reading.progress.stable-during-save`) | — | planned | requires a deterministic duplicate response/readback assertion beyond the current fixture route |
| Club create and owner invite surface (`club.create.limit-error`) | `club.create-owner-boundary` | implemented; unrun locally | both platforms create a synthetic club and expose the owner Invite action; cap, acceptance, and member-role safeguards remain planned |
| Invite acceptance and owner/member safeguards (`club.invite-auth-handoff-once`) | — | planned | would require a second synthetic member session and invitation handoff seam |
| Reaction private create (`reactions.composer-contract`) | `reactions.composer-privacy` | implemented; unrun locally | both platforms choose Only you, enter page/content, publish, and assert the saved result |
| Reaction privacy update/delete/cancel (`reactions.privacy-and-safety-actions`) | — | planned | destructive confirmation and cross-club visibility need a second projection and safe fixture assertions |
| Failed request → retry with retained shell/library state (`library.partial-domain-load`) | `library.retry-preserves-state` | implemented; unrun locally | synthetic retry account fails one user-books request, then asserts retry and the retained shell/library surface |
| Current-bearer 401 → signed-out transition (`auth.session.current-bearer-access-loss`) | `auth.current-bearer-401` | implemented; unrun locally | fixture expiry makes the next session-restore request return 401; flow asserts landing and no shell |
| Remaining local Maestro execution | seven flows plus Android device run | unrun locally | one targeted iOS flow has passed; the remaining flows and Android device run remain CI execution work |

The historical PASS, PARTIAL, and FAIL outcomes in
[`tested-steps.md`](tested-steps.md) remain unchanged. Fixture-backed evidence
is not treated as live backend or mailbox delivery evidence.

## Commands and current evidence

The runners are `scripts/maestro/run-ios.sh` and
`scripts/maestro/run-android.sh`. The workflow runs both smoke jobs on every
pull request (and on manual dispatch) on macOS-26 and Ubuntu with JDK 17, a
pinned Maestro 2.10.0 CLI, and artifact upload for JUnit/debug output. The iOS
runner creates a disposable simulator for each run and cleans it up by default;
`MAESTRO_KEEP_SIMULATOR=1` retains it for local visual debugging. The Android
runner accepts only the isolated emulator created by the emulator action and
refuses physical devices before package clearing. External branch-protection
required-check settings are not configured by this repository workflow.
Existing native and parity jobs remain in the workflow.

Checks completed in this checkout:

- `maestro --version`: 2.10.0;
- `maestro check-syntax` on all eight flow files: all passed;
- `PYTHONPYCACHEPREFIX=/tmp/bookclub-python-cache python3 -m py_compile scripts/maestro/fixture_server.py`: passed;
- `bash -n` on the installer and both runners: passed;
- `xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Debug -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build`: passed with host Xcode permissions;
- Android Debug lint and Kotlin/Java compilation reached successfully, but the
  existing `PageReactionServiceTest` has an `InvalidTestClassError` during
  `testDebugUnitTest` initialization. See
  `app-android/app/build/reports/tests/testDebugUnitTest/index.html`.
- Focused local iOS execution: `MAESTRO_FLOW=auth.restore-and-shell.yaml
  MAESTRO_KEEP_SIMULATOR=1 scripts/maestro/run-ios.sh` passed 1/1 on retained
  disposable simulator `Bookclub Maestro local-0-72404-1790126139326304000`
  (`EF444271-CAA4-4B74-B422-0B0658BD02A6`) using the simulator-safe ad-hoc
  Debug signing path. The JUnit artifact was written to
  `/private/tmp/bookclub-maestro-visible-run/junit.xml`. Full-suite and Android
  device execution remain unrun locally.

No three-pass run, deliberate failing assertion, or native performance
measurement is claimed here. CI must provide the normal writable runner network
namespace for the complete smoke lane.
