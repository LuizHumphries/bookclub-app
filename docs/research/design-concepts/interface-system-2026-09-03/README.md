# Bookclub interface-system approved direction

Status: **approved visual direction; not product-behavior source of truth**  
Date: 2026-09-03  
Priority platform: **iOS**  
Parity platform: Android

This package refines the current Bookclub interface without changing its product model. The live
iOS views remain authoritative for behavior, information order, copy, navigation, and state. The
images in this folder show a visual direction; the numeric contract in
[`../../../../design-system/design-tokens.json`](../../../../design-system/design-tokens.json) and the
rules in [`DESIGN-SYSTEM-PROPOSAL.md`](DESIGN-SYSTEM-PROPOSAL.md) are the implementation
reference. There is no second token contract in this package. Do not measure spacing, type, or
component dimensions from generated pixels.

## Direction

The direction is **quiet editorial utility**:

- Keep the app simple, task-led, and recognizably Bookclub.
- Preserve the signed-in five-tab shell: Home, Library, Clubs, Search, Account.
- Let reading content and opaque cards remain the visual subject.
- Use a faint literary backdrop in the upper part of selected root/detail screens.
- On iOS, reserve translucent material for navigation and control chrome.
- On Android, translate the same hierarchy into Material 3 tonal surfaces and selection states;
  do not imitate iOS glass.
- Add future Badges as one pushed destination reached from Home and Account, not as a sixth tab.

This interpretation follows Apple's current guidance to use Liquid Glass for the navigation and
control layer while preserving content hierarchy, and Material 3's current emphasis on expressive
but usable, adaptive components:

- [Apple: Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/)
- [Apple Human Interface Guidelines: Materials](https://developer.apple.com/design/human-interface-guidelines/materials)
- [Material 3](https://m3.material.io/)
- [Android: Material 3 component overview](https://developer.android.com/design/ui/mobile/guides/components/material-overview)

## Screen concepts

Each file is a standalone screen, not a compressed board.

### iOS-led concepts

- [`01-ios-home.png`](01-ios-home.png) — current Home projection plus a secondary future badge entry.
- [`02-ios-account.png`](02-ios-account.png) — current identity and group order plus the same entry.
- [`03-ios-badges.png`](03-ios-badges.png) — proposed pushed Badges destination.
- [`04-ios-club-detail.png`](04-ios-club-detail.png) — current Club statistics and Shared Reading card semantics.

### Android translations

- [`05-android-home.png`](05-android-home.png)
- [`06-android-account.png`](06-android-account.png)
- [`07-android-badges.png`](07-android-badges.png)
- [`08-android-club-detail.png`](08-android-club-detail.png)

The Android images preserve product parity while using an opaque Material NavigationBar, Material
selection indicators, native system bars, and 48dp interaction targets.

## Background assets

- [`page-backdrop-home-light.png`](../../../../assets/illustration/page-backdrop-home-light.png)
- [`page-backdrop-home-dark.png`](../../../../assets/illustration/page-backdrop-home-dark.png)
- [`page-backdrop-club-detail-light.png`](../../../../assets/illustration/page-backdrop-club-detail-light.png)
- [`page-backdrop-club-detail-dark.png`](../../../../assets/illustration/page-backdrop-club-detail-dark.png)
- [`page-backdrop-literary-light.png`](../../../../assets/illustration/page-backdrop-literary-light.png)
- [`page-backdrop-achievements-light.png`](../../../../assets/illustration/page-backdrop-achievements-light.png)
- [`page-backdrop-literary-dark.png`](../../../../assets/illustration/page-backdrop-literary-dark.png)
- [`page-backdrop-achievements-dark.png`](../../../../assets/illustration/page-backdrop-achievements-dark.png)

These are reusable approved masters at approximately 9:19.5. Home uses its shelf, plant, and
open-book pair; Club detail uses its two-reader pair; Account and Shared Reading use the generic
literary pair; future Badges uses the achievements pair. They intentionally fade to the page
surface before the content-heavy part of a screen. They are shared design assets whose named iOS
and Android mirrors are emitted by `assets/scripts/build-app-assets.swift`; screen adoption stays
opt-in through the `PageBackdrop` contract. Verify contrast after real compositing. Decorative
images are never accessibility elements and never receive hit testing.

## Non-goals

- No app behavior, API, persistence, authentication, or navigation code changed in this proposal.
- No sixth tab, public feed, messaging surface, points economy, streak loss or shame language, ranking
  effect, or other people's streaks beside yours. A flame counter and Flame Tier are allowed.
- No new color ramp, font family, arbitrary radius, or one-off gap.
- No generated screen is a screenshot-test golden. Goldens must come from deterministic app views.

## Review and handoff

- [`DESIGN-SYSTEM-PROPOSAL.md`](DESIGN-SYSTEM-PROPOSAL.md) records the approved vocabulary, layout
  grammar, platform mapping, badge structure, and acceptance rules.
- [`../../../../design-system/design-tokens.json`](../../../../design-system/design-tokens.json) is the
  only canonical machine-readable contract.
- [`AUDIT.md`](AUDIT.md) records the source-backed interface findings that should be resolved when
  the approved direction is adopted.
