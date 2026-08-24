# Ticket #00 — contract publication, generation spike, and drift checks

Blocked by: a Staging deployment with an identified full SHA containing the
published contract (satisfied by deployment `6054100477` at
`4726b2049ec22b2beb1b27157e144e47d3ed26ed`)
Blocks: every other ticket
Type: contract and transport foundation

Decision status (2026-08-24): the contract and drift gates are accepted. The
Swift generator is deferred because its pinned spike emits unsupported-null
warnings and drops nullable fields including `shareUrl`; the handwritten
transport remains behind the existing service boundary. See
[`docs/decisions/2026-08-24-ios-contract-transport.md`](../../decisions/2026-08-24-ios-contract-transport.md).

## Required outcome

The app repository contains the exact backend OpenAPI artifact, records where it came from, can reproduce or verify its Swift transport, and fails CI when either generated code or the upstream contract drifts.

Do not implement a product screen in this ticket.

## Stop conditions

Stop without editing iOS transport code if any condition below is true:

- the Staging deployment cannot be identified by a full revision SHA, or its
  deployed revision does not contain the published contract;
- `createClubInvitation` does not declare required `invitation`, `token`, and nullable `shareUrl` fields for both `200` and `201`;
- `acceptClubInvitation` does not return a Club projection for both `200` and `201`;
- the person executing this ticket cannot identify the exact backend commit represented by the copied JSON.

The deployment represented by this execution is GitHub deployment `6054100477`
in environment `Production – bookclub-api-staging`, state `success`, at
`4726b2049ec22b2beb1b27157e144e47d3ed26ed`. The backend `main` branch remains
five commits behind that deployed revision; record that as provenance drift and
do not substitute the older branch's contract.

## Files to create or update

- `contracts/bookclub-api-v1.openapi.json`
- `contracts/README.md`
- `CONTEXT.md`
- `scripts/contracts/sync-bookclub-api.sh`
- `scripts/contracts/check-bookclub-api.sh`
- `.github/workflows/api-contract.yml`
- the measured generator-spike files under `app-ios/` chosen in step 5
- `app-ios/Bookclub.xcodeproj/project.pbxproj` only if the spike is integrated into the app target
- a decision record under `docs/decisions/` stating the accepted transport strategy

Do not modify the source OpenAPI JSON by hand.

## Contract facts that must be asserted

The snapshot must contain these operation IDs:

```text
createClubInvitation
listClubInvitations
acceptClubInvitation
revokeClubInvitation
closeClub
reopenClub
previewClubOwnershipTransfer
transferClubOwnership
leaveClub
archiveClubBook
unarchiveClubBook
deleteClubBook
withdrawClubReading
```

It must also expose these exact raw action values:

```text
Club: edit_club, delete_club, close_club, reopen_club
Membership: block, unblock, remove, promote, demote, transfer_ownership, leave_club
```

Invitation statuses must include:

```text
open, accepted, revoked, capacity_rejected, creator_blocked, expired
```

## Execution protocol

Perform one numbered step at a time. After each step, inspect `git diff --check`. Do not continue through a failed assertion.

### 1. Establish a clean source revision

1. Verify the Staging deployment ID, environment, state, and full commit SHA.
2. In the read-only backend checkout, resolve that exact full SHA and record it.
3. Verify the backend worktree is clean. A dirty backend file is not a publishable contract source.
4. Run the backend's OpenAPI generation/check command documented by that repository. Do not copy a locally hand-edited artifact.
5. Confirm that the generated JSON contains `shareUrl` and the operation IDs listed above.

### 2. Pin the artifact in the app repository

1. Copy `openapi/v1/openapi.json` byte-for-byte to `contracts/bookclub-api-v1.openapi.json`.
2. In `contracts/README.md`, record:
   - backend repository name;
   - full source commit SHA;
   - source path;
   - UTC synchronization time;
   - SHA-256 of the copied file;
   - the command used to refresh it.
3. Run `cmp` between source and destination when the sibling checkout is available.
4. Run `jq -e . contracts/bookclub-api-v1.openapi.json`.
5. Assert the operation IDs and action enums from this ticket with `jq`; a plain text search is not enough.
6. Synchronize `CONTEXT.md` from backend `docs/apps/CONTEXT.md`. Review the diff, especially client-action links, `shareUrl`, `acceptClubInvitation`, ClubBook shared data, and account/club image fields.

### 3. Add deterministic local checks

`scripts/contracts/check-bookclub-api.sh` must:

1. use `set -euo pipefail`;
2. validate JSON syntax;
3. assert OpenAPI version `3.1.x`;
4. assert all required operation IDs exactly once;
5. assert the action/status enums above;
6. assert `shareUrl` is present, required, and nullable in `200` and `201` invitation-issue responses;
7. assert each action/status enum at its operation/path/status/property schema and run the negative probes in `scripts/contracts/test-bookclub-api.sh`;
7. run the selected Swift generation command, if generation is adopted;
8. fail if tracked generated output differs after regeneration;
9. print no contract-bearing URL with credentials and no token value.

The check script must use only the committed snapshot. It must be deterministic and must work without network access.

### 4. Add a safe synchronization script

`scripts/contracts/sync-bookclub-api.sh` must support one explicit source revision and must never fetch an unspecified moving artifact silently.

Preferred inputs, in order:

1. a sibling backend checkout plus an explicit commit assertion;
2. a GitHub repository/ref plus a read-only credential supplied through the environment.

The script must write the JSON and metadata together. If either update fails, leave the previous pair intact. It must not accept or print bearer tokens, documentation passwords, invitation tokens, or authentication tokens.

### 5. Run the Swift OpenAPI Generator spike

Use the official Apple packages and pin the planning-time known versions for a reproducible spike:

```text
swift-openapi-generator 1.13.0
swift-openapi-runtime 1.12.0
swift-openapi-urlsession 1.3.1
```

If execution happens after these versions, do not float to newer versions in the same ticket. Upgrade separately after the spike is understood.

The generator config starts as:

```yaml
generate:
  - types
  - client
accessModifier: internal
namingStrategy: idiomatic
```

Measure all of the following against the committed 1.2+ MB contract:

- generation time;
- clean build time;
- generated source size;
- warnings and unsupported schema features;
- names and call sites for the thirteen operations listed above;
- handling of `200` versus `201` replay responses;
- handling of empty `204` responses;
- handling of a JSON body on `DELETE`;
- nullable `shareUrl` URI decoding;
- unknown enum behavior;
- bearer middleware integration with `AuthTokenStore`;
- mapping the standard error envelope into `APIClientError` without branching on `message`;
- testability through generated `APIProtocol` or an app-owned protocol.

The OpenAPI has 416 object schemas and 369 nullable schemas, with zero
`components.schemas`; these are measured schema-node counts, not estimates of
generated Swift types. Inspect actual generated names; do not assume they are
maintainable.

### 6. Apply the generator decision gate

Adopt generated client code only if all conditions are true:

- it builds from a clean checkout;
- all scoped operations generate without unsupported-feature warnings;
- `200`/`201`/`204` and `DELETE` bodies are representable without raw manual requests;
- bearer authentication and the error envelope can be centralized in middleware/adapters;
- generated names can be hidden behind `ClubService` mapping;
- regeneration is deterministic in CI.

If accepted:

1. Keep generated transport types behind `ClubService` or `ClubAPIProviding`.
2. Do not expose generated types to SwiftUI or `LibraryStore` presentation models.
3. Share the existing `AuthTokenStore`; do not create a second credential store.
4. Keep sign-in token-header capture on the existing transport until response middleware is verified.
5. Migrate only the club operations needed by these tickets first. Do not rewrite authentication, library, and search in this ticket.
6. Prefer build-time generation so generated sources are not committed, but only if the plugin can consume the root contract without duplicating it. A tracked symlink is acceptable only after a clean-checkout build proves the Xcode plugin sandbox follows it.

If rejected:

1. Keep the handwritten `APIClient` for this release.
2. Record exact evidence in `docs/decisions/`; “output looked bad” is insufficient.
3. Add fixture-decoding and request-encoding tests for every scoped operation.
4. Keep deterministic contract assertions and upstream drift CI. Rejecting the generator does not permit contract drift.
5. Create a backend follow-up to introduce reusable component schemas if unreadable inline names were the blocker.

### 7. Add typed domain action values

Whether transport is generated or handwritten, map raw actions at the service boundary into forward-compatible domain values. Unknown raw values must survive as `.unknown(String)` or remain accessible as raw strings. Never make a new action value fail decoding of the whole Club or Membership.

Views ask domain helpers such as `club.can(.close)` or `membership.can(.leave)`. Views do not scatter string literals such as `"close_club"`.

### 8. Add CI in two layers

The pull-request job is deterministic and network-independent:

- validate the committed contract;
- regenerate if applicable;
- fail on generated diff;
- run the iOS `build-for-testing` command.

The upstream-drift job is scheduled and manually dispatchable:

- fetch backend `main` at a resolved full commit SHA;
- compare its OpenAPI SHA-256 with `contracts/README.md` and the committed file;
- fail with the upstream commit SHA and a human-readable sync command when different.

The backend repository appears to require authenticated GitHub access. CI cannot detect cross-repository drift without authority. Use a fine-grained, contents-read-only GitHub token or GitHub App installation scoped to the backend repository, stored as an Actions secret such as `BOOKCLUB_API_READ_TOKEN`. If the owner will not provide that read credential, mark upstream drift automation blocked; do not embed a token, signed download URL, or personal credential in YAML.

## Tests

- Script test: corrupted JSON fails.
- Script test: removing `shareUrl` fails.
- Script test: changing `close_club` to `close` fails.
- Script test: a no-op sync produces no git diff.
- Generator test: two consecutive generations produce identical results.
- iOS test: generated or handwritten adapter encodes one representative POST, DELETE-with-body, and empty 204 response.
- Build from `app-ios/`:

```sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build

xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build-for-testing
```

## Do not

- Do not copy the old backend `main` contract merely because it is published.
- Do not edit generated JSON to add `shareUrl`.
- Do not generate from the protected runtime documentation endpoint.
- Do not expose generated types directly to views.
- Do not migrate the whole app transport during this spike.
- Do not add a CI secret value to source, logs, fixtures, or command output.
- Do not claim upstream drift is automatic when CI has no read access to the private backend repository.

## Acceptance criteria

- `contracts/bookclub-api-v1.openapi.json` is byte-identical to a named backend revision.
- `contracts/README.md` proves its provenance and checksum.
- `CONTEXT.md` describes the same revision.
- The local check runs without network access.
- The generation decision is recorded with measurements.
- If generation is adopted, the app clean-builds from the committed contract and generated types are behind a facade.
- Pull-request CI catches stale generated output.
- Scheduled CI catches a changed upstream contract or explicitly reports the missing read credential as the only blocker.
