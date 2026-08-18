# Bookclub app — mobile UI kit

Interactive 390x844 recreation, structured from the six example screens supplied by the user (login, signup, home, discover, library/my-shelf, clubs). Open `index.html`. Flow: **Login → Join the Club (signup) → 5-tab app.**

| File | Surface |
| --- | --- |
| `AppShell.jsx` | Phone frame, status bar, top bar (wordmark / centred title, bell with dot, compose, avatar), 5-tab bottom nav, section headers |
| `AuthScreens.jsx` | `LoginScreen` (brand tile, stacked field card, social buttons) and `SignupScreen` (label-over-value field card, gradient CTA) |
| `HomeScreen.jsx` | Your Current Read card, What's Trending rail with hype-count overlays, Friend Activity cards with nested quote/rating |
| `DiscoverScreen.jsx` | Search, emoji genre chips, New & Noteworthy rail with rating pills, numbered Hype List |
| `LibraryScreen.jsx` | My Shelf, continue-reading card, Read / Want to Read / DNF tabs, 2-col cover grid, dashed Add Book tile |
| `ClubsScreen.jsx` | Your Squads horizontal cards (active dot, avatar stack +N, unread thread badge), Trending Nooks with tag chips and Join / Preview |
| `AccountScreen.jsx` | Profile header, stats, reading goal, genres, settings toggles |
| `data.js` | `window.VSL_DATA` fixtures |

Working interactions: login/signup navigation, tab switching, shelf tab filtering, genre chip selection, Hype toggles, Join Nook → Joined, toasts.

**Deviation from the examples, on instruction:** the examples' purple/violet accents are replaced by the system's **Electric Cobalt** primary. Book covers use `BookCover`'s gradient placeholder — no cover art was supplied.
