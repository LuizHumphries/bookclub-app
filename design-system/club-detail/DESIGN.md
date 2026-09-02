# Club detail: mode-aware Books

This scoped design contract records the Shared Reading redesign for Club detail. The current
SwiftUI implementation in `app-ios/Bookclub/ClubsView.swift` remains the product and rendering
authority. This file guides native ports and future design generation; it does not override iOS.

## Direction

The visual archetype is **soft structuralism with an editorial split**. The page keeps Bookclub's
quiet, rounded, tactile system, but the selected shared book receives a stronger magazine-like
composition: information block on the left, cover art entering from the right, and one functional
footer spanning the card. It should feel like the Club has made a decision, not like the app has
added another feature module.

The Books section is the only home for this state. “Shared Reading” is domain logic and route
detail, never a second heading or sibling section on Club detail.

## Free Choice collection content

When `readingMode` is `free_choice`, render the established `ClubBooks`/`ClubBooksSection`
implementation exactly as it exists:

- zero books: composed empty card;
- one book: full current book row;
- two or more: cover deck and native all-books drawer.

Preserve its copy, geometry, cover fan, row controls, and motion. Both reading modes share the
larger section headings and the new collection-menu entry points described below; the drawer also
handles empty and single-book collections reached from those menus.

## Shared Reading hierarchy

Resolve state in this order:

1. Active round.
2. Scheduled round.
3. Unknown live round, readable but mutation-safe.
4. Open next-book poll.
5. Owner/Admin selection controls.
6. Member waiting state.
7. Loading or unavailable state.

An open poll may coexist below an active/scheduled selection because it concerns the following
book. The selected round remains the primary card.

## Selected-book card

Use one full-width accent-backed card. Select the stable content accent from the book title; use
its paired ink for every foreground that sits directly on the accent field.

The main field has an editorial split:

- Left: Active book or Up next badge, book title, author, and one deadline/start fact.
- Right: the largest approved Club-detail cover. Let it approach the trailing edge and blend its
  leading side into the accent field with a short horizontal fade. Do not place it in another
  card, add a decorative frame, or make it a tiny thumbnail.
- Body interaction: opens the detailed Shared Reading route for schedule, participation, lifecycle,
  and history.
- Footer: a divider, localized Club-book count on the left, and View all club books with a native
  upward affordance on the right. The entire footer opens the unchanged Club-book drawer.

At accessibility text sizes, release the fixed hero height, keep the text first, and use the medium
cover. Titles and facts wrap; nothing clips or becomes horizontal-scroll content.

## Section headers and collection access

Books, Leaderboard, Members, and reading history use 28/34 Fraunces headline type with header
semantics. The Books heading has a trailing circular ellipsis menu. Its View all club books action
and the same first item in the Club's top overflow menu open the existing drawer for any collection
size, including empty and single-book collections. Read-only Club states retain this navigation.
The existing Free Choice empty/single/deck content and its row actions remain intact.

## No-selection manager state

Use an inset paper tray: 32pt outer radius, 4pt rim, and a 28pt inner surface. The prompt uses
Fraunces headline type above three generously spaced, full-width action rows. Each row has a light
outline glyph in a tinted circle, its action and short explanation, and a separate trailing arrow
island. Minimum row height is 88pt and grows with text.

The order is Choose manually (cobalt), Pick randomly (amber), Start poll (moss). These are distinct
entry points, not three competing call-to-action pills. Both book choices need an eligible book;
polling needs at least two. Eligible means available and absent from every retained round.

## Manual choice and reading pace

The manual sheet contains book-cover cards and a single-choice indicator. Tapping one book advances
to the reading-pace step. No random action, random result, scheduling field, or poll configuration
appears in the manual picker itself.

The next step recaps that one book, chooses start now/future, and offers three illustrated duration
cards: 14, 30, or 60 days. Large numerals, a decorative calendar rhythm, descriptive pace copy, and
radio indicators replace the old badge-shaped presets. A custom stepper retains the 1–365-day
range. At accessibility sizes, duration cards stack vertically. One fixed bottom action confirms
the round. Failed submissions preserve the choice, schedule, and duration for retry.

## Random draw

Pick randomly opens a native animated modal. It freezes the displayed candidate pool and chooses a
local random winner before motion starts. After a 420ms presentation settle, the covers travel
horizontally for 4.8 seconds with `cubic-bezier(.76,0,.18,1)`: slow, fast, slow, stopped. Four complete
passes plus the winner's slot guarantee that the centered cover and announced winner agree.

On landing, the chosen cover grows from 92% to 100%, neighbors fade to 18%, and a 600ms burst of
small cobalt/amber confetti accompanies “Hooray! We have a book.” Use this book advances to the same
reading-pace step as manual choice. There is no request until the final round confirmation.

A sole candidate reveals without a carousel pass. Reduce Motion/system animation disablement
reveals the final book immediately without travel or confetti. Dismissal cancels pending motion.

## Poll state

Poll setup is a preview, not a multi-select ballot. Show the first four distinct eligible ClubBooks
in collection order, or all when fewer than four exist. This mirrors the versioned 2–4-option API
limit. Only those visible books are submitted by the single Open voting footer action. There are
no checkboxes, method switches, random choices, or timing fields. Closing makes no request.

The live ballot shows book covers, per-option vote counts, and radio indicators. One viewer has one
vote; choosing another book replaces it while the poll is open. Selecting the existing vote does
not send another command. The selected row also says Your vote, so color never carries the state.

Owner/Admin management lives in the ballot's ellipsis: Choose manually and Cancel poll. No large
manual/random action stack competes with voting. A direct confirmed round still closes the poll
atomically through the server. The poll remains advisory; the client does not choose its winner.

## Member waiting state

Use one low-density card with a primary-tint circular hourglass, “Next book still not selected,”
and one explanatory sentence. The hourglass performs the shared `waiting` half-turn loop. Under
Reduce Motion or disabled system animation, it remains static without losing meaning.

Do not add countdown numbers: the API provides no selection deadline. Do not invent empty-state
illustrations, celebratory gradients, or extra calls to action for Members.

## System language

- Colors: semantic surfaces plus the existing stable content accents. The Hype gradient is not used.
- Type: Fraunces headline for the selected title and state prompts; Plus Jakarta Sans for facts,
  counts, and controls.
- Geometry: existing card, input-row, cover, and pill tokens only.
- Elevation: normal card elevation; selection is expressed through accent field, not stronger shadow.
- Motion: native modal presentation, press response, the waiting token, and the bounded random draw/reveal.
- Native presentation: SwiftUI sheets and NavigationStack on iOS; Material bottom sheet/dialog and
  native back behavior on Android.

## Anti-patterns

- A separate Shared Reading heading or generic “open Shared Reading” summary card.
- Any modification to the Free Choice book renderer.
- A selected cover floating as an unrelated thumbnail beside a generic settings card.
- Badge-like duration presets, stacked competing CTA pills, or random actions inside manual choice.
- Multi-select poll setup or a live ballot that can retain more than one vote per reader.
- Poll percentages/progress bars, fake countdowns, or a winner chosen automatically by the client.
- Manager controls shown to Members, or mutation controls inferred from a role label without active
  membership and Club-state checks.
- Motion that survives Reduce Motion/system animation disablement.
