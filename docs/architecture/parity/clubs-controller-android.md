# Clubs host and service ownership

The old ClubsControllers/ClubsController/ClubDraftsController/ClubLifecycleController/ClubsProjectionWriter and Host adapters are removed. Their responsibilities now live in source-paired Create/Settings/Detail/Vault hosts, typed ClubService concerns and canonical LibraryStore. SessionViewModel supplies native environments and transport composition, rather than owning Club feature drafts or summaries.

See [Clubs parity](clubs.md) and [SharedReading parity](shared-reading.md) for actual source pairs, public boundaries and native lifetime adapters. The previous controller-split receipts are historical, not current verification.
