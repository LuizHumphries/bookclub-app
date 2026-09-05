# Applied Astra efficiency changes

Completed 2026-09-05 following the audit and the request to revamp inherited Rebolt skills for independent use.

## Global configuration and coordination

- Enabled `[features] context_management.experimental_mode = true` in `/Users/lgfrota/.codex/config.toml`. Preserved `gpt-6-astra` and high reasoning.
- Added `/Users/lgfrota/.codex/AGENTS.md`: Astra owns scope, integration, and final judgment; Luna handles bounded independent work when delegation saves effort. Worker packets are self-contained, with explicit model selection and no full-history fork by default.
- Removed unnecessary fixed fan-out, repeated validation, and stopping gates from selected owned review, diagnosis, implementation, interface, and QA workflows.

## Reusable skills

Converted all **24 global skill symlinks** into independent directories. Hash verification confirms all **157 original source files** in the old Rebolt checkout are unchanged.

- Added `product-copy`, using the current product's vocabulary, localization, and voice. `$copywriting` remains an explicit compatibility entry.
- Generalized the specialist `$review-pr` toolkit: contextual architecture, error, test, import, and data checks; optional inspection helpers; severity based on impact. Routine reviews use `code-review`. The legacy description-scoring helper remains advisory, never a review gate.
- Rewrote CI-script, Sentry, and Segment guidance to discover the target repository's workflows, organization, wrappers, and contracts.
- Retained useful Inngest, Telnyx, Vitest, and other technical guidance. Quoted inherited description values to correct invalid YAML where needed.
- Made `think` and specialist/compatibility entries explicit-only with Codex invocation policies. Disabled duplicate global `grill-me` and `vercel-react-best-practices` copies; maintained personal entries remain available.
- Removed the temporary Rebolt-specific wrapper skills created earlier in the fix.

## Context loading and Bookclub guidance

The frontend design entry is now **218 whitespace-delimited words**, down from **12,853**. Detailed guidance remains in task-specific references. This is a file-size measurement, not a token or billing estimate.

Consolidated review and diagnosis aliases, narrowed image-generation triggers, and corrected skill-writing guidance to use Codex's actual invocation controls. Explicit-only skills still require name and description metadata.

Updated all three Bookclub `AGENTS.md` files and `CONTEXT.md` with task-scoped reading. Preserved current iOS behavior authority, OpenAPI transport authority, approved JSON visual tokens, cross-platform parity, and credential safeguards. Android push documentation now names the remaining notification-UX boundary. iOS guidance permits booting an installed simulator for authorized build/run work.

Rewrote `bookclub-design` around those authorities and added `.agents/skills/bookclub-design` as a relative symlink to its canonical `.claude/skills` directory. Moved obsolete bootstrap instructions into `docs/history/bootstrap-context.md`.

## Verification and limits

- Installed Codex 0.153.1 reports context management enabled.
- Effective skill reload: **157 metadata entries, 155 enabled, zero discovery errors**. Explicit-only entries can remain enabled without being automatically advertised.
- CLI prompt rendering advertised **120 entries**, versus **127** in the initial snapshot. Confirmed Astra/Luna guidance, Bookclub design, product-copy, code-review, and diagnosing-bugs; confirmed the explicit specialist/alias entries are absent from automatic discovery. Desktop plugin additions are outside this CLI count.
- Validated 25 independent/new skill roots, installed hashes, original-source hashes, invocation YAML, TOML, review reference links, shell syntax, and Python helper compilation. Exercised the changed pre-pass helper's dry-run, execution, and failure propagation. Repository `git diff --check` passed.
- Project-level skill exclusions were tested but not retained: this installed version loaded their configuration without enforcing them in discovery. The retained exclusions are verified global file-path overrides.
- No app behavior changed, so platform builds were not needed. Plugin caches and system skills were not rewritten. The original inventory was a static screen of all skill bodies, not execution of every bundled workflow.

Restart Codex and use a fresh task to load the global configuration consistently. Compare total Astra plus Luna usage across similar successful tasks before drawing cost conclusions; no percentage or dollar savings is claimed.

## Backups

Global instruction and personal-skill originals: `/Users/lgfrota/.codex/backups/astra-efficiency-20260905-131159/manifest.json`.

Inherited symlink targets, configuration, invocation-guide originals, and installed hashes: `/Users/lgfrota/.codex/backups/independent-skills-20260905-134243/manifest.json`.

Restore the later transaction before the earlier one if rolling everything back. Repository changes remain uncommitted for review. The original audit and inventory are preserved as the before snapshot.
