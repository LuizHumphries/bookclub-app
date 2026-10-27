# Achievement medallions

These are the 39 illustrated `AchievementMedallion` masters for the backend badge
catalogue plus the client-ready `alpha_tester` special master. Each file name is
the persisted badge ID, so clients can resolve an asset without maintaining a
second identifier map.

Every master is a 1254 × 1254 RGBA PNG with a transparent area outside the round
medallion. The artwork contains no localized copy, numbers, logos, watermarks, or
platform UI; titles, criteria, progress, and locked state remain runtime content.

The current backend catalogue order is preserved below. `alpha_tester` is a
client-ready special asset and is not added to the server-shaped fixture until
the backend catalogue exposes that ID.

## Specials

- `alpha_tester.png`

## First events

- `first_reading_goal.png`

- `first_book_added.png`
- `first_club_created.png`
- `first_club_joined.png`
- `first_book_completed.png`
- `first_club_book_completed.png`
- `first_reaction.png`
- `first_annotation.png`

## Library milestones

- `library_books_2.png`
- `library_books_5.png`
- `library_books_10.png`
- `library_books_15.png`
- `library_books_25.png`
- `library_books_50.png`
- `library_books_100.png`
- `library_books_150.png`
- `library_books_200.png`
- `library_books_250.png`
- `library_books_500.png`
- `library_books_1000.png`

## Reading milestones

- `reading_books_2.png`
- `reading_books_5.png`
- `reading_books_10.png`
- `reading_books_15.png`
- `reading_books_25.png`
- `reading_books_50.png`
- `reading_books_100.png`
- `reading_books_150.png`
- `reading_books_200.png`
- `reading_books_250.png`
- `reading_books_500.png`
- `reading_books_1000.png`

## Reading duration

- `duration_under_1_day.png`
- `duration_under_2_days.png`
- `duration_under_7_days.png`
- `duration_under_30_days.png`
- `duration_over_100_through_200_days.png`
- `duration_over_200_through_365_days.png`
- `duration_over_365_days.png`

These are source masters for the implemented Badges destination. Platform-specific
catalog/resource emission copies each master byte-for-byte into the iOS asset catalog
and Android `drawable-nodpi`; the runtime supplies localized copy, locked-state treatment,
and safe placeholders for unknown definitions.
