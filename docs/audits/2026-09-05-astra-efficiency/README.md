# Astra efficiency audit

**Status:** Fixes have been applied. See [the applied changes and verification](APPLIED.md). The findings and proposed text below are the historical before snapshot; their line references describe files before the rewrite.

Audited 2026-09-05. Target: **Astra as the main agent, with bounded Luna workers when delegation pays for itself.** This is an audit and proposed remediation, not an applied instruction rewrite.

## Completed configuration change

Enabled the documented nested setting in `/Users/lgfrota/.codex/config.toml:82`:

```toml
[features]
context_management.experimental_mode = true
js_repl = false
```

The requested underscore spelling is not the documented key. The installed `codex-cli 0.153.1` accepted the nested setting, and a fresh `codex features list` reported `context_management … true`. The existing `model = "gpt-6-astra"` and `model_reasoning_effort = "high"` were preserved. Restart Codex to load the global configuration into a fresh session; this audit does not establish that an already-running task changed its context machinery. [Configuration reference](https://learn.chatgpt.com/docs/config-file/config-reference), [restart guidance](https://learn.chatgpt.com/docs/build-skills).

## Scope and method

- Inventoried and statically screened **293 SKILL.md paths**: 126 personal/system skill files, including 24 skills reached through global symlinks; 166 plugin-cache skill files; and Bookclub's one `.claude/skills/bookclub-design/SKILL.md`.
- Read all **three Bookclub AGENTS.md files**. Checked ancestor locations and `~/.codex` for global `AGENTS.md`/`AGENTS.override.md`; none were present at the checked locations. Also inspected the two AGENTS.md files found inside plugin caches, which are not ancestors of Bookclub and do not automatically govern it.
- Read the linked article directly in the browser after the web fetch returned 403. Checked relevant product/design documentation and current contract evidence for contradictory instructions.
- Two Luna workers screened the personal and plugin inventories. Astra checked coverage and the priority evidence, discarded keyword false positives, and wrote this synthesis. Every skill body was screened as text; this was not an execution test of every workflow or an exhaustive audit of every bundled script/reference.
- `skills-inventory.json` records every skill path, counts, origin, and scope recommendation. Cached versions are distinguished from the roots advertised in this session. Cache presence does **not** establish activation.

Skill descriptions are advertised for discovery; full bodies are loaded when selected. The current session's catalog visibly truncates descriptions. Large bodies matter when invoked, and catalog size affects selection, but adding their file sizes together would not measure this task's context or bill. The plugin cache contains 36 additional file instances with duplicate content; deleting old cache copies is not evidence of prompt savings.

## Article applied to this workspace

Eric Provencher recommends precise descriptions, task-specific reference loading, revisiting older procedural scaffolding, and defining completion without unnecessary stopping gates. He also notes that instructions useful to Luna may overconstrain Astra. Here that calls for a short shared authority contract, explicit worker handoffs, and narrower skill activation—not deleting valuable platform rules. [Rethinking skills and prompts for GPT-6 Astra](https://x.com/pvncher/status/2095991462416490862).

## Priority findings

### 1. Fix contradictory Bookclub instructions first

**High priority:** [bookclub-design lines 7–9](/Users/lgfrota/Projects/Personal/bookclub-app/.claude/skills/bookclub-design/SKILL.md:7) say the entire design system overrides product code. Root [AGENTS.md:7](/Users/lgfrota/Projects/Personal/bookclub-app/AGENTS.md:7) instead establishes current iOS behavior, the OpenAPI transport contract, and approved JSON visual tokens as separate authorities. The skill could direct an agent to change correct iOS behavior to match stale prose.

The same skill requires reading five documents in order (lines 15–24), treats `foundations.md` as the mirrored token authority (31–32), calls Android guidance future work (23), and tells the agent to ask about missing fonts/assets using outdated gaps (40–41). Android guidance exists; [PROVENANCE.md:79](/Users/lgfrota/Projects/Personal/bookclub-app/design-system/PROVENANCE.md:79) records bundled fonts as a closed gap.

**Proposed change:** replace the skill with a short router pointing to the JSON tokens, current iOS implementation, and the affected platform/component documentation. Preserve native controls, generated assets/copy, and the existing product vocabulary. Remove resolved gaps and make questions depend on an actual unresolved product decision. Its `.claude/skills` location is not advertised in this Codex session: the conflict is real when read, but it is not evidence of automatic Codex loading. Decide on one canonical repo skill location before adding a Codex entry.

### 2. Correct the Android push boundary without activating push

**High priority:** [app-android/AGENTS.md:66](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/AGENTS.md:66) and `CONTEXT.md:676` say registration waits for contract operations. Those operations now exist: [OperationId.kt:101](/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/network/OperationId.kt:101) registers them, and the versioned OpenAPI includes `/v1/push-installations/current`.

[docs/product/README.md:71](/Users/lgfrota/Projects/Personal/bookclub-app/docs/product/README.md:71) supplies the actual remaining boundary: notification UX and prompt timing have not been deliberately implemented. Update the prose to that boundary. Do not interpret the stale condition as permission to enable token upload or prompts.

### 3. Scope Rebolt instructions to Rebolt

**High priority for routing:** [global copywriting:3](/Users/lgfrota/.codex/skills/copywriting/SKILL.md:3) claims all customer-facing writing while imposing Rebolt's style. Bookclub already owns its localized product copy. [review-pr:36](/Users/lgfrota/.codex/skills/review-pr/SKILL.md:36) assumes Rebolt workspace rules, including `no-subagents`, are already in context; its reference routing is mostly TypeScript/React/Prisma.

These are global symlinks into `/Users/lgfrota/Projects/Rebolt/built-right/.cursor/skills/`. Editing through them changes the Rebolt source too. Prefer project-scoped installation or narrower invocation metadata. Preserve Telnyx, Inngest, Segment, and Sentry capabilities for their actual integration tasks; they add little to routine native Bookclub edits. Do not blanket-delete them across all projects.

### 4. Put the Astra/Luna policy in one place

**Medium priority:** none of the three Bookclub AGENTS.md files describes your model-routing preference. [code-review:11](/Users/lgfrota/.agents/skills/code-review/SKILL.md:11) and [review:11](/Users/lgfrota/.agents/skills/review/SKILL.md:11) each prescribe two parallel reviewers; [design-an-interface:26](/Users/lgfrota/.agents/skills/design-an-interface/SKILL.md:26) prescribes at least three agents. These can be useful explicit workflows, but a fixed fan-out is a poor default for a small change.

The two review skills also assume a particular issue-tracker setup at line 13. Bookclub should not need that setup to review a local diff against a supplied request.

**Proposed change:** select one normal review entry point; retain specialist reviews for explicitly requested depth. Let Astra choose the decomposition and model, and give Luna workers narrow tasks and compact context. Avoid inheriting the complete audit/design discussion into each worker. Use small explicit packets and require evidence back before integration. For this environment, a fresh worker can use `gpt-5.6-luna` with `fork_turns="none"`; full-history forks inherit the parent's model.

### 5. Reduce document loading before shortening useful platform guidance

**Medium priority:** the root AGENTS.md is only **166 words**; iOS is **705**, Android **405**. Their concrete rules about native UI, tokens, transport edge cases, signing, and secret storage are worth keeping. The larger repeated prerequisite is **CONTEXT.md: 4,625 words**, required for behavior/API/auth/persistence/navigation work by the root and platform instructions. It mixes current invariants with original bootstrap sequencing and a first-task prompt.

**Proposed change:** keep shared authority rules in root AGENTS.md, keep platform commands and exceptions in platform files, and route to relevant CONTEXT sections by change type. Move historical bootstrap material out of routine onboarding. Fix the stale Android foundation link at `CONTEXT.md:667` (`2026-08-25` versus the existing `2026-08-26` file). Preserve the explicit cross-platform parity completion requirement for deliberate product changes.

This should reduce repeated reading, especially by Luna workers. It does not justify skipping affected tests or reading less than needed for authentication/transport changes.

### 6. Make broad skill families easier to select

**Medium priority:** there are overlapping review, diagnosis, interview, design, React, and skill-authoring entry points. Some are aliases or evolved variants rather than byte-identical copies. Choose canonical entries after comparing their distinctive behaviors.

[better-interface:48](/Users/lgfrota/.agents/skills/better-interface/SKILL.md:48) loads all six domain skills. That is reasonable for a holistic interface review; narrow layout/copy fixes should enter through the specific domain skill. The **11,940-word** `design-taste-frontend` body is a strong progressive-disclosure candidate, but its line 9 already makes its rules contextual: it is not an unconditional mandate to use React for native work. Similarly, image-generation skills serve image tasks and should be selected for that purpose.

Keep the nine native iOS plugin skills available with narrow triggers. Keep document, spreadsheet, PDF, presentation, Sites, and Vercel workflows scoped to matching tasks. Vendor rendering checks, privacy boundaries, and deployment rules are often necessary; their mere presence is not an efficiency defect. Make durable improvements in owned sources or supported settings rather than editing versioned plugin cache files.

### 7. Use Codex's actual invocation controls

**Medium priority:** [writing-great-skills:16](/Users/lgfrota/.agents/skills/writing-great-skills/SKILL.md:16) claims that `disable-model-invocation: true` removes all context load. Do not rely on that Claude-oriented claim for Codex. Some local skills already have appropriate `agents/openai.yaml` policies; preserve those.

Codex documents `policy.allow_implicit_invocation: false` in `agents/openai.yaml` for explicit invocation, and `[[skills.config]]` with `enabled = false` for disabling a local skill. Explicit-only invocation is not a documented guarantee of zero catalog tokens. [Codex skill controls](https://learn.chatgpt.com/docs/build-skills).

### 8. Remove avoidable handoff gates in owned workflows

**Medium priority:** [ios-debugger-agent:16](/Users/lgfrota/.codex/plugins/cache/openai-curated-remote/build-ios-apps/0.1.2/skills/ios-debugger-agent/SKILL.md:16) asks the user to boot a simulator unless already asked. When you request building/running the app, a durable local preference could authorize booting a suitable installed simulator and completing that run. This is a proposed convenience boundary, not a reason to remove signing, production, or secret protections.

Testing instructions should name completion and stop after appropriate checks pass, unless a new failure or concern justifies more. This aligns with [OpenAI's Astra testing guidance](https://developers.openai.com/api/docs/guides/latest-model).

## Proposed shared orchestration text

Place this once in your global AGENTS.md if it is an all-project preference; keep only Bookclub-specific exceptions in this repository. This text has **not** been installed:

> Use Astra as the main agent. Astra owns scope, architecture, product decisions, integration, and the final assessment. Delegate bounded independent work to Luna when the expected benefit exceeds the handoff and review cost; handle small or tightly coupled tasks directly. Start with one or two Luna workers and add another only for a distinct useful task. Give each worker its objective, owned files, relevant constraints, acceptance checks, and a concise return format. Workers should return changes or findings, evidence, and unresolved questions; avoid nested delegation. Astra reviews relevant diffs and evidence, resolves conflicts, and completes the requested validation. Run affected checks once after the final relevant change; repeat only when changes, failures, or unresolved concerns justify it. Continue authorized work through the requested outcome, and ask only for a missing consequential decision or required approval.

Suggested handoff fields: **objective; files; relevant authority rules; non-goals; completion check; return evidence**. Luna can do scoped searches, mechanical edits, parity comparisons, and test-log triage. Astra should retain ambiguous design, authentication/transport decisions, cross-platform integration, and final judgment. Model settings should be explicit at delegation time; adding prose alone does not enforce the worker model.

## Recommended application order and validation

1. Correct Bookclub's stale design/push facts and source-of-truth conflict.
2. Install the single orchestration preference and remove competing default fan-out assumptions from owned skills.
3. Scope Rebolt skills; consolidate duplicate-purpose entries; shorten descriptions before rewriting large bodies.
4. Route CONTEXT and design references by task. Preserve product parity and platform-specific safeguards.
5. Start a fresh Codex session and check skill discovery. Compare similar Bookclub tasks before/after using total Astra plus Luna usage, elapsed time, rework, and successful validation.

No percentage or dollar savings is claimed. More workers can increase total usage. This audit changed only the requested global flag and added these audit artifacts; it did not rewrite skills, modify AGENTS.md, remove plugins, or change app behavior.
