import SwiftUI

@main
struct BookclubApp: App {
    private let configuration: AppConfiguration
    @State private var settings = AppSettings()
    @State private var authService: AuthService

    init() {
        do {
            configuration = try AppConfiguration(bundle: .main)
        } catch {
            fatalError("Invalid app configuration: \(error)")
        }

        _authService = State(initialValue: AuthService(configuration: configuration))
    }

    var body: some Scene {
        WindowGroup {
            ContentView(configuration: configuration, authService: authService)
                .environment(settings)
                .environment(authService)
        }
    }
}
