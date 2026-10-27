# Club book ownership

The old ClubBooksController/ClubPastReadController/ClubBookPickerFence/ClubBooksHost are removed. ClubBookPickerView owns its local Search/Add concerns and request gate. ClubBookManagementCoordinator owns mutation/reconciliation identity; typed ClubService book methods and LibraryStore own accepted detail/shelf projections.

See [Clubs parity](clubs.md) and [SharedReading parity](shared-reading.md) for actual source pairs, public boundaries and native lifetime adapters. The previous controller-split receipts are historical, not current verification.
