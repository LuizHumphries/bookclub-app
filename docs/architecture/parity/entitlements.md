# Effective entitlements (Phase 2.12; Android pending Phase 2.13)

Core owns `Entitlements/Models/EntitlementCapabilities`, `Services/EntitlementService`,
`Store/EntitlementStore`; Android must pair `core/entitlements/models`, `services`, `store`
with identical stems, nested models and input names. Effective booleans/required API maximums
are the only authority; no purchase/tier/expiry inference or purchase UI. Unknown/false flags
hide routes quietly. Unlocked Retrospectiva years remain independently reachable after lapse.

`refresh(force:)` coalesces ordinary loads; required foreground and accepted club mutations
force a fresh GET and fence older publication. A failed same-session refresh keeps the last
snapshot. Authentication restoration loads; session replacement cancels/clears all private data.
The shell runs capabilities/years independently of the existing timezone → streak → goal chain.
`ClubService.command` schedules a nonthrowing accepted-mutation callback before caller reloads.
No displayed membership list is used for local create/join admission.

API contract pin: fd10cbb7f1681cbba089a6d13c2d414a782afbfc. Android OperationId/error catalogs
are mechanically synchronized in Phase 2.12; no Android perks implementation is claimed.

`refreshAfterMutation()` synchronously invalidates/cancels an older request at the accepted
Club command boundary, then schedules the forced fresh GET for that captured session. This
also fences publication during the scheduler gap before the new async request starts.

`EntitlementPerk` names advancedStats/retrospectiva/libraryImport. `reject(_:)` fences an older
read and marks only that flag unavailable on PERK_REQUIRED, then the shell forces a capabilities
refresh. A transient refresh failure therefore cannot keep an authoritatively refused route open.
