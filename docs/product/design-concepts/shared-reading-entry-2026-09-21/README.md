# Shared Reading entry and management concepts

> **VISUAL CONCEPTS** · Four standalone iOS concepts generated with the built-in
> `image_gen` tool. They document the proposed entry split for Shared Reading;
> they are illustrative references and are not screenshot-test goldens.

These concepts show the same selected-book card across the pending and linked
states, the existing participant-choice sheet, and the separate Owner/Admin
management route:

1. [Pending selected-book card](01-pending-card.png) — the current selected
   book remains the visual subject. A small in-hero “Choose your reading” hint
   helps a pending member discover the book-body action. The footer remains
   `4 books · View all club books` and is always the collection entry.
2. [Participant choice](02-reading-choice.png) — the existing native large
   participant sheet over the Club, with the current book context, an eligible
   current Reading import as the primary choice, and Start fresh as the
   secondary choice.
3. [Linked Owner/Admin entry](03-linked-owner.png) — the same card after the
   viewer is linked, with the hint removed and an outlined Manage shared
   reading entry outside the card. The entry is available to an eligible
   Owner/Admin regardless of that person’s own participation.
4. [Shared Reading management](04-reading-management.png) — the existing
   pushed Shared Reading route with round management for Owner/Admin and the
   existing read-only/history information.

The exact `SharedReadingSelectedBookCard` geometry in
`app-ios/Bookclub/ClubsView.swift`, the approved tokens in
`design-system/design-tokens.json`, and native component behavior are the
implementation authorities. Generated art and content examples may drift from
the source. The selected book’s cover is decorative, the book body is the
pending-or-linked entry, and the footer always opens the Club book collection;
there is no separate Shared Reading row inside the card. Members retain a
secondary read-only round-details entry in the Club overflow and never receive
Owner/Admin management controls.

The source working tree already contains related pending-selection, bilingual
copy, stale-response fencing, and Android parity work. Review and preserve
those changes before implementation. No runtime files or tests were changed
while this concept package was authored.

The reproducible image directions are in
[`image-generation-prompts.md`](image-generation-prompts.md), and the Luna
implementation handoff is in [`luna-max-prompt.md`](luna-max-prompt.md).
