import SwiftUI

/// Split from the shell modifier chain to keep SwiftUI type checking bounded.
struct AppShellPerksLifecycle: ViewModifier {
    let authService: AuthService
    let entitlements: EntitlementStore
    let readingInsights: ReadingInsightsStore
    let libraryImport: LibraryImportStore
    @Binding var navigation: AppShellNavigationState
    func body(content: Content) -> some View {
        content
            .onChange(of: authService.sessionGeneration) { _, _ in
                entitlements.clearForSessionLoss(); readingInsights.clearForSessionLoss(); libraryImport.clearForSessionLoss()
                if authService.isAuthenticated {
                    Task {
                        async let capabilities: Void = entitlements.refresh(force: true)
                        async let years: Void = readingInsights.refreshUnlockedYears()
                        _ = await (capabilities, years)
                    }
                }
            }
            .onChange(of: entitlements.snapshot?.perks) { _, _ in
                navigation.path.removeAll { route in
                    switch route {
                    case .advancedStats: entitlements.snapshot?.perks.advancedStats != true
                    case .libraryImport: entitlements.snapshot?.perks.libraryImport != true
                    case .retrospectiva: !readingInsights.canOpenRetrospectiva
                    default: false
                    }
                }
            }
            .onChange(of: readingInsights.canOpenRetrospectiva) { _, canOpen in
                if !canOpen { navigation.path.removeAll { $0 == .retrospectiva } }
            }
    }
}
