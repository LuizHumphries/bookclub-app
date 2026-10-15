# Shared UI components (Android)

`ui/components/BookclubComponents.kt` (1524 lines) and `ui/components/FeatureComponents.kt` (1297 lines) are split by component into `ui/components/` (61 files, same package, so no call-site changes). verify_split: 0 removed, 0 added.

- Buttons and interaction: `BookclubButton`, `BookclubButtonVariant`, `BookclubButtonSize`, `BookclubIconButton`, `BookclubTextButton`, `BookclubFloatingActionButton`, `BookclubActionGroup`, `BookclubDropdownMenuItem`, `BookclubViewModeToggle`, `BookclubPressIndication` (with `bookclubPress`, `bookclubSelectable`).
- Page chrome: `BookclubPage`, `BookclubLazyPage`, `BookclubPageBackdrop`, `BookclubPatternBackground`, `BookclubAuthHeader`, `BookclubTabBar`, `BookclubTabItem`, `BookclubBackHeader`.
- Content: notices, chips, fields, empty states (and side art/backdrops), cards, settings group/row, covers, avatar, badges, ratings, progress dial/bar, club marks, completion and finish celebration, skeletons, `BookclubBitmap` loader.

The two page-backdrop parity assertions now read `BookclubPage.kt` and `BookclubPageBackdrop.kt`. No behavior, copy, layout or accessibility change.
