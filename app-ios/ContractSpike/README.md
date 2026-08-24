# Swift OpenAPI generator spike

This package is an isolated measurement harness for the pinned Apple Swift
OpenAPI packages. It is not part of the Bookclub Xcode target and does not
change the app transport.

The input document is copied at runtime from the repository snapshot. Run:

    ./run-spike.sh

The harness uses these exact versions:

- swift-openapi-generator 1.13.0
- swift-openapi-runtime 1.12.0
- swift-openapi-urlsession 1.3.1

openapi.json and generated sources are ignored and removed by the harness; the
committed source of truth remains contracts/bookclub-api-v1.openapi.json.

## Recorded outcome

Against the pinned Staging snapshot, generation and a clean package build
completed, but the generator emitted 372 unsupported-null-schema warnings and
dropped nullable fields including `shareUrl`. Generated transport is therefore
deferred and is not part of the Bookclub Xcode target. Measurements and the
follow-up conditions are recorded in
`docs/decisions/2026-08-24-ios-contract-transport.md`.
