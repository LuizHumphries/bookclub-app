# Reactions composer visual concepts

> **VISUAL CONCEPTS** · Eight standalone iOS-native screen concepts generated with the built-in `image_gen` tool. The images remain immutable visual references.

These concepts describe the accepted reaction flow for “The Invisible Life of Addie LaRue”: **Audience → Page or page range → Compose → Review and publish**. The selected generated images remain visual references; this accepted order governs runtime behavior.

The audience assumption in these visuals is **Everyone = the existing `all_clubs` meaning: all eligible joined clubs containing this book edition**, rather than public visibility. **Personalized** remains available while eligibility is unresolved or retryable, and is hidden only after a successful response establishes that no eligible ClubBook exists. The Personalized list shows all of the user’s clubs, with selection available only for clubs that contain the book; ineligible or restricted Clubs remain visible as unavailable context.

## Concepts

### [Personal book detail](01-personal-library.png)

Shows the reactions section in a private personal book without an Add reaction shortcut.

![Personal book detail visual concept](01-personal-library.png)

### [Reactions loading](02-reactions-loading.png)

Shows the initial grouped feed loading state with neutral skeleton rows.

![Reactions loading visual concept](02-reactions-loading.png)

### [Audience choice](03-audience.png)

Starts the modal with Only you, Everyone, and Personalized audience choices.

![Audience choice visual concept](03-audience.png)

### [Personalized clubs](04-personalized-clubs.png)

Lists every club while selecting only clubs that contain this book.

![Personalized clubs visual concept](04-personalized-clubs.png)

### [Free composer](05-compose.png)

Uses an empty Slack-like composer with image, GIF, emoji, and text tools, with no preset emotions.

![Free composer visual concept](05-compose.png)

### [Page or page range](06-page-range.png)

Captures page context with a range from pages 143 to 146.

![Page or page range visual concept](06-page-range.png)

### [Review and publish](07-review-publish.png)

Summarizes audience, pages, text, and a user-added GIF before publishing.

![Review and publish visual concept](07-review-publish.png)

### [Audience with no eligible clubs](08-audience-no-clubs.png)

Hides Personalized when no club contains the book and keeps Only you and Everyone available.

![Audience with no eligible clubs visual concept](08-audience-no-clubs.png)

## Implementation status (2026-09-16)

The native implementation follows the accepted **Audience → Page or page range → Compose → Review and publish** order. The personal-book detail and Club vault expose the artwork card as the entry to the typed Reactions page; the personal detail has no separate Add shortcut. The Reactions page owns Add reaction and opens a native modal with a back affordance, dismiss control, step indicator, and one full-width safe-area action footer.

The audience step starts with Only you and an empty draft. Everyone keeps the approved `all_clubs` meaning: every eligible joined Club containing this Book, never public visibility. Personalized shows the user's Club list, leaves ineligible Clubs visible but unavailable, and disappears only after a successful eligibility response establishes that no eligible ClubBook exists. An eligibility error remains retryable and does not silently become an empty list.

The pages step validates the immutable starting page and optional end page against the current Book bounds. The compose step is a blank Slack-like composer with text, a native emoji picker, PhotosPicker image selection, and a native GIF file importer. It sends actual supported image/GIF bytes, normalizes supported still images when needed, keeps decoded media at or below 1 MB, requires alt text, and accepts an optional caption. There is no external GIF catalog or preset emotion default. Review keeps audience, range, and content editable and publishes only from the final step.

The feed keeps legacy annotation reads and their Notes behavior while rendering PageReaction content independently as text, emoji, image, or GIF. Restriction flags and unknown content kinds fail closed. Managed media is loaded through authenticated, session-fenced transport. Failed saves retain the unchanged draft and mutation identity for an ambiguous connectivity retry; an edited retry is a new intent.

The concept images remain reference artifacts and do not claim pixel identity, runtime-test completion, or baseline approval. The local OpenAPI snapshot records the PageReaction extension from the backend working tree with no deployment claim; its provenance is maintained in [`contracts/README.md`](../../../../contracts/README.md).

The exact design bible, generation prompts, refinement prompts, and built-in mode attribution are preserved in [prompts.md](prompts.md). The source selection and original generated-image paths are preserved in [design-manifest.json](design-manifest.json).
