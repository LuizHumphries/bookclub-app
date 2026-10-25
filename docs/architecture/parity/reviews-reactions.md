# Reviews, Reactions and preset avatars (2.5B, iOS first; Android ports in 2.5C)

Source of truth: current iOS (`app-ios/Bookclub/`). Transport: `contracts/snapshots/9ad8a775581e0adbca09dd8c41ef12df050114f2/` (API 2.5A).
Notes, user image uploads, photo/GIF reactions, crop and image caches are gone. No `NSPhotoLibraryUsageDescription` or `NSCameraUsageDescription` ever existed in this repo's plists/xcconfig/pbxproj; nothing to remove.

## Decisions

- A Review is at most 2,000 characters, one per UserBook, whole book. A migrated Review uses the server's `migratedTextLength` as its limit. Only Reviews can be shared anonymously (switch off by default).
- A Reaction is text plus at most one emoji (up to 200 characters), or a lone emoji: `{kind:text,text,emoji?}` / `{kind:emoji,emoji}`. No media.
- Errors: 409 `REVIEW_ALREADY_EXISTS` (reload and open the existing review), 410 `NOTES_REMOVED`, `PAGE_REACTION_TOO_LONG`.
- Avatars: `avatarPreset` is `book-01`..`book-24` or null (initials on a token colour derived from the id). `image` is always null on the wire. `PATCH /auth/account`, `POST /clubs`, `PATCH /clubs/{id}` take `avatarPreset`. Clubs: owner/admin only.

## Components (iOS names; Android uses the same names and folder slots)

| Component | iOS file | Props | testTags |
| --- | --- | --- | --- |
| `ReviewEditorSheet` | `Features/UserBook/Components/` | `copy`, `bookTitle`, `editing: APIUserBookAnnotation?`, `onSave(text, anonymous)`, `onEditExistingReview` | `review.composer.counter`, `review.composer.share-anonymously`, `review.composer.save`, `review.composer.edit-existing` |
| `PersonalBookReviewSection` | `Features/UserBook/Components/` | `entry`, `copy`, `UserBookModel` | `review.create`, `review.edit` |
| `PersonalBookDeleteReviewDialog` | `Features/UserBook/Components/` | confirmation dialog on the section | |
| `PageReactionComposerEmojiPicker` | `Features/Reactions/Composer/Components/` | `copy`, `selected`, `onSelect`, `onClear` (24-emoji palette) | `reaction.composer.emoji`, `reaction.composer.emoji.clear` |
| `PageReactionComposerToolButtons` | same folder | `copy`, `emoji`, `onOpenEmoji` | |
| Reaction composer text step | `PageReactionComposerComposeStep` | text field, 200 counter | `reaction.composer.text`, `reaction.composer.counter` |
| `BookclubAvatar` | `BookclubTheme.swift` | `name`, `id`, `preset?`, `size` (one component for preset or initials, everywhere) | |
| `AvatarPresetPicker` | `Core/Avatar/` | `copy`, `name`, `id`, `selected`, `isDisabled`, `onSelect(String?)` | `avatar-preset.picker`, `avatar-preset.<key>`, `avatar-preset.initials` |
| `AccountAvatarSheet` | `Features/Account/Components/` | `user`, save closure | `account.avatar.change` |
| `ClubAvatarPicker` | `Features/Clubs/Create/Components/` | `copy`, `clubName`, `clubID`, selection binding | |

Preset keys (also the asset names under `Assets.xcassets/Avatars/`): `book-01` ... `book-24` (`AvatarPreset.keys`). Art is placeholder until 2.5D; keys are stable.

## Copy keys (`BookclubCopy`, EN and PT-BR)

Review: `bookReviewSectionTitle`, `bookCreateReview`, `bookEditReviewShort`, `bookReviewTitle`, `bookNewReviewTitle`, `bookReviewLabel`, `bookReviewPlaceholder`, `bookReviewEdit`, `bookReviewSave`, `bookReviewDone`, `bookReviewExists`, `bookReviewsEmpty`, `bookDeleteReview`, `bookDeleteReviewTitle`, `bookDeleteReviewBody`, `bookReviewDeleted`, `bookReviewDeleteFailed`, `reviewShareAnonymouslyLabel`, `reviewShareAnonymouslyHelp`, `reviewCounterAccessibility`, `bookTextCounter`.
Reaction: `reactionsComposerTitle`, `reactionComposerEmojiLabel`, `reactionComposerEmojiSelectedLabel`, `reactionComposerEmojiClear`, `reactionComposerEmojiPickerTitle`, `reactionsEmojiContent`, `reactionsEmojiPlaceholder`, `reactionsAddEmoji`.
Avatar: `avatarLabel`, `clubAvatarLabel`, `avatarSheetTitle`, `avatarUseInitials`, `avatarPresetName`.

## Android port (2.5C)

The per-feature `parity` blocks stay authoritative for pairing. Remove the Note components listed as `android-only` (pending 2.5C) in `userbook.md`, `clubs.md`, `community-notes.md` and `reactions.md`, then pair the iOS-only entries marked "Android port pending (2.5C)". Copy parity is enforced by `fixtures/product/copy-catalog.json`; behavior by the `reading.review-editor`, `reading.page-reaction-composer` and `account.avatar-preset` scenarios.


Interim Android contract fixes shipped with 2.5B: the account profile no longer picks or uploads a photo (the contract accepts only `name` and `avatarPreset` on `PATCH /v1/auth/account`), and Remove photo sends `avatarPreset: null`. The club-image hydration tests were removed because `getClubImage` and `getUserImage` now always return 410; 2.5C deletes `ClubImageHydrator` and the remaining media code.

Android club create and settings no longer show the photo picker, and the club repository never sends `image` on create or update (the contract accepts only `avatarPreset`); 2.5C adds the preset picker.

The Android page-reaction composer hides the image and GIF pickers (`enableMediaPickers` defaults to false), so it can only submit text or emoji, matching the contract. 2.5C deletes the media code.

- Android interim (until 2.5C): the page reaction text limit is 200 code points (text plus emoji), matching the 2.5A contract; the text reaction projection keeps `emoji` and renders it after the text; Notes writing is hidden (the contract removed notes, 410 `NOTES_REMOVED`), so only Reviews can be written from the personal book screen.

- Android decodes `migratedTextLength` on annotations and uses `max(2000, migratedTextLength)` as the review editor limit, so editing a migrated review longer than 2,000 code points does not truncate it (iOS `characterLimit`).

What 2.5C still has to port: the preset avatar picker for account and clubs, Review-only copy and layout (remove the Note UI and the retired copy keys in `BookclubCopy+RetiredPendingAndroid.swift`), the iOS reaction composer layout, deleting `ClubImageHydrator` and the remaining media code, and the matching Maestro flows.
