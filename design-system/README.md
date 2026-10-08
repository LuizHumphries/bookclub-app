# Bookclub design system

This directory is the authoritative cross-platform visual contract for Bookclub. The canonical
token and component references are [`design-tokens.json`](design-tokens.json), which is the only
canonical machine-readable visual-token value document. It uses three layers — primitives, semantic aliases, and component
contracts — so a value has one owner and every platform can resolve the same role.

The current SwiftUI implementation in `app-ios/Bookclub/` remains the product source of truth for
behavior, information order, copy, navigation, and state handling. `BookclubTheme.swift` is iOS's
runtime realization of this visual contract; `Theme.kt` is Android's runtime mirror. Neither
platform may introduce a competing token value. When behavior and visual documentation disagree,
follow iOS behavior and then correct this directory and the Android parity documentation.

## The product

A **native reading app for teenagers** — iOS first, Android next. A personal library, reading
progress, notes, and clubs reading the same book at the same pace.

There is no feed, no messaging, no follower graph and no marketing site in scope. The system is
sized to that product and nothing else.

## Read in this order

| File | What it is |
| --- | --- |
| `CLAUDE.md` | The ten non-negotiables. Short. Read it every time. |
| [`design-tokens.json`](design-tokens.json) | The approved machine-readable visual-token and component contract. |
| `foundations.md` | The human-readable explanation of the primitive and semantic layers. |
| `components.md` | Shared component contracts and state/interaction rules. |
| `platforms/ios.md` | The authoritative SwiftUI locations and current native substitutions. |
| `platforms/android.md` | The Compose mirror, including recorded native substitutions. |
| `PROVENANCE.md` | Where this came from, what was cut, what is missing, how to change it. |

The approved concept package in
[`docs/research/design-concepts/interface-system-2026-09-03/`](../docs/research/design-concepts/interface-system-2026-09-03/)
shows composition only. Its former contract was removed after promotion to this file; do not copy
token values back into that package or measure implementation values from its PNGs.

Images live in `/assets` at the repo root — one master per shipped asset, one generator, every
platform's copies produced from it. The eight approved page-backdrop masters are in
`assets/illustration/` and emit named iOS/Android mirrors through the generator; the runtime opts
into them only through the `PageBackdrop` contract. This directory holds no binaries.

## How to use it

Read `CLAUDE.md`, [`design-tokens.json`](design-tokens.json),
`docs/product/screen-matrix.md`, and the iOS source locations named by the row being implemented.
Build natively. There is no package to install and no stylesheet to link: each platform keeps its
runtime values in one theme file, while review and parity checks compare those mirrors against the
canonical token file.

If something you need is not here, **ask**. Do not invent a component, a colour or an asset —
`PROVENANCE.md` lists the known gaps, and adding to that list is how they get filled.
