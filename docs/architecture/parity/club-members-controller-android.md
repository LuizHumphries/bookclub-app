# Roster and ownership transfer

The old ClubMembersController/ClubMembersHost bridge is removed. ClubMembersView owns roster state and typed service callbacks; ClubOwnershipTransferCoordinator owns eligibility, confirmation, stable mutation identity and accepted-result convergence. ClubService member overlays fence older roster responses.

See [Clubs parity](clubs.md) and [SharedReading parity](shared-reading.md) for actual source pairs, public boundaries and native lifetime adapters. The previous controller-split receipts are historical, not current verification.
