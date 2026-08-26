# Bookclub design mirror

The current SwiftUI implementation in `app-ios/Bookclub/` is the product source of truth. This
directory describes that implementation in platform-neutral terms so Android and future surfaces
can reproduce it. When this directory disagrees with a current iOS view, update this directory.

## The product

A **native reading app for teenagers** — iOS first, Android next. A personal library, reading
progress, notes, and clubs reading the same book at the same pace.

There is no feed, no messaging, no follower graph and no marketing site in scope. The system is
sized to that product and nothing else.

## Read in this order

| File | What it is |
| --- | --- |
| `CLAUDE.md` | The ten non-negotiables. Short. Read it every time. |
| `foundations.md` | The portable mirror of values currently used by `BookclubTheme.swift`. |
| `components.md` | Shared component contracts extracted from current iOS geometry and states. |
| `platforms/ios.md` | The authoritative SwiftUI locations and current native substitutions. |
| `platforms/android.md` | The Compose mirror, including recorded native substitutions. |
| `PROVENANCE.md` | Where this came from, what was cut, what is missing, how to change it. |

Images live in `/assets` at the repo root — one master per asset, one generator, every platform's
copies produced from it. This directory holds no binaries.

## How to use it

Read `CLAUDE.md`, `docs/product/screen-matrix.md`, and the iOS source locations named by the row
being implemented. Build natively. There is no package to install and no stylesheet to link:
each platform keeps its values in one theme file, while parity checks compare the portable mirror
against iOS.

If something you need is not here, **ask**. Do not invent a component, a colour or an asset —
`PROVENANCE.md` lists the known gaps, and adding to that list is how they get filled.
