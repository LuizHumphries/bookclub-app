import SwiftUI

@main
struct BookclubApp: App {
    private let configuration: AppConfiguration

    init() {
        do {
            configuration = try AppConfiguration(bundle: .main)
        } catch {
            fatalError("Invalid app configuration: \(error)")
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView(configuration: configuration)
        }
    }
}
