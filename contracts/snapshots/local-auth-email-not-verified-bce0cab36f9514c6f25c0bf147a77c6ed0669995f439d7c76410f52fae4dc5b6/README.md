# Bookclub API contract

bookclub-api-v1.openapi.json is the OpenAPI snapshot used by the native clients.
It includes the PageReaction transport extension from the backend working tree;
unrelated backend additions remain intentionally out of this client snapshot.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Base source revision: `5d38ecf84d5562ec2e67ccce0b1daba83774b5cc`
- Source revision: working tree (no commit claim)
- Source ref: `/Users/lgfrota/Projects/Personal/bookclub-api/openapi/v1/openapi.json`,
  with only the PageReaction operations, PageReaction safety target, and the
  existing local authentication extension synchronized
- Deployment: none
- Synchronized at (UTC): 2026-09-17T01:34:11Z
- Snapshot SHA-256: `4ee5ccdf3ad26719efa169e014774844ab554dcf9f20fc3ea35f96fdbf238118`

This local snapshot records the client/backend contract extension before a
backend commit is available. The historical committed snapshots remain
unchanged under `contracts/snapshots/`.

Run `./scripts/contracts/check-bookclub-api.sh` to validate the transport
contract without network access.
