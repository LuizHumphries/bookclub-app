---
name: bookclub-design
description: Apply Bookclub visual tokens and native UI conventions when changing or reviewing a Bookclub surface.
---

The approved `design-system/design-tokens.json` is the cross-platform visual-token and component
contract. The current iOS implementation under `app-ios/Bookclub/` remains authoritative for
user-visible behavior, layout, copy, navigation, and state. When they differ, preserve iOS behavior
and update the affected design documentation or Android parity artifact as appropriate.

Bookclub is a native reading app for teenagers: a personal library, reading progress, notes, and
clubs reading the same book at the same pace. It has no feed, messaging, follower graph, or
marketing site.

## Read what the task touches

Paths below are relative to the repository root.

1. The affected definitions in `design-system/design-tokens.json` for values and component tokens.
2. The current iOS view/model/test files for behavior and the affected row in
   `docs/product/screen-matrix.md` for deliberate product work.
3. The affected component and platform mapping in `design-system/components.md`,
   `design-system/platforms/ios.md`, or `design-system/platforms/android.md`.
4. `design-system/CLAUDE.md`, `foundations.md`, or `PROVENANCE.md` only when the task touches
   their rules, rationale, or provenance.

## Working rules

- No purple or violet. Primary is Electric Cobalt `#2447e0`.
- The cobalt-to-sunset gradient belongs to Hype. Primary buttons are solid cobalt.
- Never hardcode a color, radius, spacing, shadow, duration, or type size in a screen. iOS mirrors
  the JSON in `BookclubTheme.swift`; Android mirrors it in `ui/theme/Theme.kt`.
- Compose from existing native Button, Card, Field, Chip, and ProgressBar components. Preserve
  platform-native presentation and accessibility semantics.
- The reader's collection is a library (`biblioteca`), never “shelf” or “estante”.
- If a component or asset does not exist, ask only when an unresolved product decision changes
  behavior or visual meaning; otherwise follow the platform mapping and existing primitives.
- Assets have one master under root `/assets` and are emitted for each platform by the documented
  asset build. Never hand-edit generated copies. Product copy stays in iOS `BookclubCopy` and the
  generated cross-platform catalog.
- When a visual-token decision changes, update the JSON and both runtime mirrors together. The
  design system is repo-owned; do not re-import an upstream product.
