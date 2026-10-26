# Native navigation and session adapters

The current iOS AppShellNavigationState and AppShellView navigation concerns define signed-in navigation behavior. Android `app/navigation/AppShellNavigationState.kt` owns the selected tab, Library filter/requested state and route path. Feature views receive their source-shaped callbacks and models; they do not receive the former whole-app state/actions interface.

`app/NavigationController.kt` now adapts auth-form navigation and shell push/pop. It clears badge selection for detail pushes/pops, deduplicates the current destination and delegates personal-book opening to the canonical shell navigation state. The old generic sheet host, SafetyReportController/Host, NavigationHost and SessionSignOutReset are no longer live owners. Feature sheets, reports and request work belong to the corresponding feature models/components.

`NativeNavigationTransition.kt` and `NativeRouteStateRegistry.kt` supply native navigation-entry identity, saveable state, ViewModelStore retention and shared-bound transitions. Their live route predicate fences callbacks from an outgoing view even before that view is disposed. Retaining a view's state across a push does not authorize an old callback to redirect a newer route.

`AuthSessionLifecycle` adapts Android session restoration, confirmed loss and authenticated startup through `AuthSessionHost`; Streak precedes Goal at startup. A failed sign-out does not unbind the active mutation account. The typed `app/links/AppLinkCoordinator` concern files mirror iOS invitation identity, acceptance and authentication handoff responsibilities. `NativeAppLinkAdapter` translates Android Intent input to that coordinator and native push routing. Tokens remain in memory or protected credential storage, never ordinary preferences or logs.

See [the app-shell lifecycle contract](appshell-android.md) for Search handoff, invitation feedback, badge dismissal, full-path perk pruning and refresh ownership. These are current behavior contracts; the earlier verbatim-split verification numbers described historical global controllers and are not validation of this migration.
