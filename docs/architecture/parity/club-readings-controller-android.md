# Club reading ownership

The old ClubReadingsController/ClubReadingsHost bridge is removed. Detail SharedReading concerns, the route-local SharedReadingModel and ClubReadingWithdrawalCoordinator own their matching source responsibilities. Personal shelf writes use BookSearchService then LibraryStore.insert; no ProductUiState.library projection or LibraryHost bridge owns those writes.

See [Clubs parity](clubs.md) and [SharedReading parity](shared-reading.md) for actual source pairs, public boundaries and native lifetime adapters. The previous controller-split receipts are historical, not current verification.
