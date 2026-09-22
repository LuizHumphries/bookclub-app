# QA pack — 2026-09-22

This directory is a dated audit snapshot of the current Bookclub product. It
is evidence for follow-up work, not a release sign-off or a claim of complete
native coverage.

> Before applying any prompt, inspect the current `HEAD`, `git status`, and
> active work in the relevant source files. Some fixes may already be landed or
> in progress; avoid duplicating them. Prompt 9's source implementation is in
> `b4c9c4a`, and Prompt 15's is in `bc61504d`; native verification retakes for
> both remain pending.

No production credentials, bearer or invitation tokens, mailbox contents,
service-account material, or private fixtures are included. The captures use
synthetic data.

## Start here

- [`failures-and-prompts.md`](failures-and-prompts.md) maps reproduced failures,
  static findings, evidence issues, release gates, and all 20 prompts.
- [`luna-prompts.md`](luna-prompts.md) contains the 20 copy-ready Luna prompts.
- [`tested-steps.md`](tested-steps.md) records the tested native actions and
  observed outcomes.
- [`missing.md`](missing.md) lists locally unrun, bug-blocked, fixture-limited,
  and external paths.
- [`flow-audit.md`](flow-audit.md) contains the route/state audit and source
  findings.

## Ledgers and evidence

- [`ios-tour.md`](ios-tour.md) and [`android-tour.md`](android-tour.md) contain
  the finite native tours.
- [`ios-paths.md`](ios-paths.md) and [`android-paths.md`](android-paths.md) are
  the executable path ledgers.
- [`full-coverage.md`](full-coverage.md) reconciles every screen-matrix row.
- [`behavior-test-evidence.md`](behavior-test-evidence.md) maps the 122 behavior
  IDs to exact test nodes and separates missing, stale, and failed evidence.
- [`operation-accounting.md`](operation-accounting.md) accounts for the 113
  unique OpenAPI operations and their explicit success statuses.
- [`membership-readiness.md`](membership-readiness.md) and
  [`future-feature-prompts.md`](future-feature-prompts.md) track product
  decisions outside the current native coverage.

## Checkpoint

The audit inventories 53 screen-matrix IDs, 122 behavior IDs, and 113 OpenAPI
operations. Exact result-node mapping covers 80 iOS behavior rows and 13
Android rows; inventory rows are not runtime proof. The native tours cover a
finite subset of those rows and keep unrun, blocked, fixture-limited, and
external work separate from passes.

The key confirmed client findings are:

- iOS password-reset request failure has no visible failure projection (P1).
- Android Reactions treats a valid empty terminal page as a load error (P1).
- Android forbidden auth responses read the body on Main (P1); see
  [`android-auth-403-crash.log`](android-auth-403-crash.log).
- Android dirty Club Vault note dismissal leaves an inaccessible modal (P1).
- iOS Club confirmation copy/layout, Reactions hit target, auth-link recovery,
  and library error title remain P2 findings; Android nested Club Settings
  draft retention is a separate P2 finding.

The complete disposition, evidence scope, and prompt ownership are in
[`failures-and-prompts.md`](failures-and-prompts.md). No prompt other than the
Prompt 9 and Prompt 15 implementations noted above is marked as landed here.

## Verification limits

- iOS recorded 461 tests: 455 passed and six `ParityGoldenTests` cases failed
  with 43 assertions. The Debug golden rerun reproduced the same failures.
- Android's recorded unit baseline had 212 tests with zero failures; connected
  instrumentation had 10 of 12 passing because the test fixture omitted the
  past-review route. Preview validation had five mismatches of eight.
- Temporary localhost fixtures and adjacent API probes are synthetic evidence,
  not production authorization, durability, mailbox, storage, or release
  proof. The replacement-ID ReadingRecord reset boundary remains open.

## Portability and retention

Absolute `/Users/...` result-bundle paths, `/private/tmp/...` fixture paths,
localhost addresses, and local request logs are machine-local historical
references. Those files are not part of this pack and must be recaptured on the
machine performing a later verification. The pre-existing local planning file
`docs/plans/maestro-luna-implementation-prompt.md` is outside this pack and is
not a dependency of the QA records.

Only captures referenced by the ledgers or required to reproduce a finding are
retained. Superseded and unreferenced screenshots/hierarchy dumps were pruned;
the remaining PNG/XML pairs and bug logs are the canonical evidence for this
snapshot.
