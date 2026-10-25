# iOS app shell, network core and service moves

No behavior, copy, layout, animation or accessibility change; no type renames. Verified by compilation, the unchanged unit-test baseline and the product parity script (UI of these types needs live services or an app host, so no snapshot harness was used).

## App shell (`app-ios/Bookclub/App/`)

| File | Contents |
| --- | --- |
| `BookclubApp.swift` | `@main` app |
| `Debug/BadgeAwardDebugPreview.swift` | `#if DEBUG` badge award debug service and preview (file-private widened to internal) |
| `Debug/FixtureDeviceTimeZone.swift` | `#if DEBUG` Maestro launch hook (`bookclubDeviceTimeZone`) that sets the process time zone; Android counterpart `app/debug/FixtureDeviceTimeZone.kt` (`BuildConfig.DEBUG` only) |
| `ContentView.swift` (+`Body`, `+Navigation`) | Root auth/app switch: state, init, body, destination/navigation and auth-link handling |
| `AuthSessionLifecycle.swift` | Session lifecycle helper |
| `AppShellView.swift` (+`Body`, `+Tabs`, `+Navigation`) | Shell state/init; body overlays; tab content; destination, open, push destination, badge award, club reopen |
| `Navigation/` | `AppTab`, `AppRoute`, `AppShellNavigationState` |
| `Links/` | `AuthDeepLink` helpers, `AppDeepLink`, `InvitationTokenPolicy`, invitation state types, `AppLinkCoordinator` (+`Presentation`, +`Acceptance`) |
| `Components/` | `SessionRestoreRecoveryView`, `BookclubLaunchView`, `BookclubTabBarInset` (View extension, was private), `BadgeAwardPresentationProbe` |

## Network core (`Core/Network/`)

`APIClient` plus `APIEnvelopes`, `APIErrorCode`, `APIClientError` (with session invalidation and message localization), `APIPagination`, `APITimestamp`, `MutationRequest` (the last three were declared in `UserBookService.swift`).

## Services and models

| Destination | Contents |
| --- | --- |
| `Features/UserBook/Service/` | `UserBookService` with `+Library`, `+Annotations`, `+Reactions` |
| `Features/UserBook/Models/` | book, annotation, reading record, progress, request and transition types |
| `Features/Reactions/Models/` | page reaction content/visibility/API/request types and the former `PageReactionService.swift` validation helpers (`PageReactionValidation.swift`) |
| `Features/Clubs/Models/`, `Features/Clubs/Service/` | see `clubs.md` |

Members of split types that were `private`/`private(set)` became internal so sibling extension files can reach them.

## iOS and Android differences

None introduced; parity script paths now point at the moved files.

Phase 2.12 adds the three session-owned perk stores and routes to the iOS shell. Android wiring
is pending Phase 2.13. `AppShellView+Perks.swift` isolates lifecycle modifiers solely because the
combined SwiftUI body exceeded compiler type-check limits; it adds no separate state owner.
Account deletion has the narrow `AuthService.onAccountDeleted(String)` callback bound at shell
construction to remove only that account's last import ID after authoritative204.
