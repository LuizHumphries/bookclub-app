# Bookclub design system — the non-negotiables

Short on purpose. Read it every time. These rules describe the current iOS product; the SwiftUI
views settle any ambiguity about behavior. Visual values are owned by the approved
[`design-tokens.json`](design-tokens.json); detail lives in `foundations.md`, `components.md`, and
the shared screen matrix.

## What this system is for

A **native reading app for teenagers** — iOS and Android. A personal library, reading progress,
notes, and clubs reading the same book at the same pace. There is no feed, no messaging, no
follower graph. If a rule here only makes sense for a social feed or a marketing site, it is not
part of this system.

## The ten rules

1. **No purple, no violet.** Primary is Electric Cobalt `#2447e0`.
2. **One action colour, six content colours.** Cobalt carries every action — full stop. Sunset is
   reserved (rule 4) and mint belongs to reading progress. Colour that is about *content* comes
   from the six accent pairs in `foundations.md`: a typeset cover, an avatar's initials, an
   empty-state glyph, the one card that *is* a single book. Always the whole fill/ink pair, always
   picked from the content itself so it never changes between launches, and **never** to mean
   something — a colour that carries meaning is a role, not an accent. This is a reading app for
   teenagers: an all-cobalt screen is not restraint, it is a bank.
3. **Centralize values.** `design-tokens.json` is the cross-platform visual-token source of truth.
   iOS realizes it in `BookclubTheme.swift`; Android mirrors it in `Theme.kt`. Existing iOS view
   geometry and behavior remain authoritative until intentionally refactored, and a deliberate
   visual change updates the token contract plus both platform mirrors in the same change.
4. **The gradient is not decoration.** `gradient-hype` (45°, cobalt → sunset) belongs to the Hype
   action and nothing else. Primary buttons are **solid cobalt**. A gradient button is the single
   fastest way to make this app look generated.
5. **Type is the design.** Fraunces 700/800/900 for headings, Plus Jakarta Sans 400/500/700 for
   body and UI. Nothing else. Display sizes go Black at `-0.02em`, and only `display-lg` turns
   Fraunces' `WONK` axis on.
6. **Depth is shadow, not borders.** Cobalt-tinted ambient shadow. Cards never get a border.
   Hairlines exist only on inputs, chips and list separators.
7. **Press = scale 98% + less shadow blur.** 120ms. No other feedback on tap.
8. **Left-aligned and native.** Content stacks against the leading edge. Centred logo-over-title-
   over-subtitle layouts, floating hero cards and full-width gradient pills are template tells.
9. **No emoji in product chrome.** Not in buttons, labels, empty states, settings or errors.
10. **Fixed vocabulary:** Club, Discuss, Share, Story, Hype. The reader's own collection is a
    **library** (`biblioteca`) — never "shelf" or "estante".

## Copy

Sentence case everywhere. Second person. Buttons 1–3 words. One sentence per idea. Errors say
what to do next and never blame the reader. **Never explain our own gaps to the reader**: "editing
this needs a server change", "this only lives on your phone", "coming in a later version" are
notes about the build, not about their account. If a thing cannot be done yet, the UI does not
offer it and says nothing. The one exception is a condition the reader can actually clear — "confirm
your email first" is a next step, not an apology. Portuguese and English are authored side by side
in `BookclubCopy`. The generated shared copy catalog is the Android handoff and is checked against
that iOS source in CI.

## When something is missing

**Ask. Do not invent.** No icon set, no cover art and no photography were ever supplied — see
`PROVENANCE.md` for the full list of gaps and what each platform substitutes today. The approved
backdrop masters are the only shared generated background assets and are emitted through the
named platform mirrors described in `assets/README.md`; they remain optional decorative layers.
Inventing an asset or a token hides the gap; naming it gets it filled.
