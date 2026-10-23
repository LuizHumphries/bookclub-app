import SwiftUI

@main
struct BookclubApp: App {
    @UIApplicationDelegateAdaptor(BookclubAppDelegate.self) private var appDelegate
    private let configuration: AppConfiguration
    @State private var settings = AppSettings()
    @State private var authService: AuthService

    init() {
        #if DEBUG
        FixtureDeviceTimeZone.applyLaunchOverride()
        #endif
        do {
            configuration = try AppConfiguration(bundle: .main)
        } catch {
            fatalError("Invalid app configuration: \(error)")
        }

        _authService = State(initialValue: AuthService(configuration: configuration))
    }

    var body: some Scene {
        WindowGroup {
            #if DEBUG
            if ProcessInfo.processInfo.environment["BOOKCLUB_BADGE_AWARD"] == "1" {
                BadgeAwardDebugPreview()
                    .environment(settings)
            } else {
                ContentView(configuration: configuration, authService: authService)
                    .environment(settings)
                    .environment(authService)
            }
            #else
            ContentView(configuration: configuration, authService: authService)
                .environment(settings)
                .environment(authService)
            #endif
        }
    }
}
