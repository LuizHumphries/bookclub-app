# Bookclub design system

The source of truth for every Bookclub surface. When product code and this directory disagree,
this directory wins and the product code is the defect.

## The product

A **native reading app for teenagers** — iOS first, Android next. A personal library, reading
progress, notes, and clubs reading the same book at the same pace.

There is no feed, no messaging, no follower graph and no marketing site in scope. The system is
sized to that product and nothing else.

## Read in this order

| File | What it is |
| --- | --- |
| `CLAUDE.md` | The ten non-negotiables. Short. Read it every time. |
| `foundations.md` | The canonical values: colour, type, space, shape, elevation, motion, icons, voice. |
| `components.md` | The thirteen components, as contracts — geometry, states, tokens. |
| `platforms/ios.md` | How SwiftUI implements it, plus the recorded drift and deviations. |
| `platforms/android.md` | The same contract for Compose. Not built yet. |
| `PROVENANCE.md` | Where this came from, what was cut, what is missing, how to change it. |

Images live in `/assets` at the repo root — one master per asset, one generator, every platform's
copies produced from it. This directory holds no binaries.

## How to use it

Read `CLAUDE.md` and `foundations.md`, then the component entries you need. Build natively. There
is no package to install and no stylesheet to link: `foundations.md` is mirrored by exactly one
file per platform, and screens resolve everything from that.

If something you need is not here, **ask**. Do not invent a component, a colour or an asset —
`PROVENANCE.md` lists the known gaps, and adding to that list is how they get filled.
