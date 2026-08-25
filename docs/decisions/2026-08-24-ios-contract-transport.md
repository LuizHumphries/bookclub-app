# iOS contract transport strategy

Date: 2026-08-24
Status: accepted for Ticket #00

## Decision

Keep the existing handwritten `APIClient` and `ClubService` transport for this
release. Do not integrate Swift OpenAPI Generator output into the
`Bookclub` Xcode target, and do not add generated sources to
`Bookclub.xcodeproj/project.pbxproj`. Keep `app-ios/ContractSpike/` as an
isolated, pinned measurement harness and revisit generation after the backend
publishes reusable component schemas or the generator gains complete nullable
schema support.

The committed transport contract is the artifact from the successful Staging
deployment `6054100477` at backend revision
`4726b2049ec22b2beb1b27157e144e47d3ed26ed`. That full SHA, rather than a
moving backend ref or an application branch, is the provenance authority.

## Evidence

The input was the 1,309,392-byte OpenAPI 3.1 snapshot with 47 paths, 58
operations, 416 object schemas, 369 nullable schemas, and zero reusable schemas
under `components.schemas`. “Object schemas” counts every object-shaped schema
node in the document; “nullable schemas” counts every schema with a `null`
variant. The isolated
package pins `swift-openapi-generator` 1.13.0,
`swift-openapi-runtime` 1.12.0, and `swift-openapi-urlsession` 1.3.1.

Using the already-resolved dependencies and a local Swift module cache:

| Measurement | Result |
|---|---|
| Generation (`types`, `client`) | 10.76 s |
| Generated source size | 3,953,736 bytes; 67,871 lines across `Client.swift` and `Types.swift` |
| Scoped operation methods | 13/13 present in generated `Client.swift` |
| Clean package build | Pass, 9.71 s |
| Two consecutive generations | Byte-identical (`shasum` comparison) |
| Generator diagnostics | 372 `Schema "null" is not supported` warnings |

The app-owned integration seams were measured against the committed sources as
part of the decision gate:

| Seam | Concrete measurement | Decision evidence |
|---|---|---|
| `AuthTokenStore` | 3 protocol requirements (`read`, `save`, `delete`); 2 production conformers and 2 test doubles | `APIClient` receives one injected `any AuthTokenStore`; `ClubContractService` reuses that client and no second credential store is introduced |
| `APIClientError` | 6 enum cases and 3 stable projections (`serverMessage`, `errorCode`, `isUnauthorized`) | HTTP `{code,message}` envelopes map by code, including unknown codes; product branches do not use the human-readable message |
| Generated `APIProtocol` | 0 generated protocol files integrated and 0 app-target references | Rejected with generation; tests use the injected `URLSession` plus `MockURLProtocol`, and `BookclubContractTests` directly exercises all 13 facade operations |

The warnings are contract-bearing, not cosmetic. The generator omits nullable
properties, including `shareUrl` in both `createClubInvitation` success
responses. No generated source contains `shareUrl`, and the generated enums
use synthesized `Codable` without an unknown-value case. The output therefore
cannot safely represent the pinned contract or the forward-compatible action
and status values required by the client. It did represent JSON request bodies,
`200`/`201` responses, empty `204` responses, and the scoped operation names,
but those successes do not overcome the nullable-field loss.

The first build attempt without the runtime-copied `openapi.json` failed with
the plugin's explicit “No OpenAPI document found” diagnostic. A build with both
the manually generated source directory and plugin output present also
reported duplicate producers. `run-spike.sh` handles those two harness details
by copying the ignored input and removing ignored generated sources before the
build; neither issue changes the generator decision.

The handwritten replacement was checked against this same snapshot. `ClubContractService`
reuses the existing `APIClient` and its injected `AuthTokenStore`; authenticated
requests therefore use the existing bearer middleware in `APIClient.perform`.
`APIClient.perform` decodes the standard `{code,message}` envelope and maps
`code` through `APIErrorCode(rawValue:)`, preserving unknown codes rather than
branching on the human-readable message. The generated `APIProtocol` was not
integrated: app-owned session injection plus `MockURLProtocol` provides the
test seam, and `BookclubContractTests` directly checks request encoding and
fixture decoding for all 13 scoped operations.

Contract refreshes publish an immutable revision directory before swapping the
`contracts/current` pointer. The swap uses BSD/macOS `mv -fh` or GNU `mv -fT`
so a destination symlink is never followed, then validates `readlink` and
rolls back if the new revision is not visible. A hard-link PID lock makes lock
ownership atomic; dead owners are reclaimed by rename after `kill -0` liveness
checking. `test-bookclub-api-sync.sh` exercises two different source
checksums, successful publication, staged failure preservation, and stale-lock
recovery.

## Consequences

- Existing handwritten request/response models remain the transport boundary;
  `ClubAction`, `MembershipAction`, invitation statuses, reading outcomes, and
  close reasons preserve unknown raw values. Later tickets must continue mapping
  stable error codes at the service boundary.
- The pinned contract, offline assertions, synchronization guard, and CI drift
  jobs remain mandatory. Rejecting generation does not relax contract checks.
- No generated code is committed or added to the app target, so the Ticket #01
  pre-existing iOS changes remain untouched.
- A future generator attempt must first prove nullable-field preservation,
  unknown-enum handling, bearer middleware, standard error mapping, and a
  clean-checkout build against this contract (or a deliberately upgraded
  contract) before adoption.
