# Bookclub design system — the non-negotiables

Short on purpose. Read it every time. Detail lives in `foundations.md` and `components.md`.

## What this system is for

A **native reading app for teenagers** — iOS and Android. A personal library, reading progress,
notes, and clubs reading the same book at the same pace. There is no feed, no messaging, no
follower graph. If a rule here only makes sense for a social feed or a marketing site, it is not
part of this system.

## The ten rules

1. **No purple, no violet.** Primary is Electric Cobalt `#2447e0`.
2. **One accent.** Cobalt carries every action. Sunset orange is reserved (see rule 4); mint is
   reserved for reading progress. A screen does not introduce a fourth hue.
3. **Never hardcode** a colour, radius, spacing, shadow, duration or type size in a screen.
   Each platform mirrors `foundations.md` in exactly one file and everything else resolves from it.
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
what to do next and never blame the reader. Portuguese and English are written side by side in
one place per platform — no literal strings in a screen.

## When something is missing

**Ask. Do not invent.** No icon set, no cover art and no photography were ever supplied — see
`PROVENANCE.md` for the full list of gaps and what each platform substitutes today. Inventing an
asset hides the gap; naming it gets it filled.
