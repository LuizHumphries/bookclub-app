# Invitation ownership

The old InvitationsController/InvitationsHost and ViewModel token queues are removed. App/Links/AppLinkCoordinator owns the single incoming intent, stable mutation identity and authentication handoff. EnterClubView and the source-paired invitation coordinators own the matching local presentation and create/list/revoke flow.

See [Clubs parity](clubs.md) and [SharedReading parity](shared-reading.md) for actual source pairs, public boundaries and native lifetime adapters. The previous controller-split receipts are historical, not current verification.
