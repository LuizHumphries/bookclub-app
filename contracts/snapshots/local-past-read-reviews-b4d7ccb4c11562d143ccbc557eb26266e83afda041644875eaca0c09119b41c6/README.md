# Bookclub API contract

bookclub-api-v1.openapi.json is the OpenAPI snapshot used by the native clients.
It includes the PageReaction and local authentication transport extensions, plus
the Past Reads ClubBook and personal-import review transports from the backend
development revision. Unrelated backend additions remain intentionally out of
this client snapshot.

## Provenance

- Backend repository: LuizHumphries/bookclub-api
- Base source revision: `89c24fe0cd4f5c4dd8f16eac6a8af9cb55eead22`
- First-engagement badge additions: `838d29f2886262fe49db9540f35bd760b907d29d`
- Source revision: committed backend OpenAPI at the base source revision, with
  the first-engagement badge ID additions from the listed revision applied
- Source ref: `/Users/lgfrota/Projects/Personal/bookclub-api/openapi/v1/openapi.json`
  at the base source revision, with the existing local authentication and
  PageReaction extensions preserved and only the Past Reads operations,
  ClubBook projections, imported-reading fields, and affected error catalog
  synchronized. The unrelated moderation evidence-media operation is excluded.
- Deployment: none
- Synchronized at (UTC): 2026-09-17T14:15:00Z
- Snapshot SHA-256: `c3869d7c0a1e45e34359b201ef86b8ecc6eb7b6cd383823977eb41807ec9da84`

This local snapshot records the client/backend Past Reads, personal import review,
and first-engagement badge ID extensions while excluding unrelated backend additions.
The backend revision also contains the alpha-test `special` family response shape;
the client continues to treat that artwork as a client-ready special asset rather
than expanding the server-shaped fixture in this change. The historical
committed snapshots remain unchanged under `contracts/snapshots/`.

Run `./scripts/contracts/check-bookclub-api.sh` to validate the transport
contract without network access.
