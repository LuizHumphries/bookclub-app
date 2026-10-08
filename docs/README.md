# Documentation

References for the Bookclub apps. Domain language is in
[`CONTEXT.md`](../CONTEXT.md); visual rules are in
[`design-system/`](../design-system).

## Folders

- [`product/`](./product) - the cross-platform product parity references read by
  `scripts/parity/check-product-parity.sh`: the screen matrix, loading states and
  visual-baseline recording rules, plus the iOS baseline images.
- [`release/`](./release) - how builds are distributed (staging distribution for
  iOS and Android).
- [`research/`](./research) - findings and design explorations that inform
  decisions: email deliverability, and the concept images and design-system
  proposal under `design-concepts/`.
- [`legal/`](./legal) - privacy policy, terms, account deletion, data inventory
  and the moderation runbook.

## Where new docs go

- Behavior or visual parity reference shared by iOS and Android: `product/`.
- Build, signing, distribution or run instructions: `release/` (platform setup
  lives in each app's `README.md`).
- Evidence about an outside system, option or design exploration: `research/`.
- Privacy, safety, terms and compliance material: `legal/`.
- Do not store plans, prompts, QA notes, screenshots of test runs or review
  reports here. Coding rules for a platform go in `design-system/` or the
  platform's `AGENTS.md`.
