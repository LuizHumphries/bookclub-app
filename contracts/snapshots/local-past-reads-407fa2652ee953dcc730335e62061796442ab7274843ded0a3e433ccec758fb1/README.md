# Bookclub API contract

bookclub-api-v1.openapi.json is the OpenAPI snapshot used by the native clients.
It includes the PageReaction and local authentication transport extensions, plus
the Past Reads ClubBook transport added in the backend development revision.
Unrelated backend additions remain intentionally out of this client snapshot.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Base source revision: `fe3b653d2e398c003ced8c6f82bb6aa5fafe6979`
- Source revision: committed backend OpenAPI at the base source revision
- Source ref: `/Users/lgfrota/Projects/Personal/bookclub-api/openapi/v1/openapi.json`
  at the base source revision, with the existing local authentication and
  PageReaction extensions preserved and only the Past Reads operations,
  ClubBook projections, and affected error catalog synchronized
- Deployment: none
- Synchronized at (UTC): 2026-09-17T14:02:00Z
- Snapshot SHA-256: `407fa2652ee953dcc730335e62061796442ab7274843ded0a3e433ccec758fb1`

This local snapshot records the client/backend Past Reads extension while
excluding unrelated backend additions. The historical committed snapshots
remain unchanged under `contracts/snapshots/`.

Run `./scripts/contracts/check-bookclub-api.sh` to validate the transport
contract without network access.
