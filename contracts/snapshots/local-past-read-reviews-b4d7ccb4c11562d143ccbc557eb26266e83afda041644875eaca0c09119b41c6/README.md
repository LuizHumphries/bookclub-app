# Bookclub API contract

bookclub-api-v1.openapi.json is the OpenAPI snapshot used by the native clients.
It includes the PageReaction and local authentication transport extensions, plus
the Past Reads ClubBook and personal-import review transports from the backend
development revision. Unrelated backend additions remain intentionally out of
this client snapshot.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Base source revision: `89c24fe0cd4f5c4dd8f16eac6a8af9cb55eead22`
- Source revision: committed backend OpenAPI at the base source revision
- Source ref: `/Users/lgfrota/Projects/Personal/bookclub-api/openapi/v1/openapi.json`
  at the base source revision, with the existing local authentication and
  PageReaction extensions preserved and only the Past Reads operations,
  ClubBook projections, imported-reading fields, and affected error catalog
  synchronized. The unrelated moderation evidence-media operation is excluded.
- Deployment: none
- Synchronized at (UTC): 2026-09-17T14:15:00Z
- Snapshot SHA-256: `b4d7ccb4c11562d143ccbc557eb26266e83afda041644875eaca0c09119b41c6`

This local snapshot records the client/backend Past Reads and personal import
review extension while excluding unrelated backend additions. The historical
committed snapshots remain unchanged under `contracts/snapshots/`.

Run `./scripts/contracts/check-bookclub-api.sh` to validate the transport
contract without network access.
