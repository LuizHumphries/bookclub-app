# Built-in image generation prompts: Shared Reading entry split

These are the final reproducible directions for the four accepted illustrative
concepts in this folder. They describe prompts sent to the built-in `image_gen`
tool and the refinements applied to the generated concepts. The images are
visual references only. Runtime geometry, copy meaning, navigation, state
handling, accessibility, and token values come from the current iOS source and
the approved design system.

## Shared visual bible

Generate each screen as one standalone portrait image at **1024 × 1536**. Show
the entire iPhone frame with even margins and a visible Dynamic Island. Keep the
same device frame, scale, top inset, bottom inset, and tab bar across all four
images. Do not crop into a board, collage, or multi-screen presentation.

Use Fraunces for titles and Plus Jakarta Sans for body text and controls. Keep
the Bookclub palette restrained: white cards around `#F8F9FA`, page/background
ink around `#191C1D`, and cobalt controls around `#2447E0`. Do not introduce
purple. Use native-looking iOS cards, sheets, navigation, buttons, and tab
bars. The five tabs are exactly **Home, Library, Clubs, Search, Account**.
Do not invent Explore, Discover, Profile, or other tabs. Do not add a sixth tab,
new stats, gating copy, or decorative product claims.

Use the same orange illustrated **The Memory Police / Yoko Ogawa** cover in the
right side of the selected-book card in concepts 01 and 03. The cover is large,
unframed, and fades into the card surface from the left and bottom. Keep its
crop and placement matched between those two images. The existing card’s
content and geometry are the reference; generated pixels must not be used to
measure spacing or invent component dimensions.

## 01 — `01-pending-card.png`

Create a light iOS Club detail screen for a Club named **Weekend Readers**.
Show the existing **Books** section and the selected-book card using the exact
current card structure: title **The Memory Police**, author **Yoko Ogawa**, and
**Deadline Oct 15, 2026**. Keep the card’s large editorial title, normal text
colors, 16pt vertical rhythm, right-side orange cover with a soft white fade,
and intrinsic height.

This is the exact pending-viewer state. Add only a small in-hero hint reading
**Choose your reading** (with the localized product equivalent in the actual
app) so the member can discover that tapping the book body opens the participant
choice. Do not turn the hint into a second action row or add a chevron.

At the bottom of the card, show the full-width collection footer as
**4 books · View all club books**. The footer has no chevron and remains a
collection action. Do not put Shared Reading navigation in the card. Continue
the Club page with the existing **Leaderboard** and **Members** sections; do
not add “unlock,” “join,” or other gating text. Keep the five-tab bar visible.

## 02 — `02-reading-choice.png`

Show a native large modal over the dimmed Weekend Readers Club detail. Preserve
the iOS navigation/sheet treatment and a close **X** in the header. Include the
selected book context with the same orange cover, title **The Memory Police**,
and author **Yoko Ogawa**.

The sheet title is **Choose your personal reading**. The supporting copy is
**Link a reading you already have, or start a new one for this round.** Make the
current eligible Reading import the primary full-width choice:

**Use my reading — 84 of 274 pages**

Show **Start fresh** as the secondary choice with the detail
**Start a new reading for this round.** Keep the existing other-cycle choices,
deadline notice, retry/error placement, and native scroll behavior when those
states apply. Do not add a Continue button or a second confirmation step.

The modal is the existing `SharedReadingParticipantSelectionSheet`; the image
should communicate that it is a focused choice sheet, not a new product flow.

## 03 — `03-linked-owner.png`

Show the same light Weekend Readers Club detail screen, same iPhone frame, same
tabs, same selected book, same title/author/deadline, and the same orange cover
crop and fade as concept 01. This is the linked state, so remove the small
Choose your reading hint.

Place one outlined **Manage shared reading** entry immediately outside and
below the selected-book card. It is a Club-page Owner/Admin management entry,
not a card footer and not a row inside the card. Keep the existing Leaderboard
and Members sections below it with no gating text and no invented stats. Keep
**4 books · View all club books** as the card’s bottom footer, with no chevron.

The management entry must remain discoverable for an eligible Owner/Admin even
when that person has no linked personal Reading yet or when there is no selected
round. Do not make the entry depend on the viewer’s own participation.

## 04 — `04-reading-management.png`

Show the native pushed **Shared Reading** page. Use the existing faint literary
backdrop, a native back affordance labeled **Weekend Readers**, and a plain
white management card. The card says **Reading now**, **The Memory Police**,
and **Deadline Oct 15, 2026**.

Show **Extend** and **Finalize** as equally weighted outlined controls. Put
**Open in library** below as a secondary action. Include the existing history
section with **Reading history**, **The Little Prince**, and **Finished Sep 1,
2026**. Keep the five-tab bar and the same typography/palette. Do not add
management affordances to the selected-book card, and do not imply that a
member can create, edit, start, extend, finalize, or cancel a round.

## Refinement rules

- Match the Dynamic Island, device frame, selected card, and orange cover
  artwork between concepts 01 and 03.
- Remove any invented Explore, Discover, Profile, or extra tabs.
- Remove invented gating or eligibility copy from the Club page.
- Keep the selected card’s footer a collection action in every state.
- Keep the participant sheet native and focused; there is no extra Continue
  action.
- Keep the management action outside the selected card and show it only for the
  server-authorized Owner/Admin capability.
- Treat generated art and sample content as illustrative; use source geometry
  and the token contract when implementing the app.
