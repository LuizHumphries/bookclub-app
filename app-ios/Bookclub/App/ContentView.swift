import Foundation
import Observation
import SwiftUI

struct ContentView: View {
    let configuration: AppConfiguration
    let authService: AuthService

    @Environment(AppSettings.self) var settings
    @Environment(\.scenePhase) var scenePhase
    @State var navigationPath = NavigationPath()
    @State var accountModel: AccountViewModel
    @State var hasFinishedInitialRestore = false
    @State var pendingAuthLink: AuthDeepLink?
    @State var appLinkCoordinator = AppLinkCoordinator()
    @State var sessionExpiredNotice: String?

    init(configuration: AppConfiguration, authService: AuthService) {
        self.configuration = configuration
        self.authService = authService
        _accountModel = State(initialValue: AccountViewModel(authService: authService))
    }

}
