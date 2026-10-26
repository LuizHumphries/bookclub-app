# Clubs Android host migration

The historical whole-app Clubs controller/projection and global-sheet split is retired. Current source pairing, host inputs, state ownership, native adapters and verification boundaries are in [clubs.md](clubs.md). Android mirrors the iOS direct host names and component folders; `LibraryStore` owns canonical books/Club summaries and typed `ClubService` owns detail snapshots and command overlays. Detail, Vault, create, roster, settings and invitation drafts/presentations stay with their matching feature hosts. No historical `Screen` suffix, loading placeholder or global ProductSheet architecture is accepted as a native exception.

The earlier verbatim-split verification described the old implementation and is not proof of this migration. Current whole-app/native evidence is recorded by the integration gate.
