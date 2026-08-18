import SwiftUI

enum AppTab: Hashable {
    case home
    case account
}

/// The authenticated shell. The tab bar is a safe-area inset rather than an overlay,
/// so scrolling content ends above it instead of underneath.
struct AppShellView: View {
    let authService: AuthService

    @Environment(AppSettings.self) private var settings
    @State private var tab: AppTab = .home
    @State private var accountModel: AccountTabViewModel

    init(authService: AuthService) {
        self.authService = authService
        _accountModel = State(initialValue: AccountTabViewModel(authService: authService))
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        ZStack {
            switch tab {
            case .home:
                HomeView(
                    userName: authService.currentUser?.displayName ?? "",
                    onNavigate: { _ in } // The destination screens do not exist yet.
                )
            case .account:
                AccountTabView(
                    user: authService.currentUser,
                    sessionIsMemoryOnly: authService.sessionIsMemoryOnly,
                    model: accountModel
                )
            }
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            BookclubTabBar(
                items: [
                    .init(tab: .home, label: copy.tabHome, icon: "house", selectedIcon: "house.fill"),
                    .init(
                        tab: .account,
                        label: copy.tabAccount,
                        icon: "person.crop.circle",
                        selectedIcon: "person.crop.circle.fill"
                    )
                ],
                selection: $tab
            )
        }
    }
}
