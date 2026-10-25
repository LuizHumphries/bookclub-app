# Loading-state audit

Reviewed against the current iOS authority and Android mirror on 2026-09-16. iOS remains the product authority.
The initial placeholder represents the structure of the content still being fetched. A completed
load, including an empty collection, does not become an initial skeleton again during refresh.
Available rows stay visible when another domain is still loading or a refresh fails.

| Surface | Initial presentation | Refresh / completion |
| --- | --- | --- |
| Home | Four stat cells, large section headings, 116pt reading cover, title/author, progress dial, Club identity and book row. | Keep available books and Clubs visible; no placeholder over an existing projection. |
| Badges | Header/back action, localized title/subtitle, compact 72pt/dp coin slots, and a noninteractive skeleton description while the session-owned `getBadges` request is unresolved. | A successful empty catalogue uses the honest empty state; a nonempty catalogue remains visible during refresh and a failed refresh shows inline retry without discarding the last items or selection. A failure/session-loss response never becomes zero earned. |
| Library grid | Filter slots; two equal columns with 12pt/dp gaps and card/cover insets; identical 2:3 remote, fallback, and skeleton cover slots; two title lines, one author line, and an 18pt/dp base footer uniformly scaled for accessibility with an 8pt/dp progress track. | Preserve the chosen layout and existing books, including when refresh fails. Book state and source-image dimensions never change geometry. |
| Library list | Same filters, one divided card with 56pt/dp covers, title/author, the shared status-slot resolver, and navigation slots. | Switching view mode while initially loading changes the placeholder too. |
| Clubs | Individual cards with a 56pt cover, Club name, member count, and current-book line. | Keep existing Club cards while refreshing. |
| Club detail | Club mark, identity, four stat cells, Books area, leaderboard and member rows. | Refresh leaves the current Club projection readable. |
| Shared book in Club detail | Compact title/author/timing block, right-side blended artwork area, divided collection footer. | Keep the selected round or poll while refreshing; show a recoverable error if no projection exists. |
| Book search | 56pt cover, title/author/metadata, detail target, trailing add control. | Keep results during subsequent requests; pagination has its own spinner. |
| Author books drawer | Reuse the book-search rows while the selected-author request is unresolved. | Keep exact structured-author matches visible during pagination; unrelated loose search hits never replace them. |
| Club book picker | 56pt cover, title/author, leading add control; no search-detail target. | Keep existing results during another search or an add operation. |
| Club vault | 116pt book cover, title/author, verdict block, member avatars/reading metadata and notes. | A known book header stays visible while shared data loads. Do not present an unrated verdict before the response. Preserve valid entries after a refresh error. |
| Invitations | One divided card with status badge, created/expiry lines and action slot per invitation. | Keep rows during refresh and place revoke progress in the affected row. |
| Personal book | 136pt cover, title/author/metadata, progress dial, rating targets and notes/input. | Show this only while the initial Library projection is unresolved; missing data resolves to the existing error. Back stays available. |
| Reactions | Preserve the book/Club header, scope controls, Add reaction action, and the grouped-feed geometry while the initial legacy annotation and PageReaction requests resolve. Use skeleton rows for both projections, including restricted/empty-content slots; a cancelled request returns to the last valid state. | Refresh keeps the last valid mixed feed visible. A failed owner or Club feed shows an inline retry without clearing rows; audience eligibility has a separate loading/error/retry state, and Personalized is hidden only after a successful empty response. Composer media shows a loading slot while normalization/import runs, disables Continue/Publish until the current selection settles, and keeps visible errors for unsupported or oversized files. |
| Shared Reading detail | Status, large book-title block, deadline and manager-control slots when applicable. | Keep rounds and resolved empty state during refresh; do not flash setup/empty content before the first response. |
| Ownership transfer | iOS enters with its candidate projection already available. Android cold entry reserves candidate avatars, names, role/state and selection controls under the actual headings. | Candidate preview and transfer keep the candidate list; Android cold-load failure exposes retry rather than an endless skeleton. |

Sizes above are iOS points; Android uses the mirrored dimensions in dp and its 48dp control targets.
Both text placeholder primitives use the corresponding type token and accessibility scale.
Skeletons have no actionable controls and expose one localized loading description per group.

The iOS shimmer is a subtle highlight masked to the placeholder bounds. It stops under Reduce
Motion and does not wash out the base shapes or paint outside them. Android uses static placeholders.
The book-cover component reserves its 2:3 slot before resolving an image. Remote art aspect-fills
and crops inside it, so loading, success, failure, and source-image aspect ratio never change a
row or grid card's geometry. Artwork stays in a bounded in-memory cache keyed by image identity, so
returning to a previously visited surface can render the completed image in its first composition;
a changed URL never reuses the preceding image. Local profile identity combines its file path with
the server image reference, so re-entry stays cached while a changed reference rereads the replaced
file even when its local path stays the same.
A missing image in the blended selected-book background does not repeat its title.

Launch/session restoration and auth-link confirmation retain progress indicators because they are
operations with their own visible context. Account updates, saves, invitations, membership/lifecycle
commands, selection confirmation, and pagination likewise keep scoped progress in their existing
control or notice. They do not replace the current page with a skeleton. Forms whose fields and
values are already available need no initial placeholder.

Twelve paired loading fixtures cover the layouts above, including Library list in dark mode and
search at accessibility text size. The production placeholder components are shared by the iOS views and the matching Android
`*LoadingPreview` composables. The initial
retry / later-refresh boundary is covered by
`testInitialLoadingRetryDoesNotReplaceAResolvedEmptyLibraryDuringLaterRefreshes`.

Personal-book notes may be absent from the library summary. Opening the book loads
`getUserBook`, shows localized note-loading feedback, and disables edits until detail
succeeds. Failure exposes retry. An unchanged summary preserves loaded notes; a
changed summary requires fresh detail before replacing the note array.

## Reading perks (iOS Phase 2.12; Android pending 2.13)

Stats/story first loads use labeled skeletons; transient failures keep the last same-session
snapshot with inline retry. A selected different year never displays the previous year's content.
Unknown/false effective flags hide entries and close unavailable routes without upsell. Unlocked
years load independently and remain reachable after lapse. Import shows upload/poll/row-action
busy states independently, keeps same-job rows on failed paging, clears rows on a different job,
and retries failed canonical Library refresh from progress without re-uploading. Polling stops
when hidden/backgrounded; session loss fences and clears all private state.
